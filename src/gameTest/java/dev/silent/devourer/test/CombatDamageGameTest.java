package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Measures the real target-version damage pipeline; no hand-written armor formula. */
final class CombatDamageGameTest {
    static void run(GameTestHelper h) {
        var level=h.getLevel();var p=DevourerGameTests.player(h,"damage-baseline",new Vec3(10,90,10),false);
        p.getAbilities().invulnerable=false;p.setNoGravity(true);p.setPos(h.absoluteVec(new Vec3(10,90,10)));
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);p.setHealth(1000);
        var slots=new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
        var items=new net.minecraft.world.item.Item[]{Items.NETHERITE_HELMET,Items.NETHERITE_CHESTPLATE,Items.NETHERITE_LEGGINGS,Items.NETHERITE_BOOTS};
        var protection=level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);
        for(int i=0;i<4;i++){var stack=new ItemStack(items[i]);stack.enchant(protection,4);p.setItemSlot(slots[i],stack);}
        var boss=new DevourerEntity(DevourerMod.BOSS.get(),level);boss.setNoAi(true);boss.setPos(p.position().add(60,0,0));boss.combatPhase(DevourerEntity.Phase.ORBIT);level.addFreshEntity(boss);
        boolean challenge=BossConfig.CHALLENGE.get();
        var armorLimit=(dev.silent.devourer.mixin.HealthAttributeAccess)Attributes.ARMOR.value();
        double oldArmorLimit=armorLimit.wsdog$maximum();
        armorLimit.wsdog$maximum(Math.max(1000,oldArmorLimit)); // QA-only simulation of TEA's uncapped armor.
        h.runAfterDelay(80,()->{
            // Embedded connections send no client movement tick; apply actual equipped modifiers.
            p.doTick();
            h.assertTrue(p.getArmorValue()==20&&p.getAttributeValue(Attributes.ARMOR_TOUGHNESS)==12,"Netherite baseline attributes incorrect: armor="+p.getArmorValue()+" toughness="+p.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            try {
                for(int phase=1;phase<=2;phase++) {
                    if(phase==2)boss.enterPhaseTwo();
                    for(boolean hardMode:new boolean[]{false,true}) {
                        BossConfig.CHALLENGE.set(hardMode);
                        for(var difficulty:new Difficulty[]{Difficulty.NORMAL,Difficulty.HARD}) {
                            level.getServer().setDifficulty(difficulty,true);
                            for(int defense=0;defense<5;defense++) {
                                p.removeAllEffects();p.getAttribute(Attributes.ARMOR).setBaseValue(defense==0?0:defense==1?10:defense==4?40:20);
                                if(defense==3)p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,1000,0));
                                String profile=new String[]{"armor20_prot4","armor30_prot4","armor40_prot4","armor40_prot4_res1","armor60_prot4"}[defense];
                                // Each matrix entry represents a newly selected Hard encounter.
                                // Active bosses now deliberately ignore later config changes.
                                var selectedStats=BossDifficulty.HARD.snapshot();
                                float[] attacks={selectedStats.head(),selectedStats.body(),selectedStats.fireball(),selectedStats.laser(),selectedStats.laser()*1.75F};
                                String[] names={"head","body","fireball","laser","big_laser"};
                                for(int i=0;i<attacks.length;i++) {
                                    for(var slot:slots)p.getItemBySlot(slot).setDamageValue(0);
                                    p.damageCooldownTime=0;p.setHealth(1000);p.setAbsorptionAmount(0);
                                    float raw=boss.attackDamage(attacks[i]);boolean accepted=p.hurtServer(level,p.damageSources().mobAttack(boss),raw);
                                    float actual=1000-p.getHealth();h.assertTrue(accepted&&actual>0&&actual<raw,"Damage pipeline rejected protected hit");
                                    System.out.printf(java.util.Locale.ROOT,"WSDOG_DAMAGE phase=%d challenge=%s difficulty=%s profile=%s attack=%s raw=%.3f actual=%.5f%n",phase,hardMode,difficulty,profile,names[i],raw,actual);
                                }
                                // This matrix isolates mitigation; shared damage timing runs in the encounter tests.
                                p.damageCooldownTime=0;p.setHealth(1000);p.hurtServer(level,p.damageSources().magic(),BossConfig.BURN_DAMAGE.get().floatValue());
                                float burn=1000-p.getHealth();h.assertTrue(burn>0&&burn<BossConfig.BURN_DAMAGE.get(),"Burn protection pipeline failed");
                                System.out.printf(java.util.Locale.ROOT,"WSDOG_DAMAGE phase=%d challenge=%s difficulty=%s profile=%s attack=burn raw=%.3f actual=%.5f%n",phase,hardMode,difficulty,profile,BossConfig.BURN_DAMAGE.get(),burn);
                            }
                        }
                    }
                }
                System.out.println("WSDOG_DAMAGE measured=240 baseline=netherite_protection4 source=real_hurtServer target_health=100_plus");
            } finally {
                armorLimit.wsdog$maximum(oldArmorLimit);BossConfig.CHALLENGE.set(challenge);level.getServer().setDifficulty(Difficulty.NORMAL,true);boss.discard();p.discard();
            }
            h.succeed();
        });
    }
}
