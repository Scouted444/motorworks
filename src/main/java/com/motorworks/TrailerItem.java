package com.motorworks;

import com.motorworks.mc.Data;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/** Places a trailer, its tongue pointing the way you face. Dyed trailers keep their colour. */
public class TrailerItem extends Item {
    public final TrailerType type;

    public TrailerItem(Properties settings, TrailerType type) {
        super(settings);
        this.type = type;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component base = Component.translatable(getDescriptionId());
        if (Data.has(stack, "Color")) {
            return base.copy().append(Component.literal(" (" + Palette.NAMES[Palette.clamp(Data.of(stack).getIntOr("Color", 0))] + ")"));
        }
        return base;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        if (!(world instanceof ServerLevel sw)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        BlockPos clicked = context.getClickedPos();
        Direction side = context.getClickedFace();
        BlockState state = world.getBlockState(clicked);
        boolean replaceable = state.getCollisionShape(world, clicked).isEmpty();
        BlockPos target = replaceable ? clicked : clicked.relative(side);
        double y = (!replaceable && side == Direction.UP) ? context.getClickLocation().y : target.getY();
        TrailerEntity trailer = type.entityType.create(sw, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        if (trailer == null) {
            return InteractionResult.FAIL;
        }
        trailer.snapTo(target.getX() + 0.5, y, target.getZ() + 0.5, context.getRotation(), 0f);
        trailer.setColor(Data.has(stack, "Color") ? Data.of(stack).getIntOr("Color", 0) : type.defaultColor);
        if (!world.noCollision(trailer, trailer.getBoundingBox())) {
            return InteractionResult.FAIL;
        }
        sw.addFreshEntity(trailer);
        world.playSound(null, trailer.getX(), trailer.getY(), trailer.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.7f);
        world.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, trailer.position());
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}
