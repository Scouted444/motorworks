// How much gasoline each pump holds, kept with the world.
import { world } from "@minecraft/server";
const PUMPS = { "motorworks:gas_pump": false, "motorworks:plain_gas_pump": false, "motorworks:ev_charger": true };
export function pumpAt(b) {
  if (!(b?.typeId in PUMPS)) return undefined;
  const y = b.y - b.permutation.getState("motorworks:part"); return { key: `pump:${b.dimension.id}:${b.x},${y},${b.z}`, x: b.x + 0.5, y, z: b.z + 0.5, electric: PUMPS[b.typeId] };
}
export const stockOf = (p) => world.getDynamicProperty(p.key) ?? 0;
export const setStock = (p, n) => world.setDynamicProperty(p.key, n > 0.01 ? n : undefined);
