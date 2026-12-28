// Blocks that do something: tall ones, linked ones, doors, signals, ramps.
import { system, world, BlockPermutation, Direction, EquipmentSlot, GameMode } from "@minecraft/server";
import { pumpAt, setStock } from "./fuel.js";
const NS = "motorworks:", SIDES = { north: [0, -1], east: [1, 0], south: [0, 1], west: [-1, 0] }, dirOf = (b) => b.permutation.getState("minecraft:cardinal_direction");
const get = (b, k) => b.permutation.getState(NS + k), set = (b, k, v) => { if (get(b, k) !== v) b.setPermutation(b.permutation.withState(NS + k, v)); };
const near = (b, d) => b.offset({ x: SIDES[d][0], y: 0, z: SIDES[d][1] });
const use = (p, h, i) => { if (p.getGameMode() === GameMode.Creative) return; if (i.amount > 1) { i.amount--; h.setItem(i); } else h.setItem(undefined); };
const LINKS = /kerb|guardrail|jersey_barrier/;
function link(b) { if (!b || !b.typeId.startsWith(NS) || !LINKS.test(b.typeId)) return; let p = b.permutation; const kerb = b.typeId.endsWith("kerb"); for (const d in SIDES) { const n = near(b, d); p = p.withState(NS + d, kerb ? !!n && /asphalt|manhole|storm_drain/.test(n.typeId) : n?.typeId === b.typeId); } if (p !== b.permutation) b.setPermutation(p); }
const linkAround = (b) => { for (const d in SIDES) link(near(b, d)); };
world.afterEvents.playerPlaceBlock.subscribe(({ block }) => { if (/asphalt/.test(block.typeId)) linkAround(block); });
function removeTall(dim, at, type, part, parts) { for (let i = 0; i < parts; i++) if (i !== part) { const o = dim.getBlock({ x: at.x, y: at.y - part + i, z: at.z }); if (o?.typeId === type && o.permutation.getState(NS + "part") === i) o.setType("minecraft:air"); } }
function phase(axis) {                                                // the two directions take turns, amber between
  const u = (world.getAbsoluteTime() + (axis === "x" ? 300 : 0)) % 600; return u < 200 ? 1 : u < 250 ? 2 : u < 580 ? 0 : 3;
}
function doorLeaf(b, open, seen = new Set()) {                        // the whole door moves together
  const q = [b]; while (q.length && seen.size < 200) { const o = q.pop(), k = `${o.x},${o.y},${o.z}`; if (seen.has(k) || o.typeId !== `${NS}garage_door`) continue; seen.add(k); set(o, "open", open); for (const n of [o.above(), o.below(), ...Object.keys(SIDES).map((d) => near(o, d))]) if (n) q.push(n); }
}
const doorTop = (b) => { if (b?.typeId === `${NS}garage_door`) set(b, "top", b.above()?.typeId !== b.typeId); };
const MARKS = 16;
system.beforeEvents.startup.subscribe(({ blockComponentRegistry: r, itemComponentRegistry: items }) => {
  // the paint roller steps through the road markings; sneak to go back
  items.registerCustomComponent("motorworks:roller", { onUseOn({ source: player, block }) {
    if (block.typeId !== `${NS}asphalt`) return; const y = player.getRotation().y, d = Math.abs(y), dir = d > 135 ? "north" : d < 45 ? "south" : y > 0 ? "west" : "east";
    block.setPermutation(block.permutation.withState(NS + "marking", (get(block, "marking") + (player.isSneaking ? MARKS - 1 : 1)) % MARKS).withState("minecraft:cardinal_direction", dir)); player.playSound("dig.slime", { volume: 0.5 });
  } });
  r.registerCustomComponent("motorworks:tall", {
    beforeOnPlayerPlace(ev, { params }) { for (let i = 1; i < params.parts; i++) { const b = ev.block.above(i); if (!b?.isAir) { ev.cancel = true; return; } } },
    onPlace({ block }, { params }) { if (get(block, "part") !== 0) return; for (let i = 1; i < params.parts; i++) { const b = block.above(i); if (b?.isAir) b.setPermutation(block.permutation.withState(NS + "part", i)); } },
    onBreak({ block, dimension, brokenBlockPermutation: p }, { params }) { const part = p.getState(NS + "part"); removeTall(dimension, block.location, p.type.id, part, params.parts); if (p.type.id.endsWith("pump")) setStock({ key: `pump:${dimension.id}:${block.x},${block.y - part},${block.z}` }, 0); },
  });
  r.registerCustomComponent("motorworks:linked", { onPlace({ block }) { link(block); linkAround(block); }, onBreak({ block }) { linkAround(block); } });
  r.registerCustomComponent("motorworks:tap", { onPlayerInteract({ block, player }, { params }) {
    const k = params.state, now = get(block, k); let next;
    if (typeof now === "boolean") next = !now; else { const all = BlockPermutation.resolve(block.typeId); let n = now + 1; try { all.withState(NS + k, n); } catch { n = 0; } next = n; }
    set(block, k, next); const part = get(block, "part"); if (part !== undefined) { const o = part ? block.below() : block.above(); if (o?.typeId === block.typeId) set(o, k, next); } player?.playSound("random.click");
  } });
  r.registerCustomComponent("motorworks:signal", { onTick({ block }) { if (get(block, "part") !== 2) return; const d = dirOf(block); set(block, "signal", phase(d === "east" || d === "west" ? "x" : "z")); } });
  r.registerCustomComponent("motorworks:ramp", { onPlace({ block }, { params }) { const up = near(block, dirOf(block)), down = block.offset({ x: -SIDES[dirOf(block)][0], y: 0, z: -SIDES[dirOf(block)][1] }); if (down?.typeId === block.typeId && dirOf(down) === dirOf(block)) set(block, "step", (get(down, "step") + 1) % params.steps); else if (up?.typeId === block.typeId && dirOf(up) === dirOf(block) && get(up, "step") > 0) set(block, "step", get(up, "step") - 1); } });
  r.registerCustomComponent("motorworks:garage_door", {
    onPlace({ block }) { for (const b of [block, block.above(), block.below()]) doorTop(b); const o = [block.below(), block.above(), ...Object.keys(SIDES).map((d) => near(block, d))].find((n) => n?.typeId === block.typeId); if (o) { let p = block.permutation.withState(NS + "open", get(o, "open")).withState("minecraft:cardinal_direction", dirOf(o)); if (p !== block.permutation) block.setPermutation(p); } },
    onBreak({ block }) { doorTop(block.below()); },
    onPlayerInteract({ block, player, face }) {
      const h = player?.getComponent("minecraft:equippable").getEquipmentSlot(EquipmentSlot.Mainhand), i = h?.getItem();
      if (i?.typeId === block.typeId) {                               // holding more of the door: build it bigger instead of opening it
        let to = block; if (face === Direction.Up || face === Direction.Down) while (to?.typeId === block.typeId) to = to.above(); else to = near(block, face.toLowerCase());
        if (to?.isAir) { to.setPermutation(block.permutation); for (const n of [to, to.above(), to.below()]) doorTop(n); use(player, h, i); block.dimension.playSound("dig.iron", to.location); } return;
      }
      const open = !get(block, "open"); doorLeaf(block, open); block.dimension.playSound(open ? "open.iron_door" : "close.iron_door", block.location, { pitch: 0.6 }); },
  });
  r.registerCustomComponent("motorworks:tyres", { onPlayerInteract({ block, player }) { const h = player?.getComponent("minecraft:equippable").getEquipmentSlot(EquipmentSlot.Mainhand), i = h?.getItem(); if (i?.typeId !== block.typeId || get(block, "tyres") > 3) return; set(block, "tyres", get(block, "tyres") + 1); use(player, h, i); } });
});
