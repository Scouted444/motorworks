package com.motorworks;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

public class CarItem extends Item {
    private final CarType type;

    public CarItem(Settings settings, CarType type) {
        super(settings);
        this.type = type;
    }

    public CarType getCarType() {
        return type;
    }

    /** Paint colour stored on a stack, falling back to the model's default colour. */
    public static int colorOf(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt != null && nbt.contains("Color") && !(stack.getItem() instanceof CarItem ci && !ci.type.isPaintable())) {
            return Palette.clamp(nbt.getInt("Color"));
        }
        if (stack.getItem() instanceof CarItem car) {
            return car.type.defaultColor;
        }
        return 0;
    }

    /** Model year and upgrades stored on a stack (CarSpec); plain crafted cars are the 2000s version. */
    public static int specOf(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.contains("Spec") ? nbt.getInt("Spec") : CarSpec.DEFAULT;
    }

    public static ItemStack create(CarType type, int color, int spec) {
        ItemStack stack = new ItemStack(type.item);
        stack.getOrCreateNbt().putInt("Color", color);
        stack.getOrCreateNbt().putInt("Spec", spec);
        return stack;
    }

    @Override
    public Text getName(ItemStack stack) {
        Text base = Text.translatable(getTranslationKey(stack));
        if (type.brand == CarType.Brand.NONE) {
            return type.isPaintable() ? base.copy().append(Text.literal(" (" + Palette.NAMES[colorOf(stack)] + ")")) : base;
        }
        // e.g. "2004 Halden Corsa (Blue)"
        Text named = Text.literal(type.year(CarSpec.era(specOf(stack))) + " ").append(base);
        return named.copy().append(Text.literal(" (" + Palette.NAMES[colorOf(stack)] + ")"));
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, java.util.List<Text> tooltip, net.minecraft.client.item.TooltipContext context) {
        int spec = specOf(stack);
        tooltip.add(Text.literal(CarSpec.ERA_NAMES[CarSpec.era(spec)] + " model").formatted(net.minecraft.util.Formatting.DARK_GRAY));
        tooltip.addAll(CarSpec.describe(spec));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        if (!(world instanceof ServerWorld serverWorld)) {
            return ActionResult.SUCCESS;
        }

        ItemStack stack = context.getStack();
        BlockPos clicked = context.getBlockPos();
        Direction side = context.getSide();
        BlockState state = world.getBlockState(clicked);
        boolean replaceable = state.getCollisionShape(world, clicked).isEmpty();
        BlockPos target = replaceable ? clicked : clicked.offset(side);
        Vec3d hit = context.getHitPos();
        double y = (!replaceable && side == Direction.UP) ? hit.y : target.getY();

        CarEntity car = type.entityType.create(serverWorld);
        if (car == null) {
            return ActionResult.FAIL;
        }
        car.refreshPositionAndAngles(target.getX() + 0.5, y, target.getZ() + 0.5, context.getPlayerYaw(), 0.0f);
        car.setColor(colorOf(stack));
        car.setSpec(specOf(stack));
        if (stack.getNbt() != null && stack.getNbt().contains("Fuel")) {
            car.setFuel(stack.getNbt().getDouble("Fuel"));
        }
        if (stack.getNbt() != null && stack.getNbt().contains("Plate")) {
            car.setPlate(stack.getNbt().getString("Plate"));
        }
        if (stack.getNbt() != null) {
            car.setPlateStyle(stack.getNbt().getInt("PlateStyle"));
        }
        if (context.getPlayer() != null) {
            car.setOwner(context.getPlayer().getUuid());
        }
        if (stack.hasCustomName()) {
            car.setCustomName(stack.getName());
        }
        if (!world.isSpaceEmpty(car, car.getBoundingBox())) {
            return ActionResult.FAIL;
        }

        serverWorld.spawnEntity(car);
        world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 1.0f, 0.8f);
        world.emitGameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, car.getPos());

        PlayerEntity player = context.getPlayer();
        if (player == null || !player.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        return ActionResult.CONSUME;
    }
}
