package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** Real armor durability and actual WSET bolt flight, rather than direct damage alone. */
final class EquipmentCombatGameTest {
    static void run(GameTestHelper h){new Scenario(h).start();}
    private static final class Scenario{
        final GameTestHelper h;ServerPlayer p;DevourerEntity boss;int shot;
        final EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
        Scenario(GameTestHelper h){this.h=h;}
        void start(){
            p=DevourerGameTests.player(h,"equipment",new Vec3(8,85,8),false);p.setNoGravity(true);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);p.setHealth(1000);
            Item[] armor={Items.NETHERITE_HELMET,Items.NETHERITE_CHESTPLATE,Items.NETHERITE_LEGGINGS,Items.NETHERITE_BOOTS};
            for(int i=0;i<4;i++)p.setItemSlot(slots[i],new ItemStack(armor[i]));
            boss=new DevourerEntity(DevourerMod.BOSS.get(),h.getLevel());boss.setNoAi(true);boss.setPos(h.absoluteVec(new Vec3(20,85,20)));h.getLevel().addFreshEntity(boss);
            h.runAfterDelay(8,this::armor);
        }
        void armor(){
            p.damageCooldownTime=0;float hp=p.getHealth();p.hurtServer(h.getLevel(),h.getLevel().damageSources().mobAttack(boss),100);float bossLoss=hp-p.getHealth();
            for(var slot:slots){h.assertTrue(p.getItemBySlot(slot).getDamageValue()==2,"Boss armor wear should be exactly two before Unbreaking");p.getItemBySlot(slot).setDamageValue(0);}
            var zombie=EntityTypes.ZOMBIE.create(h.getLevel(),EntitySpawnReason.COMMAND);
            p.damageCooldownTime=0;hp=p.getHealth();p.hurtServer(h.getLevel(),h.getLevel().damageSources().mobAttack(zombie),100);
            h.assertTrue(Math.abs(hp-p.getHealth()-bossLoss)<.01,"Armor wear cap changed actual health damage");
            for(var slot:slots)h.assertTrue(p.getItemBySlot(slot).getDamageValue()==25,"Unrelated mob armor wear was modified");
            System.out.println("WSDOG_EQUIPMENT armor_per_piece=2 normal_mob_per_piece=25 identical_health_damage="+bossLoss);
            if(ModList.get().isLoaded("wset"))next();else done();
        }
        void next(){
            if(shot==4){done();return;}
            boss.setHealth(boss.getMaxHealth());boss.damageCooldownTime=0;
            boss.setPos(h.absoluteVec(new Vec3(90,85,90)));for(var part:boss.segments())part.setPos(h.absoluteVec(new Vec3(110,85,110)));
            Entity target=shot==0?boss:shot==1||shot==3?boss.segments().getFirst():boss.segments().getLast();
            target.setYRot(0);target.setXRot(0);target.setPos(h.absoluteVec(new Vec3(20,85,20)));
            target.setBoundingBox(BossDimensions.bounds(target.position(),0,0,target==boss));
            var box=target.getBoundingBox();var origin=new Vec3(box.maxX+5,box.getCenter().y,shot==3?box.maxZ+3:box.getCenter().z);
            h.getLevel().getChunk(net.minecraft.core.BlockPos.containing(origin));h.getLevel().getChunk(target.blockPosition());
            var type=BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("wset:starlight_bolt"));
            var bolt=(Projectile)type.create(h.getLevel(),EntitySpawnReason.COMMAND);bolt.setOwner(p);bolt.setPos(origin);bolt.setDeltaMovement(-2,0,0);h.getLevel().addFreshEntity(bolt);
            h.runAfterDelay(9,()->{
                float loss=boss.getMaxHealth()-boss.getHealth(),expected=shot==1?4:shot==3?0:10;
                h.assertTrue(Math.abs(loss-expected)<.01,"WSET flight damage shot="+shot+" expected="+expected+" actual="+loss);
                System.out.println("WSDOG_EQUIPMENT bolt_case="+shot+" health_damage="+loss);bolt.discard();shot++;next();
            });
        }
        void done(){boss.discard();p.discard();h.succeed();}
    }
}
