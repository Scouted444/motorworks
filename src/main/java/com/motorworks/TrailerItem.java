package com.motorworks;

import com.motorworks.mc.Data;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/** Places a trailer, its tongue pointing the way you face. Dyed trailers keep their colour. */
public class TrailerItem extends Item {
    public final TrailerType type;

    public TrailerItem(Settings settings, TrailerType type) {
        super(settings);
        this.type = type;
    }

    @Override
    public Text getName(ItemStack stack) {
        Text base = Text.translatable(getTranslationKey());
        if (Data.has(stack, "Color")) {
            return base.copy().append(Text.literal(" (" + Palette.NAMES[Palette.clamp(Data.of(stack).getInt("Color", 0))] + ")"));
        }
        return base;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        if (!(world instanceof ServerWorld sw)) {
            return ActionResult.SUCCESS;
        }
        ItemStack stack = context.getStack();
        BlockPos clicked = context.getBlockPos();
        Direction side = context.getSide();
        BlockState state = world.getBlockState(clicked);
        boolean replaceable = state.getCollisionShape(world, clicked).isEmpty();
        BlockPos target = replaceable ? clicked : clicked.offset(side);
        double y = (!replaceable && side == Direction.UP) ? context.getHitPos().y : target.getY();
        TrailerEntity trailer = type.entityType.create(sw, net.minecraft.entity.SpawnReason.SPAWN_ITEM_USE);
        if (trailer == null) {
            return ActionResult.FAIL;
        }
        trailer.refreshPositionAndAngles(target.getX() + 0.5, y, target.getZ() + 0.5, context.getPlayerYaw(), 0f);
        trailer.setColor(Data.has(stack, "Color") ? Data.of(stack).getInt("Color", 0) : type.defaultColor);
        if (!world.isSpaceEmpty(trailer, trailer.getBoundingBox())) {
            return ActionResult.FAIL;
        }
        sw.spawnEntity(trailer);
        world.playSound(null, trailer.getX(), trailer.getY(), trailer.getZ(), SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 1f, 0.7f);
        world.emitGameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, trailer.getEntityPos());
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().creativeMode) {
            stack.decrement(1);
        }
        return ActionResult.CONSUME;
    }
}
