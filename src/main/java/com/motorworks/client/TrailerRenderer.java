package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.motorworks.CarEntity;
import com.motorworks.TrailerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public class TrailerRenderer extends EntityDraw<TrailerEntity> {
    public TrailerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.0f;
    }

    @Override
    void render(TrailerEntity trailer, float entityYaw, float tickDelta, PoseStack ms, Layers vcp, int light) {
        ms.pushPose();
        float yaw = entityYaw;
        CarEntity car = trailer.towingCar();
        if (car != null) {
            // Pose the trailer from where the car is drawn this frame, so the coupler stays on the ball at any speed.
            Vec3 carPos = car.getPosition(tickDelta);
            float carYaw = car.getViewYRot(tickDelta);
            double r = Math.toRadians(carYaw);
            double rear = car.getCarType().extent()[1] - 0.12;
            Vec3 hitch = carPos.add(-Math.sin(r) * rear, 0, Math.cos(r) * rear);
            Vec3 axle = trailer.getPosition(tickDelta);
            double dx = hitch.x - axle.x, dz = hitch.z - axle.z;
            if (dx * dx + dz * dz > 1e-4) {
                yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            }
            yaw = carYaw + Math.clamp(Mth.wrapDegrees(yaw - carYaw), -80f, 80f);
            double ty = Math.toRadians(yaw);
            float len = trailer.type.hitchZ;
            Vec3 pose = new Vec3(hitch.x + Math.sin(ty) * len, axle.y, hitch.z - Math.cos(ty) * len);
            ms.translate(pose.x - axle.x, pose.y - axle.y, pose.z - axle.z);
        }
        ms.rotate(Axis.YP.rotationDegrees(-yaw));
        if (car != null) {
            ms.rotate(Axis.XP.rotationDegrees(trailer.pitchTo(car.getPosition(tickDelta).y, trailer.getPosition(tickDelta).y)));
        }

        int sky = net.minecraft.util.LightCoordsUtil.sky(light);
        int block = net.minecraft.util.LightCoordsUtil.block(light);
        boolean lamps = car != null && Headlights.on(car);
        boolean braking = car != null && car.getControllingPassenger() != null && car.getMeasuredAcceleration() < -0.008 && car.getMeasuredSpeed() > 0.01;
        Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, OverlayTexture.NO_OVERLAY, trailer.getColor(), lamps, braking);
        TrailerModels.draw(g, trailer.type, Mth.lerp(tickDelta, trailer.prevWheelSpin, trailer.wheelSpin),
                Mth.lerp(tickDelta, trailer.prevDoorAnim, trailer.doorAnim));
        g.finish();
        ms.popPose();
    }
}
