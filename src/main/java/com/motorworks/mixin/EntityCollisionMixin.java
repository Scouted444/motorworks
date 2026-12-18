package com.motorworks.mixin;

import com.motorworks.WalkIn;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Adds walk-in vehicles' turned floor, wall and roof boxes to the entity collision list every move. */
@Mixin(Entity.class)
public abstract class EntityCollisionMixin {
    @ModifyVariable(method = "adjustMovementForCollisions(Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/Vec3d;",
            at = @At("STORE"), ordinal = 0)
    private List<VoxelShape> motorworks$walkInRooms(List<VoxelShape> list) {
        Entity self = (Entity) (Object) this;
        Vec3d v = self.getVelocity();
        return WalkIn.collide(self, self.getBoundingBox().stretch(v).expand(0.75), list);
    }
}
