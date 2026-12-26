package com.motorworks;

import net.minecraft.item.tooltip.TooltipType;
import com.motorworks.mc.Data;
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
        NbtCompound nbt = Data.of(stack);
        if (nbt != null && nbt.contains("Color") && !(stack.getItem() instanceof CarItem ci && !ci.type.isPaintable())) {
            return Palette.clamp(nbt.getInt("Color", 0));
        }
        if (stack.getItem() instanceof CarItem car) {
            return car.type.defaultColor;
        }
        return 0;
    }

    /** Model year and upgrades stored on a stack (CarSpec); plain crafted cars are the 2000s version. */
    public static int specOf(ItemStack stack) {
        NbtCompound nbt = Data.of(stack);
        int plain = stack.getItem() instanceof CarItem car ? car.type.defaultSpec() : CarSpec.DEFAULT;
        return nbt != null && nbt.contains("Spec") ? nbt.getInt("Spec", 0) : plain;
    }

    public static ItemStack create(CarType type, int color, int spec) {
        ItemStack stack = new ItemStack(type.item);
        Data.putInt(stack, "Color", color);
        Data.putInt(stack, "Spec", spec);
        return stack;
    }

    @Override
    public Text getName(ItemStack stack) {
        Text base = Text.translatable(getTranslationKey());
        if (type.brand == CarType.Brand.NONE) {
            return type.isPaintable() ? base.copy().append(Text.literal(" (" + Palette.NAMES[colorOf(stack)] + ")")) : base;
        }
        // e.g. "2004 Halden Corsa (Blue)"
        Text named = Text.literal(type.year(CarSpec.era(specOf(stack))) + " ").append(base);
        return named.copy().append(Text.literal(" (" + Palette.NAMES[colorOf(stack)] + ")"));
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent shown, java.util.function.Consumer<Text> tooltip, TooltipType tip) {
        int spec = specOf(stack);
        if (type.design != null) {
            tooltip.accept(Text.literal(type.design.segmentName() + ", " + type.brand.country).formatted(net.minecraft.util.Formatting.GRAY));
        }
        tooltip.accept(Text.literal(CarSpec.ERA_NAMES[CarSpec.era(spec)] + " model").formatted(net.minecraft.util.Formatting.DARK_GRAY));
        CarSpec.describe(spec).forEach(tooltip);
        if (Data.has(stack, "Condition")) {
            int c = Math.round(Data.of(stack).getFloat("Condition", 0f));
            tooltip.accept(Text.literal("Condition: " + c + "%").formatted(c < 25 ? net.minecraft.util.Formatting.RED : net.minecraft.util.Formatting.YELLOW));
        }
    }

    /** Boats go on the water: aim at it and use the item. */
    @Override
    public net.minecraft.util.ActionResult use(World world, PlayerEntity user, net.minecraft.util.Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!type.isBoat()) {
            return net.minecraft.util.ActionResult.PASS;
        }
        net.minecraft.util.hit.BlockHitResult hit = raycast(world, user, net.minecraft.world.RaycastContext.FluidHandling.SOURCE_ONLY);
        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK
                || !world.getFluidState(hit.getBlockPos()).isIn(net.minecraft.registry.tag.FluidTags.WATER)) {
            return net.minecraft.util.ActionResult.PASS;
        }
        if (!(world instanceof ServerWorld serverWorld)) {
            return net.minecraft.util.ActionResult.SUCCESS;
        }
        BlockPos p = hit.getBlockPos();
        double surface = p.getY() + world.getFluidState(p).getHeight(world, p);
        return place(serverWorld, stack, user, p.getX() + 0.5, surface - type.draft, p.getZ() + 0.5, user.getYaw()) == ActionResult.FAIL
                ? net.minecraft.util.ActionResult.FAIL : net.minecraft.util.ActionResult.CONSUME;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        if (type.isBoat() && context.getPlayer() != null) {
            // aimed at the water's edge or a block under water: let use() put it on the water if there's any there
            net.minecraft.util.hit.BlockHitResult hit = raycast(world, context.getPlayer(), net.minecraft.world.RaycastContext.FluidHandling.SOURCE_ONLY);
            if (world.getFluidState(hit.getBlockPos()).isIn(net.minecraft.registry.tag.FluidTags.WATER)) {
                return ActionResult.PASS;
            }
        }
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

        return place(serverWorld, stack, context.getPlayer(), target.getX() + 0.5, y, target.getZ() + 0.5, context.getPlayerYaw());
    }

    private ActionResult place(ServerWorld serverWorld, ItemStack stack, PlayerEntity placer, double x, double y, double z, float yaw) {
        World world = serverWorld;
        CarEntity car = type.entityType.create(serverWorld, net.minecraft.entity.SpawnReason.SPAWN_ITEM_USE);
        if (car == null) {
            return ActionResult.FAIL;
        }
        car.refreshPositionAndAngles(x, y, z, yaw, 0.0f);
        car.setColor(colorOf(stack));
        car.setSpec(specOf(stack));
        if (Data.has(stack, "Fuel")) {
            car.setFuel(Data.of(stack).getDouble("Fuel", 0.0));
        }
        if (Data.has(stack, "Condition")) {
            car.setCondition(Data.of(stack).getFloat("Condition", 0f));
        }
        if (Data.has(stack, "Plate")) {
            car.setPlate(Data.of(stack).getString("Plate", ""));
        }
        if (Data.of(stack) != null) {
            car.setPlateStyle(Data.of(stack).getInt("PlateStyle", 0));
        }
        if (placer != null) {
            car.setOwner(placer.getUuid());
        }
        if (Data.named(stack)) {
            car.setCustomName(stack.getName());
        }
        if (!world.isSpaceEmpty(car, car.getBoundingBox())) {
            return ActionResult.FAIL;
        }

        serverWorld.spawnEntity(car);
        world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 1.0f, 0.8f);
        world.emitGameEvent(placer, GameEvent.ENTITY_PLACE, car.getEntityPos());

        if (placer == null || !placer.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        return ActionResult.CONSUME;
    }
}
