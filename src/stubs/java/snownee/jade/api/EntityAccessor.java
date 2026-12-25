package snownee.jade.api;

import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;

public interface EntityAccessor extends Accessor<EntityHitResult> {
    Entity getEntity();
}
