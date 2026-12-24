package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.ToolItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

/** The radar gun's display: aim at a vehicle to clock it, right-click to freeze the number. */
@Environment(EnvType.CLIENT)
final class RadarGun {
    private static final double RANGE = 120;
    private static CarEntity target;
    private static boolean frozen;
    private static int frozenSpeed, frozenRange;
    private static String frozenName = "";

    private RadarGun() {
    }

    static boolean held(MinecraftClient mc) {
        return mc.player != null && (is(mc.player.getMainHandStack()) || is(mc.player.getOffHandStack()));
    }

    private static boolean is(ItemStack s) {
        return s.getItem() instanceof ToolItem t && t.kind == ToolItem.Kind.RADAR_GUN;
    }

    static void tick(MinecraftClient mc) {
        if (!held(mc) || mc.world == null) {
            target = null;
            frozen = false;
            return;
        }
        Vec3d eye = mc.player.getCameraPosVec(1f), dir = mc.player.getRotationVec(1f), end = eye.add(dir.multiply(RANGE));
        double wall = mc.player.raycast(RANGE, 1f, false).getPos().distanceTo(eye), best = wall + 0.5;
        CarEntity hit = null;
        for (Entity e : mc.world.getEntitiesByClass(CarEntity.class, new Box(eye, end).expand(3), c -> c != mc.player.getVehicle())) {
            double far = e.distanceTo(mc.player);
            Optional<Vec3d> at = e.getBoundingBox().expand(0.2 + far * 0.012).raycast(eye, end);     // a little easier the further off it is
            if (at.isPresent() && at.get().distanceTo(eye) < best) {
                best = at.get().distanceTo(eye);
                hit = (CarEntity) e;
            }
        }
        if (hit != null && target == null && !frozen) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.8f, 0.4f));
        }
        target = hit;
    }

    static void trigger() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (frozen) {
            frozen = false;
        } else if (target != null) {
            frozen = true;
            frozenSpeed = ClientPrefs.speed(target.getMeasuredSpeed());
            frozenRange = Math.round(target.distanceTo(mc.player));
            frozenName = target.modelText().getString();
        } else {
            return;
        }
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), frozen ? 1.8f : 1.2f, 0.5f));
    }

    static void renderHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!held(mc) || mc.currentScreen != null) {
            return;
        }
        boolean any = frozen || target != null;
        String speed = any ? String.valueOf(frozen ? frozenSpeed : ClientPrefs.speed(target.getMeasuredSpeed())) : "--";
        String name = !any ? "No target" : frozen ? frozenName : target.modelText().getString();
        String range = !any ? "" : (frozen ? frozenRange : Math.round(target.distanceTo(mc.player))) + " m";
        int w = Math.max(86, mc.textRenderer.getWidth(name) + 12), x = ctx.getScaledWindowWidth() / 2 + 18, y = ctx.getScaledWindowHeight() / 2 + 12;
        ctx.fill(x, y, x + w, y + 44, 0xFF2B2D31);
        ctx.fill(x + 3, y + 3, x + w - 3, y + 28, 0xFF140606);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + 8, y + 7, 0);
        ctx.getMatrices().scale(2f, 2f, 1f);
        ctx.drawText(mc.textRenderer, speed, 0, 0, any ? 0xFFFF3B2A : 0xFF5C1812, false);
        ctx.getMatrices().pop();
        ctx.drawText(mc.textRenderer, ClientPrefs.unit(), x + 12 + mc.textRenderer.getWidth(speed) * 2, y + 14, 0xFFA8281C, false);
        ctx.drawText(mc.textRenderer, range, x + w - 7 - mc.textRenderer.getWidth(range), y + 7, 0xFFA8281C, false);
        if (frozen) {
            ctx.drawText(mc.textRenderer, "HOLD", x + w - 7 - mc.textRenderer.getWidth("HOLD"), y + 17, 0xFFFF3B2A, false);
        }
        ctx.drawText(mc.textRenderer, name, x + 6, y + 32, 0xFFC9CCD2, false);
    }
}
