package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.CarType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;

/**
 * Draws your own arms, in your skin, when you look around from a car seat in first person: hands on the steering
 * wheel (riding round the rim as it turns, dropping to the shifter at gear changes) or resting on your knees as a
 * passenger. Drawn in the car's frame, so the arms sit in the cabin exactly like the third-person model's would.
 * Vanilla's floating first-person hand is hidden meanwhile (see HeldItemRendererMixin).
 */
@Environment(EnvType.CLIENT)
public final class FirstPersonArms {
    private FirstPersonArms() {
    }

    /** True when the local player is sitting in a car and looking through their own eyes. */
    public static boolean active() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        return player != null && player.getVehicle() instanceof CarEntity car && !car.getCarType().isBike()
                && client.options.getPerspective().isFirstPerson() && client.getCameraEntity() == player;
    }

    /** Called from CarRenderer inside the car body's transform (car model space). */
    static void render(CarEntity car, MatrixStack ms, VertexConsumerProvider vcp, int light, float partial) {
        if (!active() || MinecraftClient.getInstance().player.getVehicle() != car) {
            return;
        }
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        EntityRenderer<? super ClientPlayerEntity> renderer = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerEntityRenderer playerRenderer)) {
            return;
        }
        DriverPose.Arm[] arms = DriverPose.solve(car, player, partial, 0f);
        if (arms == null) {
            return;
        }
        PlayerEntityModel<AbstractClientPlayerEntity> model = playerRenderer.getModel();
        CarType type = car.getCarType();
        double[] seat = type.seats[car.getPassengerList().indexOf(player)];
        Identifier skin = player.getSkinTexture();

        ms.push();
        // the rider's body frame, set up the way LivingEntityRenderer does it
        ms.translate(-seat[0], seat[2], seat[1]);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f));
        ms.scale(-1f, -1f, 1f);
        ms.translate(0f, -1.501f, 0f);
        drawArm(ms, vcp, light, skin, model.rightArm, model.rightSleeve, arms[0], -5f);
        drawArm(ms, vcp, light, skin, model.leftArm, model.leftSleeve, arms[1], 5f);
        ms.pop();
    }

    private static void drawArm(MatrixStack ms, VertexConsumerProvider vcp, int light, Identifier skin, ModelPart arm,
                                ModelPart sleeve, DriverPose.Arm pose, float pivotX) {
        ms.push();
        ms.translate(pivotX / 16f, 2f / 16f, 0f);
        ms.multiply(new Quaternionf().rotationZYX(0f, pose.yaw(), pose.pitch()));
        ms.scale(1f, Math.max(0.8f, Math.min(1.3f, pose.stretch())), 1f);   // hand lands on its target
        drawPart(ms, vcp.getBuffer(RenderLayer.getEntitySolid(skin)), light, arm);
        if (sleeve.visible) {
            drawPart(ms, vcp.getBuffer(RenderLayer.getEntityTranslucent(skin)), light, sleeve);
        }
        ms.pop();
    }

    /** Renders a part at the current transform, ignoring its own pivot and angles for this one draw. */
    private static void drawPart(MatrixStack ms, net.minecraft.client.render.VertexConsumer vc, int light, ModelPart part) {
        float px = part.pivotX, py = part.pivotY, pz = part.pivotZ, rx = part.pitch, ry = part.yaw, rz = part.roll;
        boolean visible = part.visible;
        part.pivotX = 0f;
        part.pivotY = 0f;
        part.pivotZ = 0f;
        part.pitch = 0f;
        part.yaw = 0f;
        part.roll = 0f;
        part.visible = true;
        part.render(ms, vc, light, OverlayTexture.DEFAULT_UV);
        part.pivotX = px;
        part.pivotY = py;
        part.pivotZ = pz;
        part.pitch = rx;
        part.yaw = ry;
        part.roll = rz;
        part.visible = visible;
    }
}
