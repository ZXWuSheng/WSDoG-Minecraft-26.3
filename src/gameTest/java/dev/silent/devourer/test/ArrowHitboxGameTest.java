package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;

/** Real arrows crossing section faces; includes misses, occlusion and query contracts. */
final class ArrowHitboxGameTest {
    static void run(GameTestHelper h) { new Scenario(h).start(); }
    private static final class Scenario {
        final GameTestHelper h;
        final ServerPlayer player;
        final DevourerEntity boss;
        final Vec3 base;
        Entity target;
        Arrow arrow;
        int index;
        String label;
        float health;
        Scenario(GameTestHelper helper) {
            h=helper;var anchor=h.absoluteVec(new Vec3(96,64,96));
            base=new Vec3(Math.floor(anchor.x/16)*16,80,Math.floor(anchor.z/16)*16);
            player=h.makeMockServerPlayerInLevel();player.setPos(base.add(30,0,30));player.setNoGravity(true);
            player.getAbilities().flying=true;player.getAbilities().invulnerable=true;
            boss=new DevourerEntity(DevourerMod.BOSS.get(),h.getLevel());boss.setNoAi(true);boss.setPos(base.add(80,0,80));
            boss.combatPhase(DevourerEntity.Phase.ORBIT);h.getLevel().addFreshEntity(boss);
        }
        void start(){h.runAfterDelay(3,this::shootCase);}
        void arrange(Entity chosen,Vec3 position,float yaw,float pitch) {
            boss.setPos(base.add(80,0,80));
            for(var part:boss.segments())part.setPos(base.add(100,0,100));
            chosen.setYRot(yaw);chosen.setXRot(pitch);chosen.setPos(position);
            boss.damageCooldownTime=0;boss.setHealth(boss.getMaxHealth());health=boss.getHealth();
        }
        void shootCase() {
            if(index>=72){negativeCases();return;}
            int part=index%3,face=index/3%6,rotation=index/18%2;double speed=index<36?1:12;
            int axis=face/2,sign=face%2==0?1:-1;double edge=sign>0?15:1;
            target=part==0?boss:part==1?boss.segments().getFirst():boss.segments().getLast();
            Vec3 pos=base.add(axis==0?edge:8,axis==1?edge:8,axis==2?edge:8);
            arrange(target,pos,rotation==0?0:53,rotation==0?0:41);
            var box=target.getBoundingBox();var c=box.getCenter();
            Vec3 from=new Vec3(axis==0?(sign>0?box.maxX+3:box.minX-3):c.x,
                    axis==1?(sign>0?box.maxY+3:box.minY-3):c.y,axis==2?(sign>0?box.maxZ+3:box.minZ-3):c.z);
            Vec3 motion=new Vec3(axis==0?-sign*speed:0,axis==1?-sign*speed:0,axis==2?-sign*speed:0);
            label="part="+part+" face="+face+" rotated="+rotation+" speed="+speed;
            arrow=shoot(from,motion,(byte)0);
            h.runAfterDelay(8,()->{
                h.assertTrue(boss.getHealth()<health,"Real arrow missed section-spanning hitbox: "+label+" arrow="+arrow.position()+" box="+box);
                h.assertTrue(health-boss.getHealth()<=Math.ceil(speed*4)+.01,"Arrow duplicated shared damage: "+label);
                queryContracts(target,box);
                arrow.discard();index++;shootCase();
            });
        }
        void queryContracts(Entity e,AABB box) {
            AABB edge=AABB.ofSize(new Vec3(box.maxX-.05,box.getCenter().y,box.getCenter().z),.1,.1,.1);
            var entities=h.getLevel().getEntities((Entity)null,edge,v->v==e);
            h.assertTrue(entities.size()==1,"Untyped query missed/duplicated the large entity");
            var type=EntityTypeTest.forClass(Entity.class);
            h.assertTrue(h.getLevel().getEntities(type,edge,v->v==e).size()==1,"Typed query missed/duplicated the large entity");
            h.assertTrue(h.getLevel().hasEntities(type,edge,v->v==e),"hasEntities missed the large entity");
            h.assertTrue(h.getLevel().getEntities(e,edge,v->true).isEmpty(),"Excluded entity was appended");
            h.assertTrue(h.getLevel().getEntities((Entity)null,edge,v->false).isEmpty(),"Predicate was ignored");
            var limited=new ArrayList<Entity>();
            h.getLevel().getEntities(type,edge,v->v==e,limited,1);
            h.assertTrue(limited.size()==1,"Query maxResults was exceeded");
            // Vanilla expects an initially empty output and checks its limit after adding.
            // Our supplementary pass must never append to an already full output.
            h.getLevel().getData(DevourerMod.LARGE_HITBOXES).append(h.getLevel(),type,edge,v->v==e,limited,1);
            h.assertTrue(limited.size()==1,"Supplementary query exceeded a filled result limit");
        }
        void negativeCases() {
            arrange(boss,base.add(15,8,8),0,0);var box=boss.getBoundingBox();var c=box.getCenter();
            var miss=shoot(new Vec3(box.maxX+3,box.maxY+1,c.z),new Vec3(-1,0,0),(byte)0);
            h.runAfterDelay(8,()->{
                h.assertTrue(boss.getHealth()==health,"Near-miss arrow dealt damage outside the hitbox");miss.discard();
                var wall=BlockPos.containing(box.maxX+1,c.y,c.z);h.getLevel().setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());
                var blocked=shoot(new Vec3(box.maxX+3,c.y,c.z),new Vec3(-1,0,0),(byte)0);
                h.runAfterDelay(8,()->{
                    h.assertTrue(boss.getHealth()==health,"Arrow damaged the boss through a solid wall");blocked.discard();h.getLevel().removeBlock(wall,false);
                    inside(0);
                });
            });
        }
        void inside(int testCase) {
            if (testCase == 6) {
                boss.chargeTell(0);
                piercing();
                return;
            }
            int part = testCase % 3;
            boolean dashing = testCase >= 3;
            boss.chargeTell(dashing ? 2 : 0);
            Entity chosen=part==0?boss:part==1?boss.segments().getFirst():boss.segments().getLast();
            arrange(chosen,base.add(15,8,8),0,0);
            var standardBox = BossDimensions.bounds(chosen.position(), 0, 0, chosen == boss);
            var center = standardBox.getCenter();
            Vec3 from = new Vec3(standardBox.maxX + (dashing ? 1.25 : -.25), center.y, center.z);
            AABB previousBox = dashing ? standardBox : standardBox.deflate(1.5);
            h.assertTrue(!previousBox.contains(from) && chosen.getBoundingBox().contains(from),
                    "Targeting did not cover the new margin for part " + part + ", dashing=" + dashing);
            // Fire tangentially through the new band so the arrow never enters the old box later.
            var shot = shoot(from, new Vec3(0, 0, 1), (byte)0);
            h.runAfterDelay(4,()->{
                h.assertTrue(boss.getHealth() < health, "Arrow fired inside the new margin missed part " + part + ", dashing=" + dashing);
                shot.discard();inside(testCase + 1);
            });
        }
        void piercing() {
            arrange(boss,base.add(15,8,8),0,0);var box=boss.getBoundingBox();var c=box.getCenter();
            var part=boss.segments().getFirst();part.setPos(boss.position());
            var piercing=shoot(new Vec3(box.maxX+3,c.y,c.z),new Vec3(-12,0,0),(byte)4);
            h.runAfterDelay(8,()->{
                h.assertTrue(boss.getHealth()<health&&health-boss.getHealth()<=48.01,"Piercing arrow multiplied shared damage");
                piercing.discard();var area=new AABB(base.add(-30,-20,-30),base.add(140,80,140));boss.discard();
                h.assertTrue(h.getLevel().getEntities((Entity)null,area,e->e instanceof DevourerEntity||e instanceof DevourerSegment).isEmpty(),"Removed boss/segments remained queryable");
                player.discard();System.out.println("WSDOG_ARROW_TEST real_arrow_hits=79 near_miss=passed wall=passed enlarged_margins=6 piercing=passed queries=passed cleanup=passed");h.succeed();
            });
        }
        Arrow shoot(Vec3 from,Vec3 motion,byte pierce) {
            var weapon=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CROSSBOW);
            if(pierce>0)weapon.enchant(h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.PIERCING),pierce);
            var shot=new Arrow(h.getLevel(),player,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW),weapon);
            shot.setNoGravity(true);shot.setBaseDamage(4);
            shot.setPos(from);shot.setDeltaMovement(motion);h.getLevel().addFreshEntity(shot);return shot;
        }
    }
}
