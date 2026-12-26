package com.motorworks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.motorworks.CarEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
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
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        carId = car.getId();
        kind = what;
        modelTarget = null;
        start = mc.level.getGameTime();
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return carId >= 0 && mc.level != null && mc.player != null && mc.level.getGameTime() - start < DURATION
                && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == mc.player && mc.player.getVehicle() == null;
    }

    static void render(LevelSubmitContext ctx) {
        if (!active()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!(mc.level.getEntity(carId) instanceof CarEntity car)) {
            return;
        }
        var playerRenderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        float delta = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        float t = Math.clamp((mc.level.getGameTime() - start + delta) / DURATION, 0f, 1f);
        float reach = Mth.sin(t * Mth.PI);                 // out to the filler and back
        reach = reach * reach * (3f - 2f * reach);                       // ease

        Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        float yaw = player.getViewYRot(delta) * Mth.DEG_TO_RAD;
        float pitch = player.getViewXRot(delta) * Mth.DEG_TO_RAD;
        Vector3f fwd = new Vector3f(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
        Vector3f up = new Vector3f(-Mth.sin(yaw) * Mth.sin(pitch), Mth.cos(pitch), Mth.cos(yaw) * Mth.sin(pitch));
        Vector3f left = new Vector3f(up).cross(fwd);
        Vec3 eyeW = player.getEyePosition(delta).subtract(cam);
        Vector3f eye = new Vector3f((float) eyeW.x, (float) eyeW.y, (float) eyeW.z);

        int side = kind == 1 || modelTarget != null ? -1 : 1;            // nozzle and door handles: right arm; filler door: left
        Vector3f shoulder = new Vector3f(eye).add(new Vector3f(left).mul(side * 0.38f))
                .sub(new Vector3f(up).mul(0.46f)).add(new Vector3f(fwd).mul(0.08f));
        Vector3f rest = new Vector3f(shoulder).add(new Vector3f(fwd).mul(0.45f)).add(new Vector3f(up).mul(0.10f));

        float carYaw = Mth.lerp(delta, car.yRotO, car.getYRot());
        Vec3 capW = modelTarget != null
                ? car.getPosition(delta).add(0, car.rideOffset() + car.getCarType().bodyLift(), 0)
                        .add(CarEntity.toWorldOffset(new Vec3(modelTarget[0], modelTarget[1], modelTarget[2]), carYaw, 0f, 0f))
                : FuelRenderers.filler(car, carYaw, delta);
        double r = Math.toRadians(carYaw);
        Vec3 outward = new Vec3(-Math.cos(r), 0, -Math.sin(r));        // the car's right-hand side
        if (modelTarget != null) {
            outward = new Vec3(Math.cos(r), 0, Math.sin(r)).scale(Math.signum(modelTarget[0]));   // that side of the car
        }
        Vec3 hand = capW.add(outward.scale(kind == 1 ? 0.30 : 0.08)).subtract(cam);
        Vector3f target = new Vector3f(rest).lerp(new Vector3f((float) hand.x, (float) hand.y, (float) hand.z), reach);
        // a door flick: the hand sweeps a little towards the hinge as it opens
        if (kind != 1) {
            double fx = -Math.sin(r), fz = Math.cos(r);
            float sweep = (kind == 0 ? 1f : -1f) * 0.08f * Mth.sin(t * Mth.PI * 2f) * reach;
            target.add((float) (fx * sweep), 0f, (float) (fz * sweep));
        }

        Vector3f dir = new Vector3f(target).sub(shoulder);
        float length = Math.min(dir.length(), 1.1f);                    // an arm, not a pole
        if (length < 1e-4f) {
            return;
        }
        dir.div(length);
        PlayerModel model = ((net.minecraft.client.renderer.entity.player.AvatarRenderer<?>) playerRenderer).getModel();
        Identifier skin = player.getSkin().body().texturePath();
        int light = net.minecraft.util.LightCoordsUtil.getLightCoords(mc.level, BlockPos.containing(capW));
        ModelPart arm = side < 0 ? model.rightArm : model.leftArm;

        Batch batch = new Batch(ctx.submitNodeCollector());
        PoseStack ms = ctx.poseStack();
        ms.pushPose();
        ms.translate(shoulder.x, shoulder.y, shoulder.z);
        ms.rotate(new Quaternionf().rotationTo(0f, -1f, 0f, dir.x, dir.y, dir.z));
        ms.rotate(Axis.YP.rotationDegrees(180f));
        ms.scale(-1f, -1f, 1f);
        ms.scale(0.55f, length / (10f / 16f), 0.55f);
        ms.translate(side < 0 ? 1f / 16f : -1f / 16f, 0f, 0f);
        FirstPersonArms.drawPart(ms, batch.getBuffer(RenderTypes.entityTranslucent(skin)), light, arm);
        ms.popPose();
        batch.send();
    }
}
