package dev.silent.devourer.mixin;

import dev.silent.devourer.DevourerMod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;
import java.util.function.Predicate;

/** Vanilla's section search assumes small entities. Append only omitted WSDoG hitboxes. */
@Mixin(Level.class)
abstract class LevelEntityQueryMixin {
    @Inject(method="getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",at=@At("RETURN"))
    private void wsdog$includeLargeParts(Entity except,AABB area,Predicate<? super Entity> selector,CallbackInfoReturnable<List<Entity>> cir) {
        Level level=(Level)(Object)this;
        var index=level.getExistingDataOrNull(DevourerMod.LARGE_HITBOXES);
        if(index!=null)index.append(level,except,area,selector,cir.getReturnValue());
    }
    @Inject(method="getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",at=@At("RETURN"))
    private <T extends Entity> void wsdog$includeTypedParts(EntityTypeTest<Entity,T> type,AABB area,Predicate<? super T> selector,List<? super T> output,int limit,CallbackInfo ci) {
        Level level=(Level)(Object)this;
        var index=level.getExistingDataOrNull(DevourerMod.LARGE_HITBOXES);
        if(index!=null)index.append(level,type,area,selector,output,limit);
    }
    @Inject(method="hasEntities",at=@At("RETURN"),cancellable=true)
    private <T extends Entity> void wsdog$hasLargeParts(EntityTypeTest<Entity,T> type,AABB area,Predicate<? super T> selector,CallbackInfoReturnable<Boolean> cir) {
        if(cir.getReturnValueZ())return;
        Level level=(Level)(Object)this;
        var index=level.getExistingDataOrNull(DevourerMod.LARGE_HITBOXES);
        if(index!=null&&index.any(level,type,area,selector))cir.setReturnValue(true);
    }
}
