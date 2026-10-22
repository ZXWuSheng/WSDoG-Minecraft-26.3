package dev.silent.devourer.mixin;

import dev.silent.devourer.entity.DevourerEntity;
import dev.silent.devourer.entity.DevourerSegment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.ArrayList;
import java.util.Collection;

/** An arrow released within a large WSDoG hitbox already intersects that target. */
@Mixin(AbstractArrow.class)
abstract class ArrowInsideHitboxMixin {
    @Shadow protected abstract boolean canHitEntity(Entity entity);

    @Inject(method="findHitEntities",at=@At("RETURN"),cancellable=true)
    private void wsdog$includeContainingParts(Vec3 from,Vec3 to,CallbackInfoReturnable<Collection<EntityHitResult>> cir) {
        if(from.distanceToSqr(to)<1E-12)return; // No flight remaining before the block clip.
        var arrow=(AbstractArrow)(Object)this;
        var containing=arrow.level().getEntities(arrow,AABB.ofSize(from,.001,.001,.001),e->
                (e instanceof DevourerEntity||e instanceof DevourerSegment)
                &&e.getBoundingBox().contains(from)&&canHitEntity(e));
        if(containing.isEmpty())return;
        var hits=new ArrayList<>(cir.getReturnValue());
        for(var e:containing)if(hits.stream().noneMatch(hit->hit.getEntity()==e))hits.add(new EntityHitResult(e,from));
        // Keep vanilla piercing, damage, effects and impact-event handling in AbstractArrow.
        cir.setReturnValue(hits);
    }
}
