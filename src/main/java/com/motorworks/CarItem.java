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
        int plain = stack.getItem() instanceof CarItem car ? car.type.defaultSpec() : CarSpec.DEFAULT;
        return nbt != null && nbt.contains("Spec") ? nbt.getInt("Spec") : plain;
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
        if (type.design != null) {
            tooltip.add(Text.literal(type.design.segmentName() + ", " + type.brand.country).formatted(net.minecraft.util.Formatting.GRAY));
        }
        tooltip.add(Text.literal(CarSpec.ERA_NAMES[CarSpec.era(spec)] + " model").formatted(net.minecraft.util.Formatting.DARK_GRAY));
        tooltip.addAll(CarSpec.describe(spec));
        if (stack.getNbt() != null && stack.getNbt().contains("Condition")) {
            int c = Math.round(stack.getNbt().getFloat("Condition"));
            tooltip.add(Text.literal("Condition: " + c + "%").formatted(c < 25 ? net.minecraft.util.Formatting.RED : net.minecraft.util.Formatting.YELLOW));
        }
    }

    /** Boats go on the water: aim at it and use the item. */
    @Override
    public net.minecraft.util.TypedActionResult<ItemStack> use(World world, PlayerEntity user, net.minecraft.util.Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!type.isBoat()) {
            return net.minecraft.util.TypedActionResult.pass(stack);
        }
        net.minecraft.util.hit.BlockHitResult hit = raycast(world, user, net.minecraft.world.RaycastContext.FluidHandling.SOURCE_ONLY);
        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK
                || !world.getFluidState(hit.getBlockPos()).isIn(net.minecraft.registry.tag.FluidTags.WATER)) {
            return net.minecraft.util.TypedActionResult.pass(stack);
        }
        if (!(world instanceof ServerWorld serverWorld)) {
            return net.minecraft.util.TypedActionResult.success(stack);
        }
        BlockPos p = hit.getBlockPos();
        double surface = p.getY() + world.getFluidState(p).getHeight(world, p);
        return place(serverWorld, stack, user, p.getX() + 0.5, surface - type.draft, p.getZ() + 0.5, user.getYaw()) == ActionResult.FAIL
                ? net.minecraft.util.TypedActionResult.fail(stack) : net.minecraft.util.TypedActionResult.consume(stack);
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
        CarEntity car = type.entityType.create(serverWorld);
        if (car == null) {
            return ActionResult.FAIL;
        }
        car.refreshPositionAndAngles(x, y, z, yaw, 0.0f);
        car.setColor(colorOf(stack));
        car.setSpec(specOf(stack));
        if (stack.getNbt() != null && stack.getNbt().contains("Fuel")) {
            car.setFuel(stack.getNbt().getDouble("Fuel"));
        }
        if (stack.getNbt() != null && stack.getNbt().contains("Condition")) {
            car.setCondition(stack.getNbt().getFloat("Condition"));
        }
        if (stack.getNbt() != null && stack.getNbt().contains("Plate")) {
            car.setPlate(stack.getNbt().getString("Plate"));
        }
        if (stack.getNbt() != null) {
            car.setPlateStyle(stack.getNbt().getInt("PlateStyle"));
        }
        if (placer != null) {
            car.setOwner(placer.getUuid());
        }
        if (stack.hasCustomName()) {
            car.setCustomName(stack.getName());
        }
        if (!world.isSpaceEmpty(car, car.getBoundingBox())) {
            return ActionResult.FAIL;
        }

        serverWorld.spawnEntity(car);
        world.playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 1.0f, 0.8f);
        world.emitGameEvent(placer, GameEvent.ENTITY_PLACE, car.getPos());

        if (placer == null || !placer.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        return ActionResult.CONSUME;
    }
}
