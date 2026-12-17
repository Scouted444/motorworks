package com.motorworks.client;

import com.motorworks.CarEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

/**
 * Entity hitboxes are square, so the ends of a bus, RV or box truck stick out past theirs. After vanilla
 * picks its target each frame, this traces the crosshair against each vehicle's real, yaw-turned body box
 * and targets the vehicle if that is the nearest thing hit.
 */
public final class CarTargeting {
    private CarTargeting() {
    }

    public static void update(float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Entity cam = mc.getCameraEntity();
        if (cam == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        Vec3d eye = cam.getCameraPosVec(td), dir = cam.getRotationVec(td);
        double reach = Math.min(4.5, mc.interactionManager.getReachDistance());
        double cur = mc.crosshairTarget == null || mc.crosshairTarget.getType() == HitResult.Type.MISS
                ? reach : Math.min(reach, mc.crosshairTarget.getPos().distanceTo(eye));
        Entity best = null;
        for (Entity car : mc.world.getOtherEntities(cam, cam.getBoundingBox().expand(10),
                c -> (c instanceof CarEntity || c instanceof com.motorworks.TrailerEntity) && c != cam.getVehicle() && !c.isRemoved())) {
            float[] ext = car instanceof CarEntity ce ? ce.getCarType().extent() : ((com.motorworks.TrailerEntity) car).extent();
            double r = Math.toRadians(car.getYaw(td));
            Vec3d left = new Vec3d(Math.cos(r), 0, Math.sin(r)), fwd = new Vec3d(-Math.sin(r), 0, Math.cos(r));
            Vec3d e = eye.subtract(car.getLerpedPos(td));
            double[] o = {e.dotProduct(left), e.y, e.dotProduct(fwd)};
            double[] d = {dir.dotProduct(left), dir.y, dir.dotProduct(fwd)};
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
            mc.crosshairTarget = new EntityHitResult(best, eye.add(dir.multiply(cur)));
            mc.targetedEntity = best;
        }
    }
}
