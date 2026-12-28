import { system, world, ItemStack, InputButton, ButtonState, EquipmentSlot, GameMode, EntityDamageCause } from "@minecraft/server";
import { ActionFormData, ModalFormData } from "@minecraft/server-ui";
import { CarPhysics, clamp } from "./physics.js";
import { CARS, COLORS, DECADES } from "./data.js";
import "./blocks.js";
import { pumpAt, stockOf, setStock } from "./fuel.js";

const NS = "motorworks:", rad = Math.PI / 180;
const state = new Map();                                              // entity id -> what this script keeps about it
const say = (p, s) => p.onScreenDisplay.setActionBar(s);
const kind = (e) => (e?.typeId?.startsWith(NS) ? CARS[e.typeId.slice(NS.length)] : undefined);
const creative = (p) => p.getGameMode() === GameMode.Creative;
const get = (e, k, d) => e.getDynamicProperty(k) ?? d;
const prop = (e, k, v) => { if (e.getProperty(NS + k) !== v) e.setProperty(NS + k, v); };
const fuelOf = (e, c) => get(e, "fuel", c.T);
const conditionOf = (e) => get(e, "condition", 100);
const forward = (yaw) => ({ x: -Math.sin(yaw * rad), z: Math.cos(yaw * rad) });
function stateOf(e, c) {
  let s = state.get(e.id);
  if (!s) state.set(e.id, (s = { ph: c.t ? null : new CarPhysics(c), jump: false, tick: 0, air: 0, vy: -0.08, stuck: 0, last: null, steerAngle: 0, doorTimer: 0, fuel: fuelOf(e, c), light: null }));
  return s;
}
function ridersOf(e) { try { return e.getComponent("minecraft:rideable")?.getRiders() ?? []; } catch { return []; } }

// ---------------------------------------------------------------- the ground under the wheels
const GROUND = [                                                      // grip, drag
  [/asphalt|paving|garage_floor|diamond_plate|manhole|storm_drain|concrete(?!_powder)|blackstone|speed_bump/, 1.1, 0],
  [/^minecraft:(ice|packed_ice|blue_ice|frosted_ice)$/, 0.16, 0], [/snow/, 0.42, 0.0075], [/mud$|soul_sand|soul_soil|honey|slime|muddy/, 0.5, 0.024],
  [/sand$|concrete_powder/, 0.62, 0.017], [/gravel/, 0.72, 0.005], [/dirt_path|grass_path|coarse_dirt|packed_mud/, 0.9, 0.0012], [/grass|dirt|podzol|mycelium|farmland|moss|nylium|clay|leaves/, 0.8, 0.0034],
];
const known = new Map();
function ground(dim, x, y, z) {
  for (const dy of [0.02, -0.2, -1.1]) {
    const b = dim.getBlock({ x, y: y + dy, z });
    if (!b || b.isAir || b.isLiquid) continue;
    let g = known.get(b.typeId);
    if (!g) { const r = GROUND.find((q) => q[0].test(b.typeId)); known.set(b.typeId, (g = r ? [r[1], r[2]] : [1, 0.0003])); }
    return g;
  }
  return [0.25, 0];
}

// ---------------------------------------------------------------- driving
function input(p) {
  const v = p.inputInfo.getMovementVector();
  return { x: v.x, y: v.y, jump: p.inputInfo.getButtonState(InputButton.Jump) === ButtonState.Pressed };
}
function push(e, x, y, z) { e.clearVelocity(); e.applyImpulse({ x, y, z }); }
function drive(e, c, driver) {
  const s = stateOf(e, c), ph = s.ph, dim = e.dimension, pos = e.location; s.tick++;
  let yaw = e.getRotation().y, f = forward(yaw), l = { x: Math.cos(yaw * rad), z: Math.sin(yaw * rad) };
  const vel = e.getVelocity(), inp = input(driver);
  const jumped = inp.jump && !s.jump; s.jump = inp.jump;
  if (s.driver !== driver.id) { s.driver = driver.id; ph.rest(); ph.steer = 0; s.last = null; }
  if (jumped && Math.abs(ph.speed) < 0.03 && !inp.y) { menu(driver, e, c); s.jump = true; }
  // what actually happened last tick: a wall stops the car however hard the engine pushes
  if (s.last) {
    const mx = pos.x - s.last.x, mz = pos.z - s.last.z, went = mx * s.last.fx + mz * s.last.fz;
    if (Math.abs(ph.speed) > 0.12 && Math.abs(went) < Math.abs(ph.speed) * 0.45) {
      if (++s.stuck >= 2) { crash(e, c, s, Math.abs(ph.speed), driver); ph.speed *= -0.2; ph.slide = 0; ph.yawRate *= 0.3; s.stuck = 0; }
    } else s.stuck = 0;
  }
  if (Math.abs(ph.speed) > 0.005 && wall(e, c, Math.sign(ph.speed), Math.abs(ph.speed))) { crash(e, c, s, Math.abs(ph.speed), driver); ph.speed *= -0.2; ph.slide = 0; ph.yawRate *= 0.3; if (Math.abs(ph.speed) < 0.03) ph.speed = 0; s.stuck = 0; }
  const dead = (s.fuel <= 0 && !creative(driver)) || conditionOf(e) <= 0;
  let throttle = clamp(inp.y, -1, 1); const steer = clamp(inp.x, -1, 1), brakeBtn = inp.jump && Math.abs(ph.speed) > 0.03;
  if (dead && (throttle > 0 || ph.speed <= 0.005)) throttle = 0;
  s.air = e.isOnGround ? 0 : s.air + 1;
  const wet = e.isInWater;
  if (c.d !== undefined) return sail(e, c, s, throttle, steer, vel, dead, driver);
  if (s.air < 4) {
    if (s.tick % 2 === 0) {
      const h = c.w / 2, a = ground(dim, pos.x + f.x * h, pos.y, pos.z + f.z * h), b = ground(dim, pos.x - f.x * h, pos.y, pos.z - f.z * h), g = (q) => q[0] + Math.max(0, 0.98 - q[0]) * 0.6 * c.o * (q[0] > 0.2 ? 1 : 0);
      ph.gripFront = g(a); ph.gripRear = g(b); ph.drag = ((a[1] + b[1]) / 2) * (1 - 0.7 * c.o);
    }
    let engine = 0, pedal = 0; const top = c.v, sp = ph.speed, cond = conditionOf(e), health = cond < 25 ? 0.55 : cond < 50 ? 0.85 : 1;
    const power = (1 - Math.pow(Math.min(1, Math.max(0, sp) / top), 1.6)) * (1 + 0.1 * Math.max(0, 3 - gearOf(sp, top))) * health;
    if (throttle > 0) { if (sp < -0.02) pedal = throttle; else engine = c.a * throttle * power; }
    else if (throttle < 0) { if (sp > 0.02) pedal = -throttle; else engine = c.a * 0.6 * throttle * (1 - Math.max(0, -sp) / (top * 0.35)); }
    else engine = -clamp(sp * 0.01, -0.006, 0.006);
    ph.towing = s.trailer ? 0.35 : 0;
    ph.tick(engine, pedal, steer, brakeBtn && !c.k);
    if (ph.speed && wall(e, c, Math.sign(ph.speed), 0)) ph.speed = 0;
    if (brakeBtn && c.k) ph.speed -= Math.sign(ph.speed) * Math.min(Math.abs(ph.speed), c.b * 0.5);
    if (!throttle && Math.abs(ph.speed) < 0.012 && Math.abs(ph.slide) < 0.02) { ph.speed = 0; ph.slide *= 0.5; ph.yawRate *= 0.5; }
    if (wet) { ph.speed *= 0.89; ph.slide *= 0.8; }
    prop(e, "brake", pedal > 0.1 || brakeBtn);
  } else ph.yawRate = clamp(ph.yawRate * 0.97, -0.12, 0.12);
  yaw -= ph.yawRate / rad; e.setRotation({ x: 0, y: yaw }); f = forward(yaw); l = { x: Math.cos(yaw * rad), z: Math.sin(yaw * rad) };
  const vx = f.x * ph.speed + l.x * ph.slide, vz = f.z * ph.speed + l.z * ph.slide;
  s.vy = wet ? Math.max(-0.1, s.vy - 0.02) : s.air === 0 ? -0.08 : Math.max(-2.5, (s.vy - 0.08) * 0.98);
  push(e, vx, s.vy, vz);
  const n = Math.hypot(vx, vz) || 1; s.last = { x: pos.x, z: pos.z, fx: (vx / n) * Math.sign(ph.speed || 1), fz: (vz / n) * Math.sign(ph.speed || 1) };
  after(e, c, s, driver, ph.speed, ph.steer, throttle);
}
const gearOf = (sp, top) => (sp < -0.01 ? -1 : 1 + Math.min(4, Math.floor((Math.max(0, sp) / top) * 5.5)));
function after(e, c, s, driver, speed, steer, throttle) {
  prop(e, "steer", clamp(Math.round(steer / 3), -12, 12)); prop(e, "gear", speed < -0.01 ? -1 : 1);
  const v = Math.abs(speed), dim = e.dimension;
  if (v > 0.05) prop(e, "doors", false); else if (++s.doorTimer > 30) { s.doorTimer = 0; prop(e, "doors", false); }
  if (!c.s) {
    s.fuel = Math.max(0, s.fuel - (0.0008 + v * 0.005 + Math.max(0, throttle) * 0.0014) * c.u * (creative(driver) ? 0 : 1));
    if (s.tick % 20 === 0) e.setDynamicProperty("fuel", s.fuel);
  }
  if (s.tick % 10 === 0) prop(e, "lamps", s.lamps ?? darkOut(dim));
  if (s.tick % 4 === 0) hud(driver, e, c, s, speed);
  if (s.tick % 4 === 0 && !c.s && !(s.fuel <= 0 && !creative(driver))) {
    const rev = c.e ? 0.4 + (v / c.v) * 1.3 : engineNote(v / c.v);
    dim.playSound(c.e ? "motorworks.motor" : "motorworks.engine", e.location, { pitch: (0.55 + rev * 0.9) * (c.k ? 1.35 : c.m > 1.6 ? 0.75 : 1), volume: 0.35 + Math.max(0, throttle) * 0.25 });
  }
  if (s.ph && (s.ph.rearSlip > 0.35 || s.ph.wheelspin > 0.6) && v > 0.05 && s.tick % 6 === 0) {
    const f = forward(e.getRotation().y); if (s.tick % 12 === 0) dim.playSound("motorworks.skid", e.location, { volume: 0.5, pitch: 0.95 + Math.random() * 0.1 });
    try { dim.spawnParticle("minecraft:basic_smoke_particle", { x: e.location.x - f.x * c.w / 2, y: e.location.y + 0.15, z: e.location.z - f.z * c.w / 2 }); } catch { /* out of range */ }
  }
  if (e.getProperty(NS + "siren") && s.tick % 76 === 0) dim.playSound("motorworks.siren", e.location, { volume: 1.5 });
  if (v > 0.3 && s.tick % 2 === 0) runOver(e, c, s, v, speed, driver);
  if (v > 0.12 && s.tick % 2 === 0) smash(e, c, speed);
  if (conditionOf(e) < 25 && s.tick % 8 === 0) { const f = forward(e.getRotation().y); try { dim.spawnParticle("minecraft:campfire_smoke_particle", { x: e.location.x + f.x * 1.6, y: e.location.y + 0.9, z: e.location.z + f.z * 1.6 }); } catch { /* out of range */ } }
  lights(e, s, speed);
}
/** Climbs through each gear and drops back, like a real gearbox. */
function engineNote(r) { const g = Math.min(4, Math.floor(r * 5.5)); return 0.35 + clamp(r * 5.5 - g, 0, 1) * 0.65 + g * 0.06; }
function sail(e, c, s, throttle, steer, vel, dead, driver) {
  const yaw0 = e.getRotation().y; let f = forward(yaw0), l = { x: Math.cos(yaw0 * rad), z: Math.sin(yaw0 * rad) };
  let speed = vel.x * f.x + vel.z * f.z, slide = vel.x * l.x + vel.z * l.z; const surf = waterline(e), afloat = surf !== undefined && surf > e.location.y + 0.05; let vy = vel.y;
  if (afloat) {
    if (c.s) {                                                        // sail: the wind turns through the day; straight into it nothing happens
      const wind = (world.getTimeOfDay() / 24000) * 360 + (world.getDay() * 97) % 360, off = Math.abs(((wind - yaw0 + 540) % 360) - 180), into = 180 - off, eff = clamp((into - 35) / 60, 0, 1);
      speed += c.a * 2.2 * eff * (throttle > 0 ? 1 : 0.35) * (1 - Math.max(0, speed) / (c.v * (0.45 + 0.55 * eff) + 0.01));
      if (throttle < 0) speed = Math.max(-0.06, speed - 0.004);
      if (!eff && throttle > 0) say(driver, "The wind's dead ahead. Turn across it to sail");
    } else if (!dead && throttle > 0) speed += c.a * throttle * (1 - Math.max(0, speed) / c.v);
    else if (!dead && throttle < 0) speed = speed > 0.02 ? speed - c.b * 0.5 : Math.max(-c.v * 0.3, speed + c.a * 0.5 * throttle);
    speed -= speed * 0.012 + speed * Math.abs(speed) * 0.006;
    const bite = Math.min(1, Math.abs(speed) / 0.35) * 0.85 + (throttle && !c.s ? 0.25 : 0.08);
    s.steerAngle += clamp(steer * 30 - s.steerAngle, -4, 4);
    const wx = f.x * speed + l.x * slide, wz = f.z * speed + l.z * slide, yaw = yaw0 - (s.steerAngle / 30) * c.q * Math.min(1, bite) * (speed < -0.01 ? -1 : 1);
    e.setRotation({ x: 0, y: yaw }); f = forward(yaw); l = { x: Math.cos(yaw * rad), z: Math.sin(yaw * rad) }; speed = wx * f.x + wz * f.z; slide = (wx * l.x + wz * l.z) * 0.9;
    vy = clamp((vel.y + (surf - c.d - e.location.y) * 0.1) * 0.78, -0.3, 0.3); s.vy = vy;
  } else { vy = s.vy = e.isOnGround ? -0.08 : Math.max(-2.5, (s.vy - 0.08) * 0.98); speed = speed * 0.4 + (dead ? 0 : throttle * 0.012); slide *= 0.4; }
  push(e, f.x * speed + l.x * slide, vy, f.z * speed + l.z * slide); s.ph.speed = speed; s.last = null;
  after(e, c, s, driver, speed, s.steerAngle, throttle);
}
function waterline(e) {
  const p = e.location;
  for (let y = Math.floor(p.y + 2); y >= Math.floor(p.y - 1); y--) {
    const b = e.dimension.getBlock({ x: p.x, y, z: p.z });
    if (b?.typeId === "minecraft:water" || b?.typeId === "minecraft:flowing_water") return y + 0.89 - (b.permutation.getState("liquid_depth") & 7) * 0.11;
  }
  return undefined;
}
function hud(p, e, c, s, speed) {
  const kmh = Math.round(Math.abs(speed) * 72), fuel = Math.round((s.fuel / c.T) * 10), g = c.d !== undefined ? "" : speed < -0.01 ? " R" : ` D${gearOf(speed, c.v)}`, cond = conditionOf(e);
  let t = `§l${kmh}§r km/h${g}`;
  if (!c.s) t += `  §7${c.e ? "Battery" : "Fuel"} ${fuel > 2 ? "§a" : "§c"}${"|".repeat(Math.max(0, fuel))}§8${"|".repeat(10 - Math.max(0, fuel))}`;
  if (cond < 100) t += `  §7Condition ${cond > 50 ? "§a" : cond > 25 ? "§6" : "§c"}${Math.round(cond)}%`;
  if (s.fuel <= 0 && !c.s && !creative(p)) t = c.e ? "§cBattery flat! Charge up at an EV charger" : "§cOut of gas! Fill up at a gas pump or pour in a gas can";
  else if (cond <= 0) t = "§cBroken down! Use a Repair Kit";
  else if (kmh === 0 && s.tick < 120) t += "  §7Jump: car menu";
  say(p, t);
}
/** The game only knows a car as a square box, so look ahead of the real bumper: anything taller than a step is a wall. */
function wall(e, c, q, speed) {
  const f = forward(e.getRotation().y), far = c.l + 0.1 + speed, dim = e.dimension;
  for (const side of [-0.42, 0, 0.42]) {
    let h = e.location.y + 0.15;                                      // climbs with the ground, one step at a time
    for (let d = 0.5; ; d = Math.min(far, d + 0.7)) {
      const at = { x: e.location.x + f.x * d * q + f.z * side * c.W, y: h, z: e.location.z + f.z * d * q - f.x * side * c.W }, b = dim.getBlock(at);
      if (b && solid(b)) { const up = b.above(); if (up && solid(up)) { if (!SOFT.test(up.typeId)) return true; } else h += 1; }
      if (d >= far) break;
    }
  }
  return false;
}
const THIN = /slab|carpet|layer|torch|flower|grass$|fern|sapling|sign|button|lever|vine|rail$|light_block|street_lamp|road_sign|traffic_cone|reflector|bush|roots|mushroom$|web|kelp|coral|wire|bed$|tripwire|banner|crop|wheat|carrots|potatoes|beetroot|sugar_cane|reeds|petals|litter|shop_light/;
const solid = (b) => !b.isAir && !b.isLiquid && !THIN.test(b.typeId) && !(b.typeId === "motorworks:garage_door" && b.permutation.getState("motorworks:open"));
function crash(e, c, s, speed, driver) {
  if (speed < 0.3) return;
  const hit = Math.min(35, (speed - 0.25) * 32); e.dimension.playSound("motorworks.crash", e.location, { volume: clamp(speed, 0.3, 1), pitch: 0.9 + Math.random() * 0.2 });
  if (!creative(driver)) e.setDynamicProperty("condition", Math.max(0, conditionOf(e) - hit));
}
function runOver(e, c, s, v, speed, driver) {
  const f = forward(e.getRotation().y), q = Math.sign(speed), at = { x: e.location.x + f.x * q * (c.l + 0.2), y: e.location.y + 0.5, z: e.location.z + f.z * q * (c.l + 0.2) };
  for (const o of e.dimension.getEntities({ location: at, maxDistance: 1.6, excludeFamilies: ["inanimate"], excludeTypes: ["minecraft:item", "minecraft:xp_orb"] })) {
    if (o.id === driver.id || o.getComponent("minecraft:riding")) continue;
    try { o.applyDamage(Math.round(v * 11), { cause: EntityDamageCause.entityAttack, damagingEntity: driver }); o.applyKnockback({ x: f.x * q * v * 2, z: f.z * q * v * 2 }, 0.35); } catch { /* can't be hurt */ }
  }
}
const SOFT = /leaves|bamboo$|melon_block|pumpkin$|cactus|hay_block|web$|glass_pane$/;
function smash(e, c, speed) {
  const f = forward(e.getRotation().y), q = Math.sign(speed), dim = e.dimension;
  for (const side of [-0.8, 0, 0.8]) for (const y of [0.3, 1.3]) {
    const p = { x: e.location.x + f.x * q * (c.l + 0.5) + f.z * side, y: e.location.y + y, z: e.location.z + f.z * q * (c.l + 0.5) - f.x * side }, b = dim.getBlock(p);
    if (b && !b.isAir && SOFT.test(b.typeId)) dim.runCommand(`setblock ${b.x} ${b.y} ${b.z} air destroy`);
  }
}
const darkOut = (dim) => dim.id !== "minecraft:overworld" || (world.getTimeOfDay() > 12600 && world.getTimeOfDay() < 23300);
// ---------------------------------------------------------------- headlights light the road: one invisible light block, moved along
function unlight(s) {
  if (!s.light) return; const { dim, p } = s.light; s.light = null;
  try { const b = world.getDimension(dim).getBlock(p); if (b?.typeId === "minecraft:light_block_13") b.setType("minecraft:air"); } catch { /* not loaded: tidied up next time */ return; }
  saveLights();
}
const saveLights = () => world.setDynamicProperty("lights", JSON.stringify([...state.values()].filter((s) => s.light).map((s) => s.light)));
function lights(e, s, speed) {
  if (s.tick % 3) return;
  if (!e.getProperty(NS + "lamps")) return unlight(s);
  const f = forward(e.getRotation().y), dim = e.dimension; let spot;
  for (const d of [7, 5, 3.5]) { const b = dim.getBlock({ x: e.location.x + f.x * d, y: e.location.y + 1.2, z: e.location.z + f.z * d }); if (b?.typeId === "minecraft:light_block_13") return; if (b?.isAir) { spot = b; break; } }
  if (!spot) return; unlight(s); spot.setType("minecraft:light_block_13"); s.light = { dim: dim.id, p: spot.location }; saveLights();
}

// ---------------------------------------------------------------- every tick
let clock = 0; const aboard = new Map();
function stepOut(p, e, seat) {
  if (!p?.isValid || p.getComponent("minecraft:riding") || p.dimension.id !== e.dimension.id || Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z) > 6) return;
  const c = kind(e), f = forward(e.getRotation().y), clear = (b) => !b || !solid(b);
  if (c.d !== undefined) return;                                                       // boats have a deck to stand on
  for (const side of seat % 2 ? [-1, 1] : [1, -1]) for (const y of [0, 1, -1]) {
    const at = { x: e.location.x + f.z * side * (c.W / 2 + 0.55), y: Math.floor(e.location.y + 0.3) + y, z: e.location.z - f.x * side * (c.W / 2 + 0.55) }, b = e.dimension.getBlock(at);
    if (b && clear(b) && clear(b.above())) return void p.teleport({ ...at, y: Math.max(at.y, e.location.y + y) });
  }
}
system.runInterval(() => {
  clock++; const seen = new Set();
  for (const p of world.getAllPlayers()) {
    const e = p.getComponent("minecraft:riding")?.entityRidingOn, c = kind(e);
    if (!c || c.t || seen.has(e.id)) continue;
    const riders = ridersOf(e); if (riders[0]?.id !== p.id) continue;                  // the first seat drives
    seen.add(e.id); aboard.set(e.id, ridersOf(e).map((r) => r.id)); try { drive(e, c, p); } catch (err) { console.warn(`${e.typeId}: ${err} ${err.stack}`); }
  }
  for (const [id, was] of aboard) {                                                    // whoever left stands beside the car, never inside it
    const e = world.getEntity(id); if (!e?.isValid) { aboard.delete(id); continue; }
    const now = ridersOf(e).map((r) => r.id); for (const r of was) if (!now.includes(r)) stepOut(world.getEntity(r), e, was.indexOf(r));
    if (now.length) aboard.set(id, now); else aboard.delete(id);
  }
  for (const [id, s] of state) if (!seen.has(id) && s.driver) {                        // got out: it stops where it is
    s.driver = undefined; const e = world.getEntity(id); unlight(s);
    if (e?.isValid) { const c = kind(e); e.setDynamicProperty("fuel", s.fuel); push(e, 0, Math.min(0, e.getVelocity().y), 0); prop(e, "brake", false); prop(e, "steer", 0); prop(e, "lamps", false); prop(e, "gear", 1); if (c.D) { prop(e, "doors", true); s.closeAt = clock + 50; } }
  }
  for (const [id, s] of state) if (s.closeAt && clock > s.closeAt) { s.closeAt = 0; const e = world.getEntity(id); if (e?.isValid && !ridersOf(e).length) prop(e, "doors", false); }
  if (clock % 2 === 0) floatBoats(seen);
  tow();
  if (clock % 1200 === 0) for (const id of state.keys()) if (!world.getEntity(id)) state.delete(id);
}, 1);
function floatBoats(seen) {
  for (const p of world.getAllPlayers()) for (const e of p.dimension.getEntities({ families: ["motorworks_boat"], location: p.location, maxDistance: 48 })) {
    if (seen.has(e.id)) continue; seen.add(e.id); const c = kind(e), surf = waterline(e); if (surf === undefined) continue;
    const v = e.getVelocity(), sink = surf - c.d - e.location.y; if (Math.abs(sink) < 0.02 && Math.abs(v.y) < 0.02 && Math.hypot(v.x, v.z) < 0.01) { push(e, 0, 0.0, 0); continue; }
    push(e, v.x * 0.9, clamp((v.y + sink * 0.2) * 0.7, -0.3, 0.3), v.z * 0.9);
  }
}
// ---------------------------------------------------------------- trailers
const towed = new Map();                                              // trailer id -> car id
function tow() {
  for (const [tid, cid] of towed) {
    const t = world.getEntity(tid), car = world.getEntity(cid);
    if (!t?.isValid || !car?.isValid || t.dimension.id !== car.dimension.id) { towed.delete(tid); const s = state.get(cid); if (s) s.trailer = false; continue; }
    const c = kind(car), k = kind(t), f = forward(car.getRotation().y), hx = car.location.x - f.x * (c.l + 0.15), hz = car.location.z - f.z * (c.l + 0.15);
    const dx = hx - t.location.x, dz = hz - t.location.z, d = Math.hypot(dx, dz) || 1, v = t.getVelocity();
    if (d > k.hz + 4) { t.tryTeleport({ x: hx - f.x * k.hz, y: car.location.y + 0.1, z: hz - f.z * k.hz }, { rotation: { x: 0, y: car.getRotation().y } }); continue; }
    const go = d - k.hz; t.setRotation({ x: 0, y: Math.atan2(-dx, dz) / rad }); push(t, (dx / d) * go, v.y, (dz / d) * go);
  }
}
function hitch(p, t, c) {
  if (towed.has(t.id)) { const s = state.get(towed.get(t.id)); if (s) s.trailer = false; towed.delete(t.id); t.setDynamicProperty("car", undefined); p.playSound("random.anvil_land", { volume: 0.3, pitch: 1.6 }); return say(p, "Trailer unhitched"); }
  let best, bd = 6;
  for (const e of t.dimension.getEntities({ families: ["motorworks_vehicle"], location: t.location, maxDistance: 9 })) {
    const k = kind(e); if (!k || k.k || k.d !== undefined || [...towed.values()].includes(e.id)) continue; const f = forward(e.getRotation().y), d = Math.hypot(e.location.x - f.x * k.l - t.location.x, e.location.z - f.z * k.l - t.location.z) - c.hz * 0.5; if (d < bd) { bd = d; best = e; }
  }
  if (!best) return say(p, "Back a car up to the trailer first");
  towed.set(t.id, best.id); t.setDynamicProperty("car", best.id); stateOf(best, kind(best)).trailer = true; p.playSound("random.anvil_land", { volume: 0.3, pitch: 1.8 }); say(p, `Hitched to the ${kind(best).n}`);
}

// ---------------------------------------------------------------- using things on a vehicle
const DYES = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"];
const hand = (p) => p.getComponent("minecraft:equippable").getEquipmentSlot(EquipmentSlot.Mainhand);
function spend(p, n = 1) { if (creative(p)) return; const h = hand(p), i = h.getItem(); if (!i) return; if (i.amount <= n) h.setItem(undefined); else { i.amount -= n; h.setItem(i); } }
function giveBack(p, i) { const left = p.getComponent("minecraft:inventory").container.addItem(i); if (left) p.dimension.spawnItem(left, p.location); }
const owns = (p, e) => { const o = get(e, "lock"); return !o || o === p.id || creative(p) && p.isSneaking; };
world.beforeEvents.playerInteractWithEntity.subscribe(tapped);
function tapped(ev) {
  const e = ev.target, c = kind(e), p = ev.player, item = ev.itemStack; if (!c) return;
  const id = item?.typeId.replace(/^minecraft:|^motorworks:/, ""), run = (fn) => { ev.cancel = true; system.run(() => { try { if (e.isValid) fn(); } catch (err) { console.warn(`${err} ${err.stack}`); } }); };
  const riding = p.getComponent("minecraft:riding");
  if (riding) { ev.cancel = true; return; }
  if (!owns(p, e)) return run(() => { say(p, "It's locked"); p.playSound("random.click", { pitch: 0.7 }); });
  const dye = id?.endsWith("_dye") ? DYES.indexOf(id.slice(0, -4)) : -1;
  if (dye >= 0) return run(() => { if (e.getProperty(NS + "color") === dye) return; prop(e, "color", dye); spend(p); e.dimension.playSound("random.fizz", e.location, { volume: 0.4, pitch: 1.6 }); });
  if (id === "spray_gun") return run(() => spray(p, e));
  if (id === "repair_kit") return run(() => { const k = conditionOf(e); if (c.t || k >= 100) return say(p, "Nothing to fix"); e.setDynamicProperty("condition", Math.min(100, k + 50)); spend(p); e.dimension.playSound("motorworks.ratchet", e.location); say(p, `Condition: ${Math.round(Math.min(100, k + 50))}%`); });
  if (id === "key_fob") return run(() => { const on = !get(e, "lock"); e.setDynamicProperty("lock", on ? p.id : undefined); prop(e, "doors", false); e.dimension.playSound("motorworks.horn", e.location, { volume: 0.25, pitch: on ? 1.5 : 1.8 }); say(p, on ? "Locked" : "Unlocked"); });
  if (id === "gas_can" || id === "gasoline_bucket") return run(() => pour(p, e, c, id));
  if (p.isSneaking && !item) return run(() => pickUp(p, e, c));
  if (c.t) return run(() => hitch(p, e, c));
  if (c.D && !e.getProperty(NS + "doors")) return run(() => { prop(e, "doors", true); stateOf(e, c).closeAt = clock + 160; e.dimension.playSound("random.door_open", e.location, { pitch: 1.3, volume: 0.6 }); say(p, "Tap again to get in"); });
  // otherwise the game seats them
}
function pour(p, e, c, id) {
  if (c.t || c.s || c.e) return say(p, c.e ? "This one's electric: use an EV charger" : "It has no tank");
  const s = stateOf(e, c), room = c.T - s.fuel; if (room < 0.5) return say(p, "The tank is already full");
  if (id === "gasoline_bucket") { s.fuel = Math.min(c.T, s.fuel + 20); if (!creative(p)) { spend(p); giveBack(p, new ItemStack("minecraft:bucket")); } }
  else { const h = hand(p), it = h.getItem(), has = it.getDynamicProperty("litres") ?? 0; if (has <= 0) return say(p, "The gas can is empty. Fill it at a gas pump"); const n = Math.min(room, has); s.fuel += n; if (!creative(p)) h.setItem(can(has - n)); }
  e.setDynamicProperty("fuel", s.fuel); e.dimension.playSound("bucket.empty_water", e.location); say(p, `Tank: ${Math.round(s.fuel)} / ${c.T} L`);
}
export function can(litres) { const i = new ItemStack("motorworks:gas_can"); i.setDynamicProperty("litres", litres); i.setLore([`§7${Math.round(litres)} / 20 L`]); return i; }
function pickUp(p, e, c) {
  if (ridersOf(e).length) return say(p, "Someone's in it"); const i = new ItemStack(`${e.typeId}_item`); i.setDynamicProperty("color", e.getProperty(NS + "color")); i.setDynamicProperty("fuel", fuelOf(e, c)); i.setDynamicProperty("condition", conditionOf(e));
  if (!c.t) i.setLore([`§7${COLORS[e.getProperty(NS + "color")]}`, `§7Condition ${Math.round(conditionOf(e))}%`]); state.delete(e.id); towed.delete(e.id); e.remove(); giveBack(p, i); p.playSound("random.pop");
}
async function spray(p, e) { const r = await buttons(new ActionFormData().title("Spray Gun").body("Pick a colour"), COLORS).show(p); if (!r.canceled && e.isValid) { prop(e, "color", r.selection); e.dimension.playSound("random.fizz", e.location, { volume: 0.4, pitch: 1.6 }); } }
const buttons = (form, l) => { for (const t of l) form.button(t); return form; };
async function menu(p, e, c) {
  const s = stateOf(e, c), lamp = s.lamps === undefined ? "auto" : s.lamps ? "on" : "off", rows = [[`Headlights: ${lamp}`, () => { s.lamps = s.lamps === undefined ? true : s.lamps ? false : undefined; }], ["Horn", () => e.dimension.playSound("motorworks.horn", e.location, { pitch: c.h, volume: 1.2 })]];
  if (e.typeId === "motorworks:police") rows.push([`Lights and siren: ${e.getProperty(NS + "siren") ? "on" : "off"}`, () => prop(e, "siren", !e.getProperty(NS + "siren"))]);
  rows.push([get(e, "lock") ? "Unlock" : "Lock (only you can use it)", () => e.setDynamicProperty("lock", get(e, "lock") ? undefined : p.id)], ["Get out", () => e.getComponent("minecraft:rideable").ejectRider(p)]);
  const r = await buttons(new ActionFormData().title(c.n).body(`Tank ${Math.round(s.fuel)} / ${c.T} L\nCondition ${Math.round(conditionOf(e))}%`), rows.map((q) => q[0])).show(p); if (!r.canceled && e.isValid) rows[r.selection][1]();
}

// ---------------------------------------------------------------- items
function place(p, item, at) {
  const id = item.typeId.replace(/_item$/, ""), c = CARS[id.slice(NS.length)]; if (!c) return;
  if (c.d !== undefined) { const w = p.getBlockFromViewDirection({ includeLiquidBlocks: true, maxDistance: 7 })?.block; if (w && /water$/.test(w.typeId)) at = { x: w.x + 0.5, y: w.y + 0.6, z: w.z + 0.5 }; }
  if (!at) return; const e = p.dimension.spawnEntity(id, at, { initialRotation: p.getRotation().y, initialPersistence: true }); e.setRotation({ x: 0, y: p.getRotation().y });
  for (const k of ["fuel", "condition"]) { const v = item.getDynamicProperty(k); if (v !== undefined && !c.t) e.setDynamicProperty(k, v); }
  const col = item.getDynamicProperty("color"); if (col !== undefined) prop(e, "color", col); spend(p); p.dimension.playSound("dig.stone", at, { pitch: 0.8 });
}
const lastUse = new Map();
const once = (p) => { const t = lastUse.get(p.id); lastUse.set(p.id, system.currentTick); return t === undefined || system.currentTick - t > 4; };
system.beforeEvents.startup.subscribe((ev) => {
  const r = ev.itemComponentRegistry;
  ev.blockComponentRegistry.registerCustomComponent("motorworks:pump", { onPlayerInteract({ player, block }) { if (player) usePump(player, block); } });
  r.registerCustomComponent("motorworks:vehicle", {
    onUseOn({ source, block, blockFace, itemStack }) { if (!once(source)) return; const b = /short_grass|tall_grass|snow_layer|flower|fern/.test(block.typeId) ? block : block.above() ?? block; const top = { x: b.x + 0.5, y: b.y + 0.01, z: b.z + 0.5 }; system.run(() => place(source, itemStack, top)); },
    onUse({ source, itemStack }) { if (itemStack && CARS[itemStack.typeId.replace(/_item$/, "").slice(NS.length)]?.d !== undefined && once(source)) system.run(() => place(source, itemStack)); },
  });
  r.registerCustomComponent("motorworks:catalogue", { onUse({ source }) { system.run(() => catalogue(source)); } });
});
async function catalogue(p) {
  const have = Object.entries(CARS).filter(([, c]) => !c.t && c.p), eras = [...new Set(have.map(([, c]) => c.c ?? -1))].sort((a, b) => a - b), name = (d) => (d < 0 ? "The originals" : DECADES[d]);
  const a = await buttons(new ActionFormData().title("Showroom Catalogue").body("Pick a decade"), eras.map(name)).show(p); if (a.canceled) return; const list = have.filter(([, c]) => (c.c ?? -1) === eras[a.selection]).filter(([id]) => { try { new ItemStack(`${NS}${id}_item`); return true; } catch { return false; } });
  if (!list.length) return void (await new ActionFormData().title(name(eras[a.selection])).body("These cars come in the showroom packs. Add the one for this decade to your world to order them.").button("OK").show(p));
  const b = await buttons(new ActionFormData().title(name(eras[a.selection])), list.map(([, c]) => `${c.n}\n§2${c.p} emeralds`)).show(p); if (b.canceled) return; const [id, c] = list[b.selection];
  const m = await new ModalFormData().title(c.n).dropdown("Colour", COLORS, { defaultValueIndex: 14 }).submitButton(`Order for ${c.p} emeralds`).show(p); if (m.canceled) return;
  if (!creative(p) && !pay(p, c.p)) return say(p, `That costs ${c.p} emeralds`);
  const i = new ItemStack(`${NS}${id}_item`); i.setDynamicProperty("color", m.formValues[0]); i.setLore([`§7${COLORS[m.formValues[0]]}`]); giveBack(p, i); p.playSound("random.orb"); say(p, `Enjoy your ${c.n}!`);
}
function pay(p, n) {
  const inv = p.getComponent("minecraft:inventory").container; let have = 0; for (let i = 0; i < inv.size; i++) if (inv.getItem(i)?.typeId === "minecraft:emerald") have += inv.getItem(i).amount; if (have < n) return false;
  for (let i = 0; i < inv.size && n > 0; i++) { const s = inv.getItem(i); if (s?.typeId !== "minecraft:emerald") continue; const k = Math.min(n, s.amount); n -= k; if (k === s.amount) inv.setItem(i, undefined); else { s.amount -= k; inv.setItem(i, s); } } return true;
}

// ---------------------------------------------------------------- pumps fill the nearest car
const filling = new Map();
function usePump(p, block) {
  const pump = pumpAt(block); if (!pump || !once(p)) return; const h = hand(p), it = h.getItem(), stock = stockOf(pump);
  if (it?.typeId === "motorworks:gasoline_bucket" && !pump.electric) { if (stock > 1980) return say(p, "The pump is full"); setStock(pump, stock + 20); if (!creative(p)) { spend(p); giveBack(p, new ItemStack("minecraft:bucket")); } block.dimension.playSound("bucket.empty_water", block.location); return say(p, `Pump: ${Math.round(stock + 20)} L`); }
  if (it?.typeId === "motorworks:gas_can" && !pump.electric) { const has = it.getDynamicProperty("litres") ?? 0, n = Math.min(20 - has, creative(p) ? 20 : stock); if (n < 0.5) return say(p, has >= 19.5 ? "The gas can is full" : "The pump is empty. Pour in buckets of gasoline"); if (!creative(p)) setStock(pump, stock - n); h.setItem(can(has + n)); block.dimension.playSound("bucket.fill_water", block.location); return say(p, `Gas can: ${Math.round(has + n)} L`); }
  if (filling.has(pump.key)) { filling.delete(pump.key); return say(p, "Stopped"); }
  let best, bd = 7; for (const e of block.dimension.getEntities({ families: ["motorworks_vehicle"], location: block.center(), maxDistance: 7 })) { const c = kind(e), d = Math.hypot(e.location.x - block.x - 0.5, e.location.z - block.z - 0.5); if (c && !c.s && !!c.e === !!pump.electric && d < bd) { bd = d; best = e; } }
  if (!best) return say(p, pump.electric ? "Park an electric car next to the charger" : `Park a car next to the pump${creative(p) ? "" : `  (${Math.round(stock)} L in the pump)`}`);
  if (!pump.electric && stock < 0.5 && !creative(p)) return say(p, "The pump is empty. Pour in buckets of gasoline"); filling.set(pump.key, { pump, car: best.id, player: p.id, free: creative(p) || pump.electric });
}
system.runInterval(() => {
  for (const [key, q] of filling) {
    const e = world.getEntity(q.car), p = world.getEntity(q.player), c = kind(e); if (!e?.isValid || !c || Math.hypot(e.location.x - q.pump.x, e.location.z - q.pump.z) > 8) { filling.delete(key); continue; }
    const s = stateOf(e, c), stock = q.free ? 999 : stockOf(q.pump), n = Math.min(1.5, c.T - s.fuel, stock); s.fuel += n; if (!q.free) setStock(q.pump, stock - n); e.setDynamicProperty("fuel", s.fuel);
    if (p) say(p, `${c.e ? "Charging" : "Filling"}: ${Math.round(s.fuel)} / ${c.T}${c.e ? "" : " L"}`); if (system.currentTick % 12 < 4) e.dimension.playSound("bucket.fill_water", e.location, { volume: 0.2, pitch: 0.7 });
    if (n < 0.01) { filling.delete(key); if (p) say(p, stock < 0.01 ? "The pump ran dry" : c.e ? "Fully charged" : "Tank full"); }
  }
}, 4);
world.afterEvents.worldLoad.subscribe(() => {
  try { for (const l of JSON.parse(world.getDynamicProperty("lights") ?? "[]")) { const b = world.getDimension(l.dim).getBlock(l.p); if (b?.typeId === "minecraft:light_block_13") b.setType("minecraft:air"); } } catch { /* far away: it will be found when a car drives there */ }
});
world.afterEvents.entityLoad.subscribe(({ entity }) => { const c = kind(entity), car = c?.t && entity.getDynamicProperty("car"); if (car) { towed.set(entity.id, car); system.runTimeout(() => { const o = world.getEntity(car); if (o) stateOf(o, kind(o)).trailer = true; }, 20); } });
