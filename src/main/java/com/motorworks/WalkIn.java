package com.motorworks;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/**
 * Vehicles you can walk around inside (the RV's living area, the camper trailer). Their floor, walls, roof and
 * furniture are solid boxes in the vehicle's own frame; the collision code turns them with the vehicle and hands them
 * to anything moving nearby, so you can step in through the open door, stand on the roof, and get carried along when
 * someone drives off. The door gap only opens while the door does.
 *
 * Boxes are in model pixels: +x left, +y up from the body base, +z forward (the same space the models are drawn in).
 */
public final class WalkIn {
    private WalkIn() {
    }

    public static final class Room {
        /** Solid boxes {x0, y0, z0, x1, y1, z1, door} (px); door = 1 for the panel that swings open. */
        final float[][] solid;
        /** The walkable inside {x0, y0, z0, x1, y1, z1} (px): floor top to ceiling, wall to wall. */
        final float[] inner;
        /** The door: z range, bottom and top (px), and which side (+1 left, -1 right). */
        public final float doorZr, doorZf, doorY0, doorY1, doorSide;
        /** Seats from this index up are inside the room (sat in and left from inside). */
        public final int firstSeat;
        /** Where you stand when you get up from a seat: aisle x (px). */
        final float aisleX;
        /** The kitchen cupboards, clicked from inside for the pantry (px box), or null. */
        final float[] pantry;
        /** Which of the vehicle's door bits opens the door (cars); the camper keeps its own flag. */
        public int doorBit = 3;
        /** Standing-up spot from a seat: along x instead of the aisle (open decks: next to the seat). */
        boolean besideSeat;

        Room bit(int b) {
            doorBit = b;
            return this;
        }

        Room beside() {
            besideSeat = true;
            return this;
        }

        Room(float[][] solid, float[] inner, float doorZr, float doorZf, float doorY0, float doorY1, float doorSide,
             int firstSeat, float aisleX, float[] pantry) {
            this.solid = solid;
            this.inner = inner;
            this.doorZr = doorZr;
            this.doorZf = doorZf;
            this.doorY0 = doorY0;
            this.doorY1 = doorY1;
            this.doorSide = doorSide;
            this.firstSeat = firstSeat;
            this.aisleX = aisleX;
            this.pantry = pantry;
        }
    }

    // ------------------------------------------------------------------ the rooms

    /** Kestrel Wanderer: camper shell -60..26 px, walls 18..20, floor at 10.4, ceiling 48, door on the right at -16..0. */
    public static final Room RV = new Room(new float[][]{
            {-20, 8, -60, 20, 10.4f, 26, 0},                    // floor
            {18, 10.4f, -60, 20, 48, 26, 0},                    // left wall
            {-20, 10.4f, -60, -18, 48, -16, 0},                 // right wall, behind the door
            {-20, 10.4f, 0, -18, 48, 26, 0},                    //   ahead of it
            {-20, 10.4f, -16, -18, 44, 0, 1},                   //   the door itself
            {-20, 44, -16, -18, 48, 0, 0},                      //   over the door
            {-20, 10.4f, -60, 20, 48, -58, 0},                  // back wall
            {-20, 10.4f, 24.5f, 20, 48, 26, 0},                 // bulkhead behind the cab
            {-20, 48, -60, 20, 50, 26, 0},                      // roof
            {-20, 30, 26, 20, 50, 44, 0},                       // over-cab bunk
            {-16, 6, 26, 16, 30, 40, 0},                        // cab
            {-16, 6, 40, 16, 20, 71, 0},                        // bonnet
            {12, 10.4f, -44, 17.9f, 19, -24, 0},                // wheel tubs
            {-17.9f, 10.4f, -44, -12, 19, -24, 0},
            {-17.9f, 10.4f, -58, 17.9f, 21.5f, -44, 0},         // bed
            {-17.8f, 10.4f, -40, -10, 24.6f, -26, 0},           // kitchen counter
            {6, 10.4f, -7, 17.9f, 15.5f, 20, 0},                // dinette benches
            {6, 18.8f, 2, 17.9f, 19.6f, 11, 0},                 // table
            {-23, 4.5f, -15, -20, 5.5f, -1, 0},                 // entry step
    }, new float[]{-18, 10.4f, -58, 18, 48, 24.5f}, -16, 0, 10.4f, 44, -1, 2, -1, new float[]{-17.9f, 10.4f, -40, -9.5f, 46, -26});

    /** Camper trailer: walls at 17.6, floor at 13, ceiling 45, door on the right at 7..23 (ahead of the wheel). */
    public static final Room CAMPER = new Room(new float[][]{
            {-17.6f, 8, -35.2f, 17.6f, 13, 25.6f, 0},           // floor
            {16.6f, 13, -35.2f, 17.6f, 45, 25.6f, 0},           // left wall
            {-17.6f, 13, -35.2f, -16.6f, 45, 7, 0},             // right wall, behind the door
            {-17.6f, 13, 23, -16.6f, 45, 25.6f, 0},             //   ahead of it
            {-17.6f, 13, 7, -16.6f, 43, 23, 1},                 //   the door
            {-17.6f, 43, 7, -16.6f, 45, 23, 0},                 //   over it
            {-17.6f, 13, 24.6f, 17.6f, 45, 25.6f, 0},           // front wall
            {-17.6f, 13, -35.2f, 17.6f, 45, -34.2f, 0},         // back wall
            {-17.6f, 45, -35.2f, 17.6f, 46, 25.6f, 0},          // roof
            {-16.6f, 13, -34.2f, 16.6f, 22.5f, -20, 0},         // bed
            {-16.6f, 13, -19, -8, 25.6f, 5, 0},                 // kitchen
            {6, 13, 0, 16.6f, 18, 24.6f, 0},                    // dinette benches
            {6, 21, 8, 16.6f, 22, 17, 0},                       // table
            {-20.6f, 6, 8, -17.6f, 7, 22, 0},                   // entry step
    }, new float[]{-16.6f, 13, -34.2f, 16.6f, 45, 24.6f}, 7, 23, 13, 43, -1, 0, -1, new float[]{-16.6f, 13, -19, -8, 45, 5});

    /**
     * Halden Mariner: main deck at 20 px inside bulwarks and rails (to 30), raised foredeck at 24, a cabin with its door
     * in the back wall, aft benches either side of a walkway, and steps up from the swim platform through a gate.
     */
    public static final Room YACHT = new Room(new float[][]{
            {-22.6f, 0, -64, 22.6f, 20, 30, 0},                 // hull up to the main deck
            {-22.6f, 0, 30, 22.6f, 24, 48, 0},                  // foredeck
            {-14, 0, 48, 14, 24, 58, 0},
            {-6, 0, 58, 6, 24, 64, 0},
            {22.6f, 0, -64, 26.4f, 30, 30, 0},                  // bulwarks and rails
            {-26.4f, 0, -64, -22.6f, 30, 30, 0},
            {22.6f, 24, 30, 26.4f, 34, 48, 0},
            {-26.4f, 24, 30, -22.6f, 34, 48, 0},
            {14, 24, 48, 22.6f, 34, 58, 0},
            {-22.6f, 24, 48, -14, 34, 58, 0},
            {6, 24, 58, 14, 34, 64, 0},
            {-14, 24, 58, -6, 34, 64, 0},
            {-6, 24, 64, 6, 34, 66, 0},
            {-26.4f, 20, -64, -8, 30, -62, 0},                  // transom, either side of the gate
            {8, 20, -64, 26.4f, 30, -62, 0},
            {-8, 9, -68, 8, 13, -66, 0},                        // boarding steps
            {-8, 9, -66, 8, 17, -64, 0},
            {-18, 7, -72, 18, 9, -64, 0},                       // swim platform
            {14, 20, -22, 15, 52, 26, 0},                       // cabin walls
            {-15, 20, -22, -14, 52, 26, 0},
            {-15, 20, 25, 15, 52, 26, 0},
            {-15, 20, -22, -8, 52, -21, 0},
            {8, 20, -22, 15, 52, -21, 0},
            {-8, 20, -22, 8, 50, -21, 1},                       //   its door
            {-8, 50, -22, 8, 52, -21, 0},
            {-16, 52, -26, 16, 54, 28, 0},                      // cabin roof
            {-13, 20, 21, 13, 36, 25, 0},                       // dash
            {2, 20, 11, 10.8f, 27.3f, 19, 0},                      // helm seats
            {-10.8f, 20, 11, -2, 27.3f, 19, 0},
            {-14, 20, -18, -3, 27.3f, 4, 0},                    // settee
            {6, 20, -58, 22.6f, 27.3f, -46, 0},                 // aft benches
            {-22.6f, 20, -58, -6, 27.3f, -46, 0},
            {-12, 24, 34, 12, 28, 50, 0},                       // sun pad
    }, new float[]{-22.6f, 20, -64, 22.6f, 60, 64}, 0, 0, 0, 0, 0, 0, 0, null).bit(0).beside();

    public static Room roomOf(Entity e) {
        if (e instanceof CarEntity car) {
            CarType t = car.getCarType();
            return t == CarType.RV ? RV : t == CarType.YACHT ? YACHT : null;
        }
        if (e instanceof TrailerEntity t) {
            return t.type == TrailerType.CAMPER ? CAMPER : null;
        }
        return null;
    }

    /** Height of the model's y = 0 above the entity's feet. */
    public static double base(Entity e) {
        return e instanceof CarEntity car ? car.bodyBase() : 0.0;
    }

    public static boolean doorOpen(Entity e) {
        if (e instanceof CarEntity car) {
            Room r = roomOf(car);
            return r != null && car.isDoorOpen(r.doorBit);      // the RV's living-area door, the yacht's cabin door
        }
        return e instanceof TrailerEntity t && t.isDoorOpen();
    }

    // ------------------------------------------------------------------ frames

    private static final float P = 1f / 16f;

    /** World point -> model {x, y, z} (blocks). */
    public static double[] toLocal(Entity v, Vec3d p) {
        double r = Math.toRadians(v.getYaw()), c = Math.cos(r), s = Math.sin(r);
        double dx = p.x - v.getX(), dz = p.z - v.getZ();
        return new double[]{dx * c + dz * s, p.y - v.getY() - base(v), -dx * s + dz * c};
    }

    /** Model direction -> world. */
    private static Vec3d dirToLocal(Entity v, Vec3d d) {
        double r = Math.toRadians(v.getYaw()), c = Math.cos(r), s = Math.sin(r);
        return new Vec3d(d.x * c + d.z * s, d.y, -d.x * s + d.z * c);
    }

    public static Vec3d toWorld(Entity v, double lx, double ly, double lz) {
        double r = Math.toRadians(v.getYaw()), c = Math.cos(r), s = Math.sin(r);
        return new Vec3d(v.getX() + lx * c - lz * s, v.getY() + base(v) + ly, v.getZ() + lx * s + lz * c);
    }

    // ------------------------------------------------------------------ collision

    /** Adds the turned room boxes of every walk-in vehicle near {@code box} to {@code shapes} (for {@code mover}). */
    /** Walk-in vehicles that have ticked lately (they add themselves), so movers don't search the world each move. */
    private static final java.util.Set<Entity> LIVE = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void register(Entity v) {
        LIVE.add(v);
    }

    public static List<VoxelShape> collide(Entity mover, Box box, List<VoxelShape> shapes) {
        if (LIVE.isEmpty() || box.getAverageSideLength() > 16) {
            return shapes;
        }
        List<VoxelShape> out = null;
        for (Entity v : LIVE) {
            if (v.isRemoved()) {
                LIVE.remove(v);
                continue;
            }
            if (v == mover || v.getEntityWorld() != mover.getEntityWorld() || v == mover.getVehicle() || v.hasPassenger(mover)
                    || v.squaredDistanceTo(box.getCenter()) > 100) {
                continue;
            }
            if (out == null) {
                out = new ArrayList<>(shapes);
            }
            addShapes(v, roomOf(v), box, out);
        }
        return out == null ? shapes : out;
    }

    private static void addShapes(Entity v, Room room, Box box, List<VoxelShape> out) {
        double r = Math.toRadians(v.getYaw()), c = Math.cos(r), s = Math.sin(r);
        double vy = v.getY() + base(v);
        // the query box in the vehicle's frame (a rectangle round its four turned corners)
        double qx0 = 1e9, qx1 = -1e9, qz0 = 1e9, qz1 = -1e9;
        for (double wx : new double[]{box.minX, box.maxX}) {
            for (double wz : new double[]{box.minZ, box.maxZ}) {
                double dx = wx - v.getX(), dz = wz - v.getZ();
                double lx = dx * c + dz * s, lz = -dx * s + dz * c;
                qx0 = Math.min(qx0, lx); qx1 = Math.max(qx1, lx);
                qz0 = Math.min(qz0, lz); qz1 = Math.max(qz1, lz);
            }
        }
        boolean open = doorOpen(v);
        boolean square = Math.abs(s) < 1e-4 || Math.abs(c) < 1e-4;
        for (float[] b : room.solid) {
            if (b[6] > 0 && open) {
                continue;                                       // the doorway
            }
            double y0 = vy + b[1] * P, y1 = vy + b[4] * P;
            if (y1 < box.minY || y0 > box.maxY) {
                continue;
            }
            double x0 = Math.max(b[0] * P, qx0), x1 = Math.min(b[3] * P, qx1);
            double z0 = Math.max(b[2] * P, qz0), z1 = Math.min(b[5] * P, qz1);
            if (x0 >= x1 || z0 >= z1) {
                continue;
            }
            if (square) {
                addCell(v, c, s, x0, x1, z0, z1, y0, y1, out);
                continue;
            }
            // a turned box becomes a run of small cells, each wrapped in its own upright box
            double cell = 0.125;
            int nx = Math.max(1, (int) Math.ceil((x1 - x0) / cell)), nz = Math.max(1, (int) Math.ceil((z1 - z0) / cell));
            double cx = (x1 - x0) / nx, cz = (z1 - z0) / nz;
            for (int i = 0; i < nx; i++) {
                for (int k = 0; k < nz; k++) {
                    addCell(v, c, s, x0 + i * cx, x0 + (i + 1) * cx, z0 + k * cz, z0 + (k + 1) * cz, y0, y1, out);
                }
            }
        }
    }

    private static void addCell(Entity v, double c, double s, double x0, double x1, double z0, double z1, double y0, double y1,
                                List<VoxelShape> out) {
        double mx = (x0 + x1) / 2, mz = (z0 + z1) / 2, hx = (x1 - x0) / 2, hz = (z1 - z0) / 2;
        double wx = v.getX() + mx * c - mz * s, wz = v.getZ() + mx * s + mz * c;
        double ex = hx * Math.abs(c) + hz * Math.abs(s), ez = hx * Math.abs(s) + hz * Math.abs(c);
        out.add(VoxelShapes.cuboid(wx - ex, y0, wz - ez, wx + ex, y1, wz + ez));
    }

    // ------------------------------------------------------------------ being inside

    /** Is this entity standing (feet) inside the room? */
    public static boolean inside(Entity v, Entity e) {
        Room room = roomOf(v);
        if (room == null || e.hasVehicle()) {
            return false;
        }
        double[] l = toLocal(v, e.getEntityPos());
        float[] in = room.inner;
        return l[0] > in[0] * P - 0.05 && l[0] < in[3] * P + 0.05 && l[2] > in[2] * P - 0.05 && l[2] < in[5] * P + 0.05
                && l[1] > in[1] * P - 0.4 && l[1] < in[4] * P - 0.5;
    }

    /** Is this entity standing on (in or on top of) the vehicle, so it should ride along? */
    public static boolean onBoard(Entity v, Entity e) {
        Room room = roomOf(v);
        if (room == null || e.hasVehicle()) {
            return false;
        }
        double[] l = toLocal(v, e.getEntityPos());
        float[] f = room.solid[0];
        float roof = room.inner[4] + 2;
        return l[0] > f[0] * P - 0.1 && l[0] < f[3] * P + 0.1 && l[2] > f[2] * P - 0.1 && l[2] < f[5] * P + 0.1
                && l[1] > f[4] * P - 0.35 && l[1] < roof * P + 0.4;
    }

    /** Any walk-in vehicle this entity is standing in or on (for the server's "flying" check). */
    public static boolean standingOnAny(Entity e) {
        for (Entity v : LIVE) {
            if (!v.isRemoved() && v.getEntityWorld() == e.getEntityWorld() && onBoard(v, e)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Where a look from inside lands: {x, y, z (blocks, model), distance, what} with what = 0 wall/furniture,
     * 1 the (shut) door, 2 the pantry, 3 the open doorway, 4 nothing (open air: out over the side).
     * Null if the eye isn't inside.
     */
    public static double[] lookInside(Entity v, Vec3d eye, Vec3d dir) {
        Room room = roomOf(v);
        if (room == null) {
            return null;
        }
        double[] o = toLocal(v, eye);
        Vec3d d = dirToLocal(v, dir);
        float[] in = room.inner;
        if (o[0] < in[0] * P || o[0] > in[3] * P || o[2] < in[2] * P || o[2] > in[5] * P || o[1] < in[1] * P || o[1] > in[4] * P) {
            return null;
        }
        double[] dv = {d.x, d.y, d.z};
        boolean open = doorOpen(v);
        double t = 6.0;
        int what = 4;
        for (float[] b : room.solid) {
            double tb = slab(o, dv, b);
            if (tb > 1e-4 && tb < t) {
                if (b[6] > 0) {
                    t = tb;
                    what = open ? 3 : 1;                         // the door panel (or the gap it leaves)
                    continue;
                }
                t = tb;
                what = 0;
            }
        }
        if (open && what == 3) {
            // through the open doorway: whatever lies beyond it
            double t2 = 6.0;
            int w2 = 4;
            for (float[] b : room.solid) {
                if (b[6] > 0) {
                    continue;
                }
                double tb = slab(o, dv, b);
                if (tb > t + 1e-4 && tb < t2) {
                    t2 = tb;
                    w2 = 0;
                }
            }
            if (t > 1.2) {                                      // a doorway you're right at can still be shut
                t = t2;
                what = w2 == 0 ? 0 : 4;
            }
        }
        if (room.pantry != null && what == 0) {
            double tp = slab(o, dv, room.pantry);
            if (tp > 1e-4 && tp <= t + 1e-3) {
                t = tp;
                what = 2;
            }
        }
        return new double[]{o[0] + dv[0] * t, o[1] + dv[1] * t, o[2] + dv[2] * t, t, what};
    }

    /** Entry distance of a ray (model blocks) into a px box, or -1. */
    private static double slab(double[] o, double[] d, float[] b) {
        double t0 = 0, t1 = 1e9;
        for (int a = 0; a < 3; a++) {
            double lo = b[a] * P, hi = b[a + 3] * P;
            if (Math.abs(d[a]) < 1e-9) {
                if (o[a] < lo || o[a] > hi) {
                    return -1;
                }
            } else {
                double ta = (lo - o[a]) / d[a], tb = (hi - o[a]) / d[a];
                t0 = Math.max(t0, Math.min(ta, tb));
                t1 = Math.min(t1, Math.max(ta, tb));
                if (t0 > t1) {
                    return -1;
                }
            }
        }
        return t0;
    }

    /** The seat (from firstSeat up) nearest a look point inside, within reach, or -1. */
    public static int seatNear(Room room, double[][] seats, double[] hit, java.util.function.IntPredicate free) {
        int best = -1;
        double bestD = 0.85 * 0.85;
        for (int i = room.firstSeat; i < seats.length; i++) {
            double dx = -seats[i][0] - hit[0], dz = seats[i][1] - hit[2];
            double d = dx * dx + dz * dz;
            if (d < bestD && free.test(i)) {
                best = i;
                bestD = d;
            }
        }
        return best;
    }

    /** Where to stand up from an inside seat: in the aisle beside it, on the floor. */
    public static Vec3d standUpSpot(Entity v, Room room, double seatZ) {
        return standUpSpot(v, room, 0, seatZ);
    }

    /** Where to stand up from an inside seat at model x (right +, as seats are stored) and z. */
    public static Vec3d standUpSpot(Entity v, Room room, double seatX, double seatZ) {
        if (room.besideSeat) {
            // open deck: step out in front of the seat (towards the middle), on the deck
            double x = -seatX * 0.4;
            double z = seatZ + (seatZ < -2 ? 0.95 : seatZ > 0.5 ? -0.85 : 0.0);
            return toWorld(v, x, room.inner[1] * P + 0.01, z);
        }
        double z = MathHelper.clamp(seatZ, room.inner[2] * P + 0.95, room.inner[5] * P - 0.45);
        return toWorld(v, room.aisleX * P, room.inner[1] * P + 0.01, z);
    }

    // ------------------------------------------------------------------ riding along

    /**
     * Client: keep the local player where they stand inside (or on) the vehicle as it moves and turns from
     * (ox, oy, oz, oyaw) to where it is now.
     */
    public static void carry(Entity v, double ox, double oy, double oz, float oyaw) {
        double dx = v.getX() - ox, dy = v.getY() - oy, dz = v.getZ() - oz;
        float dyaw = MathHelper.wrapDegrees(v.getYaw() - oyaw);
        if (dx * dx + dy * dy + dz * dz < 1e-8 && Math.abs(dyaw) < 1e-3) {
            return;
        }
        for (PlayerEntity p : v.getEntityWorld().getPlayers()) {
            if (!p.isMainPlayer() || p.hasVehicle()) {
                continue;
            }
            // was the player on board at the old pose?
            double r0 = Math.toRadians(oyaw), c0 = Math.cos(r0), s0 = Math.sin(r0);
            double px = p.getX() - ox, pz = p.getZ() - oz;
            double lx = px * c0 + pz * s0, lz = -px * s0 + pz * c0, ly = p.getY() - oy - base(v);
            Room room = roomOf(v);
            float[] f = room.solid[0];
            if (lx < f[0] * P - 0.1 || lx > f[3] * P + 0.1 || lz < f[2] * P - 0.1 || lz > f[5] * P + 0.1
                    || ly < f[4] * P - 0.35 || ly > (room.inner[4] + 2) * P + 0.4) {
                continue;
            }
            Vec3d to = toWorld(v, lx, ly, lz);
            p.setPosition(to.x, to.y, to.z);
            p.setYaw(p.getYaw() + dyaw);
            p.lastYaw += dyaw;
            p.setHeadYaw(p.getHeadYaw() + dyaw);
            p.setBodyYaw(p.getBodyYaw() + dyaw);
        }
    }
}
