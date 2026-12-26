package com.motorworks;

import com.motorworks.mc.Data;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

public class CarItem extends Item {
    private final CarType type;

    public CarItem(Properties settings, CarType type) {
        super(settings);
        this.type = type;
    }

    public CarType getCarType() {
        return type;
    }

    /** Paint colour stored on a stack, falling back to the model's default colour. */
    public static int colorOf(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        if (nbt != null && nbt.contains("Color") && !(stack.getItem() instanceof CarItem ci && !ci.type.isPaintable())) {
            return Palette.clamp(nbt.getIntOr("Color", 0));
        }
        if (stack.getItem() instanceof CarItem car) {
            return car.type.defaultColor;
        }
        return 0;
    }

    /** Model year and upgrades stored on a stack (CarSpec); plain crafted cars are the 2000s version. */
    public static int specOf(ItemStack stack) {
        CompoundTag nbt = Data.of(stack);
        int plain = stack.getItem() instanceof CarItem car ? car.type.defaultSpec() : CarSpec.DEFAULT;
        return nbt != null && nbt.contains("Spec") ? nbt.getIntOr("Spec", 0) : plain;
    }

    public static ItemStack create(CarType type, int color, int spec) {
        ItemStack stack = new ItemStack(type.item);
        Data.putInt(stack, "Color", color);
        Data.putInt(stack, "Spec", spec);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component base = Component.translatable(getDescriptionId());
        if (type.brand == CarType.Brand.NONE) {
            return type.isPaintable() ? base.copy().append(Component.literal(" (" + Palette.NAMES[colorOf(stack)] + ")")) : base;
        }
        // e.g. "2004 Halden Corsa (Blue)"
        Component named = Component.literal(type.year(CarSpec.era(specOf(stack))) + " ").append(base);
        return named.copy().append(Component.literal(" (" + Palette.NAMES[colorOf(stack)] + ")"));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay shown, java.util.function.Consumer<Component> tooltip, TooltipFlag tip) {
        int spec = specOf(stack);
        if (type.design != null) {
            tooltip.accept(Component.literal(type.design.segmentName() + ", " + type.brand.country).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        tooltip.accept(Component.literal(CarSpec.ERA_NAMES[CarSpec.era(spec)] + " model").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        CarSpec.describe(spec).forEach(tooltip);
        if (Data.has(stack, "Condition")) {
            int c = Math.round(Data.of(stack).getFloatOr("Condition", 0f));
            tooltip.accept(Component.literal("Condition: " + c + "%").withStyle(c < 25 ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.YELLOW));
        }
    }

    /** Boats go on the water: aim at it and use the item. */
    @Override
    public net.minecraft.world.InteractionResult use(Level world, Player user, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!type.isBoat()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        net.minecraft.world.phys.BlockHitResult hit = getPlayerPOVHitResult(world, user, net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
                || !world.getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER)) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (!(world instanceof ServerLevel serverWorld)) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        BlockPos p = hit.getBlockPos();
        double surface = p.getY() + world.getFluidState(p).getHeight(world, p);
        return place(serverWorld, stack, user, p.getX() + 0.5, surface - type.draft, p.getZ() + 0.5, user.getYRot()) == InteractionResult.FAIL
                ? net.minecraft.world.InteractionResult.FAIL : net.minecraft.world.InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        if (type.isBoat() && context.getPlayer() != null) {
            // aimed at the water's edge or a block under water: let use() put it on the water if there's any there
            net.minecraft.world.phys.BlockHitResult hit = getPlayerPOVHitResult(world, context.getPlayer(), net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY);
            if (world.getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER)) {
                return InteractionResult.PASS;
            }
        }
        if (!(world instanceof ServerLevel serverWorld)) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = context.getItemInHand();
        BlockPos clicked = context.getClickedPos();
        Direction side = context.getClickedFace();
        BlockState state = world.getBlockState(clicked);
        boolean replaceable = state.getCollisionShape(world, clicked).isEmpty();
        BlockPos target = replaceable ? clicked : clicked.relative(side);
        Vec3 hit = context.getClickLocation();
        double y = (!replaceable && side == Direction.UP) ? hit.y : target.getY();

        return place(serverWorld, stack, context.getPlayer(), target.getX() + 0.5, y, target.getZ() + 0.5, context.getRotation());
    }

    private InteractionResult place(ServerLevel serverWorld, ItemStack stack, Player placer, double x, double y, double z, float yaw) {
        Level world = serverWorld;
        CarEntity car = type.entityType.create(serverWorld, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        if (car == null) {
            return InteractionResult.FAIL;
        }
        car.snapTo(x, y, z, yaw, 0.0f);
        car.setColor(colorOf(stack));
        car.setSpec(specOf(stack));
        if (Data.has(stack, "Fuel")) {
            car.setFuel(Data.of(stack).getDoubleOr("Fuel", 0.0));
        }
        if (Data.has(stack, "Condition")) {
            car.setCondition(Data.of(stack).getFloatOr("Condition", 0f));
        }
        if (Data.has(stack, "Plate")) {
            car.setPlate(Data.of(stack).getStringOr("Plate", ""));
        }
        if (Data.of(stack) != null) {
            car.setPlateStyle(Data.of(stack).getIntOr("PlateStyle", 0));
        }
        if (placer != null) {
            car.setOwner(placer.getUUID());
        }
        if (Data.named(stack)) {
            car.setCustomName(stack.getHoverName());
        }
        if (!world.noCollision(car, car.getBoundingBox())) {
            return InteractionResult.FAIL;
        }

        serverWorld.addFreshEntity(car);
        world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 0.8f);
        world.gameEvent(placer, GameEvent.ENTITY_PLACE, car.position());

        if (placer == null || !placer.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}
