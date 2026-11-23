package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.combat.BossTargeting;
import dev.silent.devourer.entity.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

final class TargetingGameTest {
    static void run(GameTestHelper h) {
        var server=h.getLevel().getServer();var end=server.getLevel(Level.END);var base=h.absoluteVec(new Vec3(0,130,0));
        var near=DevourerGameTests.player(h,"target-near",new Vec3(0,90,0),false);
        h.assertTrue("message.wsdog.dimension".equals(DevourerEntity.trySummon(h.getLevel(),near)),"Overworld summon was accepted");
        move(near,server.getLevel(Level.NETHER),base);
        h.assertTrue("message.wsdog.dimension".equals(DevourerEntity.trySummon(near.level(),near)),"Nether summon was accepted");
        var alternate=DevourerGameTests.player(h,"target-alternate",new Vec3(0,90,0),false);
        var creative=DevourerGameTests.player(h,"target-creative",new Vec3(0,90,0),true);
        var far=DevourerGameTests.player(h,"target-far",new Vec3(0,90,0),false);
        move(near,end,base.add(30,0,0));move(alternate,end,base.add(40,0,0));move(creative,end,base.add(2,0,0));move(far,end,base.add(4000,0,0));
        var targeting=new BossTargeting();
        h.assertTrue(targeting.select(end,base,0,false)==near,"Creative player stole a survival player's target");
        alternate.setPos(base.add(29,0,0));h.assertTrue(targeting.select(end,base,20,false)==near,"Target jittered at nearest-distance boundary");
        alternate.setPos(base.add(5,0,0));h.assertTrue(targeting.select(end,base,60,false)==near,"Minimum target hold was ignored");
        h.assertTrue(targeting.select(end,base,120,false)==alternate,"Clearly nearer player was never selected");
        alternate.setPos(base.add(650,0,0));
        h.assertTrue(targeting.select(end,base,121,false)==near,"Boss chose a rift while a nearby combatant was available");
        alternate.setPos(base.add(5,0,0));
        h.assertTrue(targeting.select(end,base,240,false)==alternate,"Stable target did not recover after remote relocation");
        near.setPos(base.add(1,0,0));h.assertTrue(targeting.select(end,base,1000,true)==alternate,"Committed dash changed target");
        alternate.setGameMode(GameType.SPECTATOR);
        h.assertTrue(targeting.select(end,base,1001,true)==near,"Invalid target did not switch immediately");
        move(near,h.getLevel(),base);
        h.assertTrue(targeting.select(end,base,1002,false)==far,"Dimension-wide distant player was not acquired");
        creative.setGameMode(GameType.SPECTATOR); far.setGameMode(GameType.SPECTATOR);
        h.assertTrue(targeting.select(end,base,1003,false)==null,"Spectators were targeted");
        far.setGameMode(GameType.SURVIVAL);
        h.assertTrue(targeting.select(end,base,1004,false)==far,"Returning combatant waited for another scan");
        var boss=new DevourerEntity(DevourerMod.BOSS.get(),end);boss.setPos(base);boss.combatPhase(DevourerEntity.Phase.ORBIT);boss.refreshBattleChunks(end);end.addFreshEntity(boss);
        h.runAfterDelay(60,()->{
            h.assertTrue(boss.battleTarget()==far&&boss.distanceToSqr(far)<160*160,"Boss did not teleport to distant player: ticks="+boss.tickCount+" target="+boss.battleTarget()+" pos="+boss.position());
            h.assertTrue(boss.segments().size()==25,"Teleport lost body segments");
            creative.setGameMode(GameType.SPECTATOR);move(far,h.getLevel(),base.add(4000,0,0));
            h.runAfterDelay(250,()->{
                h.assertTrue(!boss.isRemoved()&&boss.battleTarget()==null,"Dimension departure ended the encounter before the return grace");
                h.assertTrue(boss.hazards().stream().noneMatch(e->!e.isRemoved())&&boss.volleys().stream().noneMatch(e->!e.isRemoved()),"Boss kept attacks while no players remained");
                move(far,end,base.add(12000,0,0));
                h.runAfterDelay(40,()->{
                    h.assertTrue(boss.battleTarget()==far&&!boss.isRemoved()&&boss.distanceToSqr(far)<160*160,"Return at distant position did not resume battle: tick="+boss.tickCount+" target="+boss.battleTarget()+" removed="+boss.isRemoved()+" pos="+boss.position()+" far="+far.position()+" farRemoved="+far.isRemoved()+" online="+(server.getPlayerList().getPlayer(far.getUUID())==far)+" dimension="+far.level().dimension());
                    move(far,h.getLevel(),base.add(12000,0,0));
                    h.runAfterDelay(BossConfig.DIMENSION_RETURN_TICKS.get()+30,()->{
                        h.assertTrue(boss.isRemoved()&&boss.heldChunkCount()==0,"Expired return grace leaked the encounter");
                        near.discard();alternate.discard();creative.discard();far.discard();
                        System.out.println("WSDOG_TARGETING end_only=passed stable=passed warning_lock=passed spectator=passed global_4000=passed teleport=passed return_12000=passed grace60s=passed cleanup=passed");h.succeed();
                    });
                });
            });
        });
    }
    private static void move(ServerPlayer p,ServerLevel level,Vec3 pos) {
        p.teleportTo(level,pos.x,pos.y,pos.z,Set.of(),0,0,true);p.connection.markClientLoaded();p.hasChangedDimension();p.setNoGravity(true);p.getAbilities().invulnerable=true;
    }
}
