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

    @Override
    public Text getName(ItemStack stack) {
        Text base = Text.translatable(getTranslationKey(stack));
        if (!type.isPaintable()) {
            return base;
        }
        return base.copy().append(Text.literal(" (" + Palette.NAMES[colorOf(stack)] + ")"));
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
