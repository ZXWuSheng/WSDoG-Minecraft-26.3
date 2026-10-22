package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import java.util.ArrayList;

/** Native health, incoming-event normalization and installed equipment-mod damage. */
final class EndgameHealthGameTest {
    static void run(GameTestHelper h) {
        if(Boolean.getBoolean("devourer.qaInterop"))for(String id:new String[]{"wsee","wset","timeadventure"})
            h.assertTrue(ModList.get().isLoaded(id),"Integration run did not load "+id);
        new Scenario(h).next();
    }
    private static final class Scenario {
        final GameTestHelper h;
        final ArrayList<ServerPlayer> players=new ArrayList<>();
        DevourerEntity boss;
        Scenario(GameTestHelper h){this.h=h;}
        void next(){
            if(players.size()==5){
                players.forEach(ServerPlayer::discard);
                System.out.println("WSDOG_ENDGAME native_health=passed players_1_to_5=passed head_body_tail=passed shared_cooldown=passed transition=passed");
                h.succeed();return;
            }
            var player=DevourerGameTests.player(h,"endgame-"+players.size(),new Vec3(12,90,12),true);
            players.add(player);
            boss=new DevourerEntity(DevourerMod.BOSS.get(),h.getLevel());boss.setNoAi(true);
            boss.setPos(h.absoluteVec(new Vec3(20,90,20)));boss.combatPhase(DevourerEntity.Phase.ORBIT);h.getLevel().addFreshEntity(boss);
            h.runAfterDelay(8,this::check);
        }
        void check(){
            float expected=(float)(BossConfig.HEALTH.get()*(1+.6F*(Math.min(4,players.size())-1)));
            h.assertTrue(expected>1024&&Math.abs(boss.getMaxHealth()-expected)<.01,"Native health was clamped or multiplayer scale applied twice");
            h.assertTrue(boss.battleMaxHealth()==boss.getMaxHealth()&&boss.battleHealth()==boss.getHealth(),"HUD health differs from native health");
            h.assertTrue(Math.abs(boss.getAttributeValue(Attributes.MAX_HEALTH)-boss.getMaxHealth())<.01,"Attribute and displayed health disagree");
            var source=h.getLevel().damageSources().playerAttack(players.getFirst());
            reset();boss.hurtPart(h.getLevel(),source,20,false);near(loss(),8,"Body reduction");
            boss.hurtServer(h.getLevel(),source,20);near(loss(),20,"Shared body/head cooldown");
            reset();boss.hurtPart(h.getLevel(),source,20,true);near(loss(),20,"Tail damage");
            reset();boss.hurtServer(h.getLevel(),source,20);near(loss(),20,"Head damage was scaled twice");
            boss.combatPhase(DevourerEntity.Phase.TRANSITION);reset();boss.hurtServer(h.getLevel(),source,1000);near(loss(),0,"Transition invulnerability");
            boss.combatPhase(DevourerEntity.Phase.ORBIT);
            if(players.size()==1&&ModList.get().isLoaded("timeadventure"))teaUpgrades();
            if(ModList.get().isLoaded("wset"))wset();
            if(ModList.get().isLoaded("wsee"))wsee();
            System.out.println("WSDOG_ENDGAME players="+players.size()+" native_max="+boss.getMaxHealth()+" displayed_max="+boss.battleMaxHealth());
            boss.discard();h.runAfterDelay(2,this::next);
        }
        void wset(){
            var arrow=new Arrow(h.getLevel(),players.getFirst(),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW),
                    new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("wset","wraith_bow"))));
            arrow.getPersistentData().putFloat("wset:wraith_damage",20);
            var source=h.getLevel().damageSources().arrow(arrow,players.getFirst());
            reset();boss.hurtPart(h.getLevel(),source,999,false);near(loss(),8,"WSET normalization bypassed body reduction");
            boss.hurtServer(h.getLevel(),source,999);near(loss(),20,"WSET body/head cooldown duplicated damage");
            reset();boss.hurtPart(h.getLevel(),source,999,true);near(loss(),20,"WSET tail normalization");
            try {
                var key=(ResourceKey<net.minecraft.world.damagesource.DamageType>)Class.forName("com.myname.extendedtools.entity.WraithBowSpecialProjectile").getField("DAMAGE").get(null);
                var special=h.getLevel().damageSources().source(key,players.getFirst());
                reset();boss.hurtServer(h.getLevel(),special,8);boss.hurtServer(h.getLevel(),special,8);
                near(loss(),16,"WSET special bypass-cooldown hits were suppressed or multiplied");
            }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            System.out.println("WSDOG_INTEROP wset_normalized_arrow_body=8 tail=20 head_total=20 two_special_hits=16 players="+players.size());
        }
        void wsee(){
            try {
                var method=Class.forName("cn.wusheng.oatz.WseeMod").getDeclaredMethod("percentMaxHealthDamage",net.minecraft.world.entity.LivingEntity.class,double.class);
                method.setAccessible(true);float amount=(float)method.invoke(null,boss,.01D);
                near(amount,boss.getMaxHealth()*.01F,"WSEE sees the wrong maximum health");
                var key=ResourceKey.create(Registries.DAMAGE_TYPE,Identifier.fromNamespaceAndPath("wsee","bleeding"));
                reset();boss.hurtServer(h.getLevel(),h.getLevel().damageSources().source(key,players.getFirst()),amount);
                near(loss(),amount,"WSEE percentage damage was silently reduced");
                System.out.println("WSDOG_INTEROP wsee_one_percent="+loss()+" native_max="+boss.getMaxHealth());
            }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
        void teaUpgrades(){
            try {
                var type=Class.forName("com.ksqsnk.timeadventure.upgrade.AttributeUpgrades$Type");
                var upgrade=Class.forName("com.ksqsnk.timeadventure.upgrade.AttributeUpgrades").getMethod("upgrade",ServerPlayer.class,type);
                var player=players.getFirst();float original=player.getMaxHealth();
                for(int i=0;i<40;i++)h.assertTrue((boolean)upgrade.invoke(null,player,type.getField("HEALTH").get(null)),"TEA health scroll failed");
                near(player.getMaxHealth(),original+80,"TEA health growth");
                h.assertTrue(player.getMaxHealth()>=100,"TEA test character did not reach 100 HP");
                System.out.println("WSDOG_INTEROP tea_real_health_scrolls=40 player_max="+player.getMaxHealth());
            }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
        void reset(){boss.setHealth(boss.getMaxHealth());boss.damageCooldownTime=0;}
        float loss(){return boss.getMaxHealth()-boss.getHealth();}
        void near(float actual,float expected,String message){h.assertTrue(Math.abs(actual-expected)<.025,message+": expected="+expected+" actual="+actual);}
    }
}
