package com.motorworks.client;

import com.motorworks.CarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Entity hitboxes are square, so the ends of a bus, RV or box truck stick out past theirs. After vanilla
 * picks its target each frame, this traces the crosshair against each vehicle's real, yaw-turned body box
 * and targets the vehicle if that is the nearest thing hit.
 */
public final class CarTargeting {
    private CarTargeting() {
    }

    public static void update(float td) {
        Minecraft mc = Minecraft.getInstance();
        Entity cam = mc.getCameraEntity();
        if (cam == null || mc.level == null || mc.gameMode == null) {
            return;
        }
        Vec3 eye = cam.getEyePosition(td), dir = cam.getViewVector(td);
        double reach = Math.min(4.5, mc.player.entityInteractionRange());

        // Standing inside a walk-in vehicle: aim at what's in front of you inside it, not the whole vehicle
        // (vanilla would pick it at distance 0, since your eyes are inside its hitbox).
        for (Entity v : mc.level.getEntities(cam, cam.getBoundingBox().inflate(8), e -> com.motorworks.WalkIn.roomOf(e) != null)) {
            double[] in = com.motorworks.WalkIn.lookInside(v, eye, dir);
            if (in == null) {
                continue;
            }
            HitResult blocks = cam.pick(reach, td, false);
            if (in[4] == 4 || in[3] > reach || blocks.getLocation().distanceTo(eye) < in[3]) {
                mc.hitResult = blocks;                     // out through the doorway, or nothing in reach
                mc.crosshairPickEntity = null;
            } else {
                mc.hitResult = new EntityHitResult(v, com.motorworks.WalkIn.toWorld(v, in[0], in[1], in[2]));
                mc.crosshairPickEntity = v;
            }
            return;
        }
        double cur = mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS
                ? reach : Math.min(reach, mc.hitResult.getLocation().distanceTo(eye));
        Entity best = null;
        for (Entity car : mc.level.getEntities(cam, cam.getBoundingBox().inflate(10),
                c -> (c instanceof CarEntity || c instanceof com.motorworks.TrailerEntity) && c != cam.getVehicle() && !c.isRemoved())) {
            float[] ext = car instanceof CarEntity ce ? ce.getCarType().extent() : ((com.motorworks.TrailerEntity) car).extent();
            double r = Math.toRadians(car.getViewYRot(td));
            Vec3 left = new Vec3(Math.cos(r), 0, Math.sin(r)), fwd = new Vec3(-Math.sin(r), 0, Math.cos(r));
            Vec3 e = eye.subtract(car.getPosition(td));
            double[] o = {e.dot(left), e.y, e.dot(fwd)};
            double[] d = {dir.dot(left), dir.y, dir.dot(fwd)};
            double[] lo = {-ext[0], 0, ext[1]}, hi = {ext[0], ext[3], ext[2]};
            double t0 = 0, t1 = cur;
            boolean hit = true;
            for (int a = 0; a < 3 && hit; a++) {
                if (Math.abs(d[a]) < 1e-9) {
                    hit = o[a] >= lo[a] && o[a] <= hi[a];
                } else {
                    double ta = (lo[a] - o[a]) / d[a], tb = (hi[a] - o[a]) / d[a];
                    t0 = Math.max(t0, Math.min(ta, tb));
                    t1 = Math.min(t1, Math.max(ta, tb));
                    hit = t0 <= t1;
                }
            }
            if (hit && t0 < cur) {
                cur = t0;
                best = car;
            }
        }
        if (best != null) {
            mc.hitResult = new EntityHitResult(best, eye.add(dir.scale(cur)));
            mc.crosshairPickEntity = best;
        }
    }
}
