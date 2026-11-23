package dev.silent.devourer.test;

import dev.silent.devourer.BossDifficulty;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.combat.LaserPatterns;
import dev.silent.devourer.entity.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import java.util.List;

final class MobDamageGameTest {
    static void run(GameTestHelper h) {
        var level=h.getLevel();
        Vec3 anchor=h.absoluteVec(new Vec3(-100,110,-70));
        var player=DevourerGameTests.player(h,"mob-dash-target",new Vec3(-65,110,2),false);
        var boss=new DevourerEntity(DevourerMod.BOSS.get(),level);
        boss.configureDifficulty(BossDifficulty.NORMAL,BossDifficulty.NORMAL.snapshot());
        boss.setNoAi(true);boss.setPos(anchor.add(10,0,0));boss.refreshBattleChunks(level);level.addFreshEntity(boss);
        var watch=new java.util.concurrent.atomic.AtomicReference<Runnable>(() -> {});
        h.onEachTick(()->watch.get().run());
        h.runAfterDelay(5,()->{
            var cow=mob(h,EntityTypes.COW,anchor);
            var husk=mob(h,EntityTypes.HUSK,anchor.add(5,0,0));
            var miss=mob(h,EntityTypes.PIG,anchor.add(0,0,5));
            float ownHealth=boss.getHealth();
            var line=new LaserPatterns.Beam(Vec3.ZERO,new Vec3(1,0,0),32,0);
            var volley=LaserVolleyEntity.spawn(boss,anchor.add(-12,1,0),List.of(List.of(line,line)),2,0,-1,0,Vec3.ZERO,line.direction());
            volley.tick();volley.tick();
            h.assertTrue(cow.getHealth()==100 && husk.getHealth()==100,"Warning damaged mobs");
            volley.tick();
            h.assertTrue(cow.getHealth()==100-boss.stats().laser() && husk.getHealth()<100 && miss.getHealth()==100,
                    "Overlapping beams, hostile/passive hit or off-axis miss incorrect");
            h.assertTrue(boss.getHealth()==ownHealth,"The volley hit its owner or segments");
            volley.discard();

            Vec3 fire=anchor.add(0,1,20);
            var farther=mob(h,EntityTypes.PIG,fire.add(0,-1,13));
            var nearer=mob(h,EntityTypes.COW,fire.add(0,-1,6));
            var shot=boss.effect(CosmicHazard.FIREBALL,fire,new Vec3(0,0,17),40);
            shot.tick();
            h.assertTrue(nearer.getHealth()==100-boss.stats().fireball() && nearer.hasEffect(DevourerMod.GODSLAYER_BURN)
                    && farther.getHealth()==100 && shot.isRemoved(),"Fireball failed the first intersection");
            float afterFireball=nearer.getHealth();
            nearer.damageCooldownTime=0;
            DevourerMod.GODSLAYER_BURN.get().applyEffectTick(level,nearer,0);
            h.assertTrue(nearer.getHealth()==afterFireball,"Burn bypassed mob cooldown");
            long fireTick=level.getGameTime();

            Vec3 start=anchor.add(0,0,72);
            player.setPos(start.add(35,0,0));
            var inPath=mob(h,EntityTypes.COW,start.add(17,0,0));
            var outside=mob(h,EntityTypes.PIG,start.add(17,0,14));
            boss.emerge(start,new Vec3(1,0,0));boss.combatPhase(DevourerEntity.Phase.AGGRESSIVE);boss.setNoAi(false);
            watch.set(new Runnable() {
                Mob tailVictim;
                boolean sawWindup, checkedBurn;
                public void run(){
                    if(!checkedBurn && level.getGameTime()-fireTick>=22){
                        nearer.damageCooldownTime=0;
                        DevourerMod.GODSLAYER_BURN.get().applyEffectTick(level,nearer,0);
                        h.assertTrue(nearer.getHealth()==afterFireball-boss.burnDamage(),"Burn missed the next eligible interval");
                        checkedBurn=true;
                    }
                    if (boss.chargeTell()==1 && tailVictim==null)sawWindup=true;
                    if (inPath.getHealth()==100)return;
                    h.assertTrue(sawWindup && boss.battleTarget()==player && outside.getHealth()==100,
                            "The mob attracted the dash or damage reached outside the swept box");
                    if(tailVictim==null){
                        var tail=boss.segments().getLast();
                        if(tail.distanceToSqr(boss)>144)tailVictim=mob(h,EntityTypes.PIG,tail.position().add(0,1,0));
                        return;
                    }
                    if(tailVictim.getHealth()==100 || !checkedBurn)return;
                    h.assertTrue(tailVictim.getHealth()==100-boss.stats().body(),"Expected a following body/tail hit");
                    for(var entity:List.of(cow,husk,miss,farther,nearer,inPath,outside,tailVictim,boss,player))entity.discard();
                    System.out.println("WSDOG_MOB_DAMAGE dash=true body_or_tail=true laser=true fireball=true burn=true miss=true selfExcluded=true targetPlayer=true");
                    h.succeed();
                }
            });
        });
    }

    private static <T extends Mob> T mob(GameTestHelper h,EntityType<T> type,Vec3 position){
        T mob=type.create(h.getLevel(),EntitySpawnReason.COMMAND);
        mob.setNoAi(true);mob.setNoGravity(true);mob.setPersistenceRequired();mob.setPos(position);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        mob.setHealth(100);h.getLevel().addFreshEntity(mob);return mob;
    }
    private MobDamageGameTest() {}
}
