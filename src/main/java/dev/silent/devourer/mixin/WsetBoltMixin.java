package dev.silent.devourer.mixin;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Optional WSET integration: this custom bolt does not fire ProjectileImpactEvent. */
@Pseudo
@Mixin(targets="com.myname.extendedtools.entity.StarlightBoltEntity",remap=false)
abstract class WsetBoltMixin {
    @Inject(method="onHitEntity",at=@At("HEAD"),require=0)
    private void wsdog$segmentHit(EntityHitResult hit,CallbackInfo ci){
        dev.silent.devourer.compat.WsetProjectiles.hit((Projectile)(Object)this,hit);
    }
}
