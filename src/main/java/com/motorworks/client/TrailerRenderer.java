package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.TrailerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class TrailerRenderer extends EntityRenderer<TrailerEntity> {
    public TrailerRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 1.0f;
    }

    @Override
    public Identifier getTexture(TrailerEntity trailer) {
        return CarRenderer.TEXTURE;
    }

    @Override
    public void render(TrailerEntity trailer, float entityYaw, float tickDelta, MatrixStack ms, VertexConsumerProvider vcp, int light) {
        ms.push();
        float yaw = entityYaw;
        CarEntity car = trailer.towingCar();
        if (car != null) {
            // Pose the trailer from where the car is drawn this frame, so the coupler stays on the ball at any speed.
            Vec3d carPos = car.getLerpedPos(tickDelta);
            float carYaw = car.getYaw(tickDelta);
            double r = Math.toRadians(carYaw);
            double rear = car.getCarType().extent()[1] - 0.12;
            Vec3d hitch = carPos.add(-Math.sin(r) * rear, 0, Math.cos(r) * rear);
            Vec3d axle = trailer.getLerpedPos(tickDelta);
            double dx = hitch.x - axle.x, dz = hitch.z - axle.z;
            if (dx * dx + dz * dz > 1e-4) {
                yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            }
            yaw = carYaw + MathHelper.clamp(MathHelper.wrapDegrees(yaw - carYaw), -80f, 80f);
            double ty = Math.toRadians(yaw);
            float len = trailer.type.hitchZ;
            Vec3d pose = new Vec3d(hitch.x + Math.sin(ty) * len, axle.y, hitch.z - Math.cos(ty) * len);
            ms.translate(pose.x - axle.x, pose.y - axle.y, pose.z - axle.z);
        }
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        if (car != null) {
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(trailer.pitchTo(car.getLerpedPos(tickDelta).y, trailer.getLerpedPos(tickDelta).y)));
        }

        int sky = LightmapTextureManager.getSkyLightCoordinates(light);
        int block = LightmapTextureManager.getBlockLightCoordinates(light);
        boolean lamps = car != null && Headlights.on(car);
        boolean braking = car != null && car.getControllingPassenger() != null && car.getMeasuredAcceleration() < -0.008 && car.getMeasuredSpeed() > 0.01;
        Gfx g = new Gfx(ms, vcp, CarRenderer.TEXTURE, light, OverlayTexture.DEFAULT_UV, trailer.getColor(), lamps, braking);
        TrailerModels.draw(g, trailer.type, MathHelper.lerp(tickDelta, trailer.prevWheelSpin, trailer.wheelSpin),
                MathHelper.lerp(tickDelta, trailer.prevDoorAnim, trailer.doorAnim));
        g.finish();
        ms.pop();
        super.render(trailer, yaw, tickDelta, ms, vcp, light);
    }
}
