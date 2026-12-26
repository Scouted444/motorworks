package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.ToolItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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

    static boolean held(Minecraft mc) {
        return mc.player != null && (is(mc.player.getMainHandItem()) || is(mc.player.getOffhandItem()));
    }

    private static boolean is(ItemStack s) {
        return s.getItem() instanceof ToolItem t && t.kind == ToolItem.Kind.RADAR_GUN;
    }

    static void tick(Minecraft mc) {
        if (!held(mc) || mc.level == null) {
            target = null;
            frozen = false;
            return;
        }
        Vec3 eye = mc.player.getEyePosition(1f), dir = mc.player.getViewVector(1f), end = eye.add(dir.scale(RANGE));
        double wall = mc.player.pick(RANGE, 1f, false).getLocation().distanceTo(eye), best = wall + 0.5;
        CarEntity hit = null;
        for (Entity e : mc.level.getEntitiesOfClass(CarEntity.class, new AABB(eye, end).inflate(3), c -> c != mc.player.getVehicle())) {
            double far = e.distanceTo(mc.player);
            Optional<Vec3> at = e.getBoundingBox().inflate(0.2 + far * 0.012).clip(eye, end);     // a little easier the further off it is
            if (at.isPresent() && at.get().distanceTo(eye) < best) {
                best = at.get().distanceTo(eye);
                hit = (CarEntity) e;
            }
        }
        if (hit != null && target == null && !frozen) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 1.8f, 0.4f));
        }
        target = hit;
    }

    static void trigger() {
        Minecraft mc = Minecraft.getInstance();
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
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT, frozen ? 1.8f : 1.2f, 0.5f));
    }

    static void renderHud(GuiGraphicsExtractor ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (!held(mc) || mc.gui.screen() != null) {
            return;
        }
        boolean any = frozen || target != null;
        String speed = any ? String.valueOf(frozen ? frozenSpeed : ClientPrefs.speed(target.getMeasuredSpeed())) : "--";
        String name = !any ? "No target" : frozen ? frozenName : target.modelText().getString();
        String range = !any ? "" : (frozen ? frozenRange : Math.round(target.distanceTo(mc.player))) + " m";
        int w = Math.max(86, mc.font.width(name) + 12), x = ctx.guiWidth() / 2 + 18, y = ctx.guiHeight() / 2 + 12;
        ctx.fill(x, y, x + w, y + 44, 0xFF2B2D31);
        ctx.fill(x + 3, y + 3, x + w - 3, y + 28, 0xFF140606);
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + 8, y + 7);
        ctx.pose().scale(2f, 2f);
        ctx.text(mc.font, speed, 0, 0, any ? 0xFFFF3B2A : 0xFF5C1812, false);
        ctx.pose().popMatrix();
        ctx.text(mc.font, ClientPrefs.unit(), x + 12 + mc.font.width(speed) * 2, y + 14, 0xFFA8281C, false);
        ctx.text(mc.font, range, x + w - 7 - mc.font.width(range), y + 7, 0xFFA8281C, false);
        if (frozen) {
            ctx.text(mc.font, "HOLD", x + w - 7 - mc.font.width("HOLD"), y + 17, 0xFFFF3B2A, false);
        }
        ctx.text(mc.font, name, x + 6, y + 32, 0xFFC9CCD2, false);
    }
}
