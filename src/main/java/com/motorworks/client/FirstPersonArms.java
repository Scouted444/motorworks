package com.motorworks.client;

import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws your own arms, in your skin, when you sit in a car in first person, in the style of Cinematic Interactions:
 * slim arms (0.55 scale) that start just below and beside the camera and stretch along their length so the hand
 * ends exactly on its target: the steering-wheel rim (riding round it as it turns), the shifter knob at gear changes,
 * or your knees as a passenger. Vanilla's floating hand is hidden meanwhile (see HeldItemRendererMixin).
 */
@Environment(EnvType.CLIENT)
public final class FirstPersonArms {
    /** Arm thickness scale (same as Cinematic Interactions). */
    private static final float ARM_SCALE = 0.55f;
    /** Shoulders relative to the eye, along the camera's own axes (sideways, down, forward). */
    private static final float SIDE = 0.38f, DOWN = 0.46f, AHEAD = 0.08f;
    /** The arm cuboid's hand end is 10 px down its axis from the pivot. */
    private static final float HAND_END = 10f / 16f;

    private FirstPersonArms() {
    }

    /** True when the local player is sitting in a car and looking through their own eyes. */
    public static boolean active() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        return player != null && player.getVehicle() instanceof CarEntity car && !car.getCarType().isBike()
                && client.options.getPerspective().isFirstPerson() && client.getCameraEntity() == player;
    }

    /** Called from CarRenderer inside the car body's transform (car model space: +x left, +y up, +z forward). */
    static void render(CarEntity car, MatrixStack ms, VertexConsumerProvider vcp, int light, float partial) {
        if (!active() || RearCamera.isRendering() || MinecraftClient.getInstance().player.getVehicle() != car) {
            return;
        }
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        EntityRenderer<? super ClientPlayerEntity> renderer = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerEntityRenderer playerRenderer)) {
            return;
        }
        float[][] targets = DriverPose.targets(car, player, partial);
        if (targets == null) {
            return;
        }
        double[] seat = car.getCarType().seats[car.getPassengerList().indexOf(player)];
        PlayerEntityModel<AbstractClientPlayerEntity> model = playerRenderer.getModel();
        Identifier skin = player.getSkinTexture();

        // camera axes in the car's frame (look direction relative to the car)
        float rel = (MathHelper.wrapDegrees(player.getYaw(partial) - car.getYaw(partial))) * MathHelper.RADIANS_PER_DEGREE;
        float pitch = player.getPitch(partial) * MathHelper.RADIANS_PER_DEGREE;
        Vector3f fwd = new Vector3f(-MathHelper.sin(rel) * MathHelper.cos(pitch), -MathHelper.sin(pitch), MathHelper.cos(rel) * MathHelper.cos(pitch));
        Vector3f up = new Vector3f(-MathHelper.sin(rel) * MathHelper.sin(pitch), MathHelper.cos(pitch), MathHelper.cos(rel) * MathHelper.sin(pitch));
        Vector3f left = new Vector3f(up).cross(fwd);
        Vector3f eye = new Vector3f((float) -seat[0], (float) seat[2] + player.getStandingEyeHeight(), (float) seat[1]);

        for (int side = -1; side <= 1; side += 2) {           // -1 = right arm, +1 = left arm
            Vector3f shoulder = new Vector3f(eye).add(new Vector3f(left).mul(side * SIDE))
                    .sub(new Vector3f(up).mul(DOWN)).add(new Vector3f(fwd).mul(AHEAD));
            float[] t = targets[side < 0 ? 0 : 1];
            Vector3f dir = new Vector3f(t[0], t[1], t[2]).sub(shoulder);
            float length = dir.length();
            if (length < 1e-4f) {
                continue;
            }
            dir.div(length);
            ModelPart arm = side < 0 ? model.rightArm : model.leftArm;
            ModelPart sleeve = side < 0 ? model.rightSleeve : model.leftSleeve;

            ms.push();
            ms.translate(shoulder.x, shoulder.y, shoulder.z);
            // point the arm's axis (straight down when hanging) along dir
            ms.multiply(new Quaternionf().rotationTo(0f, -1f, 0f, dir.x, dir.y, dir.z));
            // vanilla's model frame (y down, front facing the car's front)
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f));
            ms.scale(-1f, -1f, 1f);
            // slim, and stretched so the end of the hand sits on the target
            ms.scale(ARM_SCALE, length / HAND_END, ARM_SCALE);
            ms.translate(side < 0 ? 1f / 16f : -1f / 16f, 0f, 0f);   // centre the 4-px arm on its axis
            drawPart(ms, vcp.getBuffer(RenderLayer.getEntitySolid(skin)), light, arm);
            if (sleeve.visible) {
                drawPart(ms, vcp.getBuffer(RenderLayer.getEntityTranslucent(skin)), light, sleeve);
            }
            ms.pop();
        }
    }

    /** Renders a part at the current transform, ignoring its own pivot and angles for this one draw. */
    private static void drawPart(MatrixStack ms, VertexConsumer vc, int light, ModelPart part) {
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
