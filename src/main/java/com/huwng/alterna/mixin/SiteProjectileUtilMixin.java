package com.huwng.alterna.mixin;

import com.huwng.alterna.site.physics.PhysicalEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A box that lies askew is hit where it is, not anywhere in the upright box round it: they stand close together on a shelf. */
@Mixin(ProjectileUtil.class)
public class SiteProjectileUtilMixin {
    private static final String CLIP = "Lnet/minecraft/world/phys/AABB;clip(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Ljava/util/Optional;";

    @WrapOperation(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = CLIP))
    private static Optional<Vec3> alterna$clipPointedAt(AABB box, Vec3 from, Vec3 to, Operation<Optional<Vec3>> clip, @Local(ordinal = 2) Entity entity) {
        return entity instanceof PhysicalEntity solid ? Optional.ofNullable(solid.clip(from, to, null)) : clip.call(box, from, to);
    }

    @WrapOperation(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = CLIP))
    private static Optional<Vec3> alterna$clipHit(AABB box, Vec3 from, Vec3 to, Operation<Optional<Vec3>> clip, @Local(ordinal = 2) Entity entity) {
        return entity instanceof PhysicalEntity solid ? Optional.ofNullable(solid.clip(from, to, null)) : clip.call(box, from, to);
    }

    @WrapOperation(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;contains(Lnet/minecraft/world/phys/Vec3;)Z"))
    private static boolean alterna$insidePointedAt(AABB box, Vec3 from, Operation<Boolean> contains, @Local(ordinal = 2) Entity entity) {
        return !(entity instanceof PhysicalEntity) && contains.call(box, from);
    }
}
