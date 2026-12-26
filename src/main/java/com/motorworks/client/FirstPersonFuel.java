package com.motorworks.client;

import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * First-person fuelling, with the same stretched arms as driving: when you open a car's filler door your free (left)
 * arm reaches out to the door and flicks it open; when you put the nozzle in (or take it out) your right arm pushes it
 * into the filler. Vanilla's floating hand is hidden while it plays (see HeldItemRendererMixin).
 */
@Environment(EnvType.CLIENT)
public final class FirstPersonFuel {
    private static final int DURATION = 14;
    private static int carId = -1;
    private static int kind;
    private static long start;
    /** For a door: the handle, in the car's model space (null = the fuel filler). */
    private static double[] modelTarget;

    /** Reaching out to a door handle with the left hand. */
    public static void startDoor(CarEntity car, double[] handle) {
        start(car, 0);
        modelTarget = handle;
    }

    private FirstPersonFuel() {
    }

    /** kind: 0 open the door, 1 nozzle in/out, 2 close the door. */
    public static void start(CarEntity car, int what) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) {
            return;
        }
        carId = car.getId();
        kind = what;
        modelTarget = null;
        start = mc.world.getTime();
    }

    public static boolean active() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return carId >= 0 && mc.world != null && mc.player != null && mc.world.getTime() - start < DURATION
                && mc.options.getPerspective().isFirstPerson() && mc.getCameraEntity() == mc.player && mc.player.getVehicle() == null;
    }

    static void render(WorldRenderContext ctx) {
        if (!active() || ctx.consumers() == null) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (!(mc.world.getEntityById(carId) instanceof CarEntity car)) {
            return;
        }
        EntityRenderer<? super ClientPlayerEntity> renderer = mc.getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerEntityRenderer playerRenderer)) {
            return;
        }
        float delta = ctx.tickCounter().getTickDelta(true);
        float t = MathHelper.clamp((mc.world.getTime() - start + delta) / DURATION, 0f, 1f);
        float reach = MathHelper.sin(t * MathHelper.PI);                 // out to the filler and back
        reach = reach * reach * (3f - 2f * reach);                       // ease

        Vec3d cam = ctx.camera().getPos();
        float yaw = player.getYaw(delta) * MathHelper.RADIANS_PER_DEGREE;
        float pitch = player.getPitch(delta) * MathHelper.RADIANS_PER_DEGREE;
        Vector3f fwd = new Vector3f(-MathHelper.sin(yaw) * MathHelper.cos(pitch), -MathHelper.sin(pitch), MathHelper.cos(yaw) * MathHelper.cos(pitch));
        Vector3f up = new Vector3f(-MathHelper.sin(yaw) * MathHelper.sin(pitch), MathHelper.cos(pitch), MathHelper.cos(yaw) * MathHelper.sin(pitch));
        Vector3f left = new Vector3f(up).cross(fwd);
        Vec3d eyeW = player.getCameraPosVec(delta).subtract(cam);
        Vector3f eye = new Vector3f((float) eyeW.x, (float) eyeW.y, (float) eyeW.z);

        int side = kind == 1 || modelTarget != null ? -1 : 1;            // nozzle and door handles: right arm; filler door: left
        Vector3f shoulder = new Vector3f(eye).add(new Vector3f(left).mul(side * 0.38f))
                .sub(new Vector3f(up).mul(0.46f)).add(new Vector3f(fwd).mul(0.08f));
        Vector3f rest = new Vector3f(shoulder).add(new Vector3f(fwd).mul(0.45f)).add(new Vector3f(up).mul(0.10f));

        float carYaw = MathHelper.lerp(delta, car.prevYaw, car.getYaw());
        Vec3d capW = modelTarget != null
                ? car.getLerpedPos(delta).add(0, car.rideOffset() + car.getCarType().bodyLift(), 0)
                        .add(CarEntity.toWorldOffset(new Vec3d(modelTarget[0], modelTarget[1], modelTarget[2]), carYaw, 0f, 0f))
                : FuelRenderers.filler(car, carYaw, delta);
        double r = Math.toRadians(carYaw);
        Vec3d outward = new Vec3d(-Math.cos(r), 0, -Math.sin(r));        // the car's right-hand side
        if (modelTarget != null) {
            outward = new Vec3d(Math.cos(r), 0, Math.sin(r)).multiply(Math.signum(modelTarget[0]));   // that side of the car
        }
        Vec3d hand = capW.add(outward.multiply(kind == 1 ? 0.30 : 0.08)).subtract(cam);
        Vector3f target = new Vector3f(rest).lerp(new Vector3f((float) hand.x, (float) hand.y, (float) hand.z), reach);
        // a door flick: the hand sweeps a little towards the hinge as it opens
        if (kind != 1) {
            double fx = -Math.sin(r), fz = Math.cos(r);
            float sweep = (kind == 0 ? 1f : -1f) * 0.08f * MathHelper.sin(t * MathHelper.PI * 2f) * reach;
            target.add((float) (fx * sweep), 0f, (float) (fz * sweep));
        }

        Vector3f dir = new Vector3f(target).sub(shoulder);
        float length = Math.min(dir.length(), 1.1f);                    // an arm, not a pole
        if (length < 1e-4f) {
            return;
        }
        dir.div(length);
        PlayerEntityModel<AbstractClientPlayerEntity> model = playerRenderer.getModel();
        Identifier skin = player.getSkinTextures().texture();
        int light = WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(capW));
        ModelPart arm = side < 0 ? model.rightArm : model.leftArm;
        ModelPart sleeve = side < 0 ? model.rightSleeve : model.leftSleeve;

        MatrixStack ms = ctx.matrixStack();
        ms.push();
        ms.translate(shoulder.x, shoulder.y, shoulder.z);
        ms.multiply(new Quaternionf().rotationTo(0f, -1f, 0f, dir.x, dir.y, dir.z));
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f));
        ms.scale(-1f, -1f, 1f);
        ms.scale(0.55f, length / (10f / 16f), 0.55f);
        ms.translate(side < 0 ? 1f / 16f : -1f / 16f, 0f, 0f);
        FirstPersonArms.drawPart(ms, ctx.consumers().getBuffer(RenderLayer.getEntitySolid(skin)), light, arm);
        if (sleeve.visible) {
            FirstPersonArms.drawPart(ms, ctx.consumers().getBuffer(RenderLayer.getEntityTranslucent(skin)), light, sleeve);
        }
        ms.pop();
    }
}
