package dev.silent.devourer.test;

import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.combat.DashRoute;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Real server AI: timed wind-ups, locked movement, five exits and cancellation. */
final class DashTrackGameTest {
    static void run(GameTestHelper helper) { new Scenario(helper).start(); }
    private static final class Scenario {
        final GameTestHelper h;
        final DevourerEntity boss;
        final ServerPlayer player;
        DashRoute route;
        Vec3 origin,delta;
        long warnedAt;
        int phase,launched,finishedAt;
        boolean interrupted;
        boolean launching,targetMoved,cancelled;
        Scenario(GameTestHelper helper) {
            h=helper;player=h.makeMockServerPlayerInLevel();
            player.setPos(h.absoluteVec(new Vec3(96,80,32)));player.setNoGravity(true);player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying=true;player.getAbilities().invulnerable=true;
            boss=new DevourerEntity(DevourerMod.BOSS.get(),h.getLevel());
            boss.setPos(player.position().add(-30,0,0));boss.combatPhase(DevourerEntity.Phase.AGGRESSIVE);
            h.getLevel().addFreshEntity(boss);
        }
        void start() {
            // Vertical and boundary routes must stay finite and on one straight line.
            Vec3 origin=boss.position(),top=new Vec3(origin.x,h.getLevel().getMaxY()-20,origin.z);
            var vertical=DashRoute.plan(boss,top,top.add(0,100,0),10,100);
            h.assertTrue(vertical.displacement().length()<=4.01&&vertical.direction().y==1,"Vertical route did not stop at the world ceiling");
            var zero=DashRoute.plan(boss,origin,origin,10,30);
            h.assertTrue(Double.isFinite(zero.direction().z)&&zero.duration()==3,"Coincident target produced an invalid route");
            h.onEachTick(this::tick);
        }
        void tick() {
            long now=h.getLevel().getGameTime();
            if(phase==4){
                if(!cancelled) {
                    if(boss.committedDash()!=null){
                        if(!interrupted){
                            boss.combatPhase(DevourerEntity.Phase.ORBIT);
                            h.assertTrue(boss.committedDash()==null,"Changing phase left an obsolete dash");
                            boss.combatPhase(DevourerEntity.Phase.AGGRESSIVE);interrupted=true;
                        }else{player.discard();cancelled=true;finishedAt=boss.tickCount;}
                    }
                    return;
                }
                if(boss.tickCount<=finishedAt+2)return;
                h.assertTrue(boss.committedDash()==null&&boss.chargeTell()==0,"Losing the target left a committed dash");
                if(boss.tickCount<finishedAt+40)return;
                boss.discard();h.assertTrue(boss.heldChunkCount()==0,"Dash cleanup left chunk tickets");
                h.succeed();return;
            }
            DashRoute current=boss.committedDash();
            if(current!=null&&current!=route) {
                route=current;origin=current.origin();delta=current.displacement();warnedAt=now;launching=false;targetMoved=false;
                h.assertTrue(delta.lengthSqr()>.01,"Warning route is empty");
                checkHitboxes(false);
                System.out.println("WSDOG_DASH_TEST warning phase="+phase+" at="+now+" origin="+origin+" delta="+delta);
            }
            if(route==null)return;
            if(!launching) {
                if(!targetMoved&&now-warnedAt==10) {
                    player.setPos(player.position().add(0,0,12));targetMoved=true;
                }
                h.assertTrue(boss.committedDash()==route,"Dash changed after commitment");
                if(boss.chargeTell()!=2) {
                    if (phase == 0) h.assertTrue(boss.hazards().isEmpty(), "Ordinary wind-up spawned a position marker");
                    h.assertTrue(now-warnedAt<36,"Warning never released");
                    if(phase==0)h.assertTrue(boss.position().distanceToSqr(origin)<1e-8,"Boss moved during the ordinary warning");
                    return;
                }
                h.assertTrue(now-warnedAt==35,"Dash warning was not 35 ticks: "+(now-warnedAt));
                double expectedSpeed = phase == 0 ? 8.1 : phase == 1 ? 16.2 : 22.68;
                h.assertTrue(Math.abs(boss.motion().length() - Math.min(expectedSpeed, delta.length())) < .001,
                        "Wrong launch speed in phase " + phase + ": " + boss.motion().length());
                checkHitboxes(true);
                launching=true;launched++;
                System.out.println("WSDOG_DASH_TEST launch="+launched+" windupTicks="+(now-warnedAt));
            }
            Vec3 offset=boss.position().subtract(origin),direction=delta.normalize();
            h.assertTrue(offset.cross(direction).length()<.001,"Dash left its advertised line: "+offset);
            h.assertTrue(offset.dot(direction)<=delta.length()+.001,"Dash overshot the advertised endpoint");
            if(boss.chargeTell()==2)return;
            checkHitboxes(false);
            route=null;
            if(phase==0){phase=1;boss.setHealth(boss.getMaxHealth()*.6F);}
            else if(phase==1){phase=2;boss.setHealth(boss.getMaxHealth()*.2F);boss.combatPhase(DevourerEntity.Phase.MAELSTROM);}
            else if(phase==2&&launched==7){
                h.assertTrue(boss.phase()==DevourerEntity.Phase.ORBIT,"Five portal lunges did not complete");
                phase=4;player.setPos(boss.position().add(30,0,0));boss.combatPhase(DevourerEntity.Phase.AGGRESSIVE);
            }
        }
        void checkHitboxes(boolean dashing) {
            checkHitbox(boss, dashing);
            for (var segment : boss.segments()) checkHitbox(segment, dashing);
        }

        void checkHitbox(Entity part, boolean dashing) {
            var model = BossDimensions.bounds(part.position(), part.getYRot(), part.getXRot(), part == boss)
                    .deflate(BossDimensions.HIT_PADDING);
            var expected = model.inflate(dashing ? 5 : 3.5);
            var actual = part.getBoundingBox();
            h.assertTrue(expected.getCenter().distanceToSqr(actual.getCenter()) < 1e-6
                            && Math.abs(expected.getXsize() - actual.getXsize()) < .001
                            && Math.abs(expected.getYsize() - actual.getYsize()) < .001
                            && Math.abs(expected.getZsize() - actual.getZsize()) < .001,
                    "Wrong targeting box for " + part.getType() + ", dashing=" + dashing);
        }

    }
}
