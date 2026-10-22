package dev.silent.devourer.compat;

import dev.silent.devourer.entity.DevourerSegment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.projectile.Projectile;

/** WSET's bolt only damages LivingEntity, while worm parts are ordinary Entity.
 * Supply the missed part hit; let WSET retain impact effects and disposal. */
public final class WsetProjectiles {
    private static Float boltDamage;
    public static void hit(Projectile projectile,EntityHitResult hit){
        if(!(projectile.level() instanceof ServerLevel level)
                || !BuiltInRegistries.ENTITY_TYPE.getKey(projectile.getType()).toString().equals("wset:starlight_bolt")
                || !(hit.getEntity() instanceof DevourerSegment part)
                || !(projectile.getOwner() instanceof Player player))return;
        var head=part.owner();
        if(head==null||!head.isAlive()||!player.canAttack(head)||!player.doTeamsAllowDamage(head))return;
        float damage=boltDamage();
        if(damage>0)part.hurtServer(level,level.damageSources().indirectMagic(projectile,player),damage);
    }
    private static float boltDamage(){
        if(boltDamage==null){
            boltDamage=0F;
            try{
                var type=Class.forName("com.myname.extendedtools.item.StaffSpell");
                boltDamage=((Number)type.getMethod("damage").invoke(type.getField("BOLT").get(null))).floatValue();
            }catch(ReflectiveOperationException | LinkageError e){
                org.slf4j.LoggerFactory.getLogger(WsetProjectiles.class).warn("Could not read installed WSET bolt damage; leaving its native behavior unchanged",e);
            }
        }
        return boltDamage;
    }
    private WsetProjectiles(){}
}
