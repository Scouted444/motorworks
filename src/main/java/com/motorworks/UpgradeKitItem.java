package com.motorworks;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A kit you right-click onto a car to upgrade it. What it does is decided by {@link Kind}. */
public class UpgradeKitItem extends Item {
    public enum Kind {
        ENGINE("engine_kit", "+1 engine stage (max 3): more top speed and acceleration"),
        TYRES("tyre_kit", "+1 tyre stage (max 3): more grip and braking"),
        SPORT_SUSPENSION("sport_suspension_kit", "Lowered sport suspension: sharper handling"),
        LIFT("lift_kit", "Lifted suspension: sits higher, a little less grip"),
        STOCK_SUSPENSION("stock_suspension_kit", "Back to stock suspension"),
        NEON("neon_kit", "Neon underglow. Sneak + right-click the car with a dye to change its colour"),
        TINT("window_tint", "Window tint: none, light, limo (cycles)"),
        SEVENTIES("70s_body_kit", "Rebuilds the car as its 70s model year: chrome, whitewalls, vinyl roof, AM/FM radio"),
        CLASSIC("classic_body_kit", "Rebuilds the car as its 80s model year"),
        MID("2000s_body_kit", "Rebuilds the car as its 2000s model year"),
        MODERN("modern_body_kit", "Rebuilds the car as its modern model year (touchscreen + navigation)");

        public final String id;
        public final String help;

        Kind(String id, String help) {
            this.id = id;
            this.help = help;
        }
    }

    public final Kind kind;

    public UpgradeKitItem(Properties settings, Kind kind) {
        super(settings);
        this.kind = kind;
    }

    /** Applies this kit to a spec. Returns the new spec and a message, or null if it can't be fitted. */
    public Result apply(int spec) {
        return switch (kind) {
            case ENGINE -> CarSpec.engine(spec) >= 3 ? null
                    : new Result(CarSpec.withEngine(spec, CarSpec.engine(spec) + 1), "Engine: stage " + (CarSpec.engine(spec) + 1));
            case TYRES -> CarSpec.tyres(spec) >= 3 ? null
                    : new Result(CarSpec.withTyres(spec, CarSpec.tyres(spec) + 1), "Tyres: stage " + (CarSpec.tyres(spec) + 1));
            case SPORT_SUSPENSION -> CarSpec.suspension(spec) == 1 ? null : new Result(CarSpec.withSuspension(spec, 1), "Sport suspension fitted");
            case LIFT -> CarSpec.suspension(spec) == 2 ? null : new Result(CarSpec.withSuspension(spec, 2), "Lift kit fitted");
            case STOCK_SUSPENSION -> CarSpec.suspension(spec) == 0 ? null : new Result(CarSpec.withSuspension(spec, 0), "Stock suspension refitted");
            case NEON -> CarSpec.neon(spec) >= 0 ? null : new Result(CarSpec.withNeonOff(CarSpec.withNeon(spec, 0), false), "Neon fitted (white). Sneak + dye to recolour");
            case TINT -> {
                int t = (CarSpec.tint(spec) + 1) % 3;
                yield new Result(CarSpec.withTint(spec, t), "Window tint: " + CarSpec.TINT_NAMES[t]);
            }
            case SEVENTIES -> CarSpec.era(spec) == CarSpec.SEVENTIES ? null : new Result(CarSpec.withEra(spec, CarSpec.SEVENTIES), "Rebuilt as the 70s model");
            case CLASSIC -> CarSpec.era(spec) == CarSpec.CLASSIC ? null : new Result(CarSpec.withEra(spec, CarSpec.CLASSIC), "Rebuilt as the 80s model");
            case MID -> CarSpec.era(spec) == CarSpec.MID ? null : new Result(CarSpec.withEra(spec, CarSpec.MID), "Rebuilt as the 2000s model");
            case MODERN -> CarSpec.era(spec) == CarSpec.MODERN ? null : new Result(CarSpec.withEra(spec, CarSpec.MODERN), "Rebuilt as the modern model");
        };
    }

    public record Result(int spec, String message) {
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        tooltip.accept(Component.literal(kind.help).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Right-click a car to fit").withStyle(ChatFormatting.DARK_GRAY));
    }
}
