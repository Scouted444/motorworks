package com.motorworks.mixin;

import com.motorworks.WalkIn;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Adds walk-in vehicles' turned floor, wall and roof boxes to the entity collision list every move. */
@Mixin(Entity.class)
public abstract class EntityCollisionMixin {
    @ModifyVariable(method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At("STORE"), ordinal = 0)
    private List<VoxelShape> motorworks$walkInRooms(List<VoxelShape> list) {
        Entity self = (Entity) (Object) this;
        Vec3 v = self.getDeltaMovement();
        return WalkIn.collide(self, self.getBoundingBox().expandTowards(v).inflate(0.75), list);
    }
}
