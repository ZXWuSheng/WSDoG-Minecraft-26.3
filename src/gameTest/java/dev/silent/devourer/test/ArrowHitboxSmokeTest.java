package dev.silent.devourer.test;

import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import java.util.ArrayList;
import java.util.Set;

/** Silent, real client/server test of crosshair selection and arrows at oversized edges. */
final class ArrowHitboxSmokeTest {
    private static int tick;
    private static DevourerEntity boss;
    private static volatile int targetId=-1;
    private static volatile boolean damaged;
    private static float before;
    static void tick(Minecraft mc) {
        if(mc.player==null||mc.getSingleplayerServer()==null||mc.isPaused())return;
        tick++;var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
        if(tick==1) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server.execute(()->{
                var level=server.overworld();var stale=new ArrayList<Entity>();
                for(var e:level.getAllEntities())if(e instanceof DevourerEntity||e instanceof DevourerSegment||e instanceof CosmicHazard||e instanceof LaserVolleyEntity||e instanceof SummoningRitual)stale.add(e);
                stale.forEach(Entity::discard);server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
                var p=server.getPlayerList().getPlayer(id);p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                p.teleportTo(level,30,108,8,Set.of(),90,0,true);
                boss=new DevourerEntity(DevourerMod.BOSS.get(),level);boss.setNoAi(true);boss.setPos(80,108,80);boss.combatPhase(DevourerEntity.Phase.ORBIT);level.addFreshEntity(boss);
            });
        }
        for (int testCase = 0; testCase < 6; testCase++) {
            int part = testCase % 3;
            int start = 40 + testCase * 80;
            boolean dashing = testCase >= 3;
            if(tick==start)server.execute(()->{
                boss.chargeTell(dashing ? 2 : 0);
                boss.setPos(80,108,80);for(var segment:boss.segments())segment.setPos(100,108,100);
                Entity target=part==0?boss:part==1?boss.segments().getFirst():boss.segments().getLast();
                target.setYRot(0);target.setXRot(0);target.setPos(15,108,8);
                var b=target.getBoundingBox();var p=server.getPlayerList().getPlayer(id);
                // Place the previous box beyond sword reach, with the enlarged box just within it.
                p.teleportTo(p.level(),b.maxX+p.entityInteractionRange()-.25,b.getCenter().y-p.getEyeHeight(),b.getCenter().z,Set.of(),90,0,true);
                boss.damageCooldownTime=0;boss.setHealth(boss.getMaxHealth());before=boss.getHealth();damaged=false;targetId=target.getId();
            });
            if(tick==start+40) {
                var target=mc.level.getEntity(targetId);
                if(target==null||!(mc.hitResult instanceof EntityHitResult hit)||hit.getEntity()!=target)
                    throw new IllegalStateException("Crosshair missed part=" + part + " dashing=" + dashing + " hit=" + mc.hitResult);
                var standard = BossDimensions.bounds(target.position(), 0, 0, part == 0);
                var previous = dashing ? standard : standard.deflate(1.5);
                if (mc.player.isWithinEntityInteractionRange(previous, 0))
                    throw new IllegalStateException("Player could already reach the previous margin");
                var b=target.getBoundingBox();var edge=AABB.ofSize(new Vec3(b.maxX-.05,b.getCenter().y,b.getCenter().z),.1,.1,.1);
                if(mc.level.getEntities((Entity)null,edge,e->e==target).size()!=1)throw new IllegalStateException("Client large-part index missed/duplicated part="+part);
                Screenshot.grab(mc.gameDirectory,"arrow-hitbox-" + part + (dashing ? "-dash" : "") + ".png",mc.gameRenderer.mainRenderTarget(),1,m->{});
                mc.gameMode.attack(mc.player, target);
            }
            if (tick == start + 48) {
                server.execute(()->{
                    if (boss.getHealth() >= before) throw new IllegalStateException("Server rejected melee at the new margin");
                    before = boss.getHealth();
                    boss.damageCooldownTime = 0;
                    var p=server.getPlayerList().getPlayer(id);var arrow=new Arrow(p.level(),p,new ItemStack(Items.ARROW),new ItemStack(Items.BOW));
                    arrow.setPos(p.getEyePosition());arrow.setDeltaMovement(-1,0,0);arrow.setBaseDamage(4);arrow.setNoGravity(true);p.level().addFreshEntity(arrow);
                });
            }
            if(tick==start+62)server.execute(()->damaged=boss.getHealth()<before);
            if(tick==start+69) {
                if(!damaged)throw new IllegalStateException("Client/server real arrow failed part="+part);
                System.out.println("WSDOG_ARROW_CLIENT part=" + part + " dashing=" + dashing + " crosshair=passed melee=passed real_arrow=passed");
            }
        }
        if(tick==520)server.execute(()->boss.discard());
        if(tick==550) {
            if(mc.level.getEntity(targetId)!=null)throw new IllegalStateException("Client retained removed hitbox");
            System.out.println("WSDOG_ARROW_CLIENT cleanup=passed master="+mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));mc.stop();
        }
    }
}
