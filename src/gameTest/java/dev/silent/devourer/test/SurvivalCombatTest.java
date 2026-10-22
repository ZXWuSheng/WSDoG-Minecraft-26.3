package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.nio.file.*;
import java.util.*;

/** Actual client survival run. Setup grants a fixed legal loadout; after the start only
 * normal movement keys, item-use and attack packets drive combat. Telemetry is read-only.
 * Not a human skill benchmark: aiming/path selection are automated and documented. */
@EventBusSubscriber(modid="devourer_tests",value=Dist.CLIENT)
public final class SurvivalCombatTest {
    private static int tick,readyTick,actionUntil,activeSlot=-1,lastSpecial=-700,lastStaff=-90,lastShot,closeAt,pendingSpecial,lastMelee=-200;
    private static boolean requested,ready,finished,started,usingSpecial;
    private static volatile String outcome="";
    private static UUID playerId;
    private static DevourerEntity serverBoss;
    private static long summonAt=-1,spawnAt=-1,deathAt=-1,stageTwoAt=-1,startedWall;
    private static float minimumHealth=100,damageTaken,damageDealt;
    private static int hits,shots,staffCasts,specialCasts,applesStart=16,lastApples=16,lastArrows=128,meleeHits;
    private static final String attempt=System.getProperty("devourer.qaAttempt","1");
    private static final StringBuilder samples=new StringBuilder("tick,seconds,player_hp,absorption,food,boss_hp,stage,phase,apples,arrows,x,y,z,mspt\n");
    private static final StringBuilder events=new StringBuilder("tick,target,source,direct_entity,hp_damage,health_left,raw_damage,armor,helmet_remaining,chest_remaining,legs_remaining,boots_remaining\n");
    private static Vec3 previousHead,observedVelocity=Vec3.ZERO;
    private static String lastPhase="";

    static void tick(Minecraft mc){
        if(mc.player==null||mc.getSingleplayerServer()==null||mc.isPaused())return;
        if(Files.exists(Path.of("survival-stop"))){
            if(ready&&!finished)mc.getSingleplayerServer().execute(()->finish(mc.getSingleplayerServer().getPlayerList().getPlayer(playerId),"operator_stopped"));
            release(mc);mc.stop();return;}
        tick++;
        if(!requested&&tick<80)return;
        if(!requested&&(mc.player.isDeadOrDying()||mc.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen)){
            mc.player.respawn();mc.gui.setScreen(null);actionUntil=tick+20;return;
        }
        if(!requested&&tick<actionUntil)return;
        if(!requested){
            requested=true;playerId=mc.player.getUUID();startedWall=System.nanoTime();
            mc.options.framerateLimit().set(90);mc.options.guiScale().set(2);mc.resizeGui();
            mc.options.autoJump().set(true);mc.options.toggleCrouch().set(false);mc.options.toggleSprint().set(false);
            mc.getSingleplayerServer().execute(()->{try{prepare(mc.getSingleplayerServer().getPlayerList().getPlayer(playerId));}catch(Exception e){e.printStackTrace();ready=true;outcome="setup_failed";}});
            return;
        }
        if(!ready)return;
        if(!started&&mc.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen){mc.gui.setScreen(null);return;}
        if(readyTick==0)readyTick=tick;
        if(!outcome.isEmpty()){
            release(mc);movement(mc,Vec3.ZERO,false);
            if(closeAt==0){capture(mc,"result-"+outcome);closeAt=tick+60;}
            if(tick>=closeAt)mc.stop();return;
        }
        int elapsed=tick-readyTick;
        if(elapsed<60)return;
        if(!started){
            movement(mc,Vec3.ZERO,false);
            if(elapsed==60){use(mc,7,false);actionUntil=tick+36;capture(mc,"loadout");}
            if(elapsed==100)release(mc);
            if(elapsed==120){select(mc,8);mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);started=true;capture(mc,"ritual");}
            return;
        }
        DevourerEntity boss=null;
        for(var e:mc.level.entitiesForRendering())if(e instanceof DevourerEntity b&&b.isAlive()){boss=b;break;}
        if(boss==null){release(mc);movement(mc,Vec3.ZERO,false);return;}
        String phase=boss.stage()+"-"+boss.phase();
        if(!phase.equals(lastPhase)){System.out.println("WSDOG_SURVIVAL_VIEW phase="+phase+" hp="+boss.getHealth());if(!phase.endsWith("ORBIT"))capture(mc,phase);lastPhase=phase;}
        var p=mc.player;
        Vec3 head=boss.getBoundingBox().getCenter();
        if(previousHead!=null){Vec3 delta=head.subtract(previousHead);if(delta.length()<12)observedVelocity=observedVelocity.scale(.5).add(delta.scale(.5));}
        previousHead=head;
        double dist=p.getEyePosition().distanceTo(head);
        // Strafe around a 28-block loop on a player-buildable open End arena.
        Vec3 radial=new Vec3(p.getX(),0,p.getZ());
        Vec3 desired=new Vec3(-radial.z,0,radial.x).normalize().add(radial.normalize().scale((28-radial.length())*.12)).normalize();
        if(boss.chargeTell()==1){Vec3 away=p.position().subtract(boss.position());desired=new Vec3(-away.z,0,away.x).normalize();}
        if(radial.length()>48)desired=radial.normalize().scale(-1);
        if(pendingSpecial>0){
            aim(p,head,dist,.75);movement(mc,desired,true);
            if(tick>=pendingSpecial){use(mc,0,true);actionUntil=tick+32;pendingSpecial=0;}
            return;
        }
        if(tick-lastMelee>=125&&p.getHealth()>45&&boss.phase()!=DevourerEntity.Phase.TRANSITION){
            Entity near=null;double closest=Double.MAX_VALUE;
            for(var part:mc.level.entitiesForRendering())if(part instanceof DevourerEntity||part instanceof DevourerSegment){
                double d=part.getBoundingBox().distanceToSqr(p.getEyePosition());if(d<36&&d<closest&&p.isWithinAttackRange(p.getInventory().getItem(2),part.getBoundingBox(),0)){near=part;closest=d;}
            }
            if(near!=null){
                release(mc);select(mc,2);Vec3 point=near.getBoundingBox().getCenter();Vec3 d=point.subtract(p.getEyePosition());
                p.setYRot(p.getYRot()+Mth.clamp(Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-d.x,d.z))-p.getYRot()),-18,18));
                p.setXRot((float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())));movement(mc,desired,false);
                if(Math.abs(Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-d.x,d.z))-p.getYRot()))<6&&p.getAttackStrengthScale(0)>.95){
                    net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());lastMelee=tick;meleeHits++;
                }
                return;
            }
        }
        if(tick<actionUntil&&p.isUsingItem()){
            aim(p,head,dist,activeSlot==0?4:2);movement(mc,desired,usingSpecial);mc.options.keyUse.setDown(true);return;
        }
        if(p.isUsingItem()){release(mc);lastShot=tick;}
        usingSpecial=false;
        // Finite supplies consumed through the real use-item path.
        int heal=-1;
        if(p.getHealth()<45&&p.getInventory().getItem(6).is(Items.POTION))heal=6;
        else if(p.getHealth()<72&&!p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)&&p.getInventory().getItem(5).is(Items.POTION))heal=5;
        else if(p.getHealth()<83&&!p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)&&!p.getInventory().getItem(4).isEmpty())heal=4;
        else if(p.getFoodData().getFoodLevel()<16&&!p.getInventory().getItem(3).isEmpty())heal=3;
        if(heal>=0){use(mc,heal,false);actionUntil=tick+36;movement(mc,desired,false);return;}
        aim(p,head,dist,4);movement(mc,desired,false);
        if(boss.phase()==DevourerEntity.Phase.TRANSITION)return;
        if(tick-lastSpecial>=620&&dist<90){
            usingSpecial=true;select(mc,0);movement(mc,desired,true);pendingSpecial=tick+2;lastSpecial=tick;specialCasts++;return;
        }
        if(dist<29&&tick-lastStaff>=14){
            aim(p,head,dist,2);use(mc,1,false);mc.options.keyUse.setDown(false);lastStaff=tick;staffCasts++;return;
        }
        if(tick-lastShot>=3&&!p.getInventory().getItem(0).isEmpty()){
            use(mc,0,false);actionUntil=tick+60;shots++;
        }
    }

    private static void prepare(ServerPlayer p){
        for(String id:new String[]{"wsee","wset","timeadventure","geckolib"})if(!ModList.get().isLoaded(id))throw new IllegalStateException("Missing combat mod "+id);
        var server=p.level().getServer();server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
        var end=server.getLevel(Level.END);
        for(var level:server.getAllLevels()){
            var stale=new ArrayList<Entity>();for(var e:level.getAllEntities())if(e instanceof DevourerEntity||e instanceof DevourerSegment||e instanceof CosmicHazard||e instanceof LaserVolleyEntity||e instanceof SummoningRitual)stale.add(e);stale.forEach(Entity::discard);
        }
        // An ordinary solid floor, no safe-zone mechanics or boss movement restrictions.
        for(int x=-64;x<=64;x++)for(int z=-64;z<=64;z++)end.setBlockAndUpdate(new BlockPos(x,112,z),Blocks.END_STONE.defaultBlockState());
        p.teleportTo(end,28,113,0,Set.of(),90,0,true);
        var dragons=new ArrayList<Entity>();for(var e:end.getAllEntities())if(e.getType()==EntityTypes.ENDER_DRAGON)dragons.add(e);dragons.forEach(e->e.kill(end));
        p.setGameMode(GameType.SURVIVAL);p.getAbilities().invulnerable=false;p.getAbilities().flying=false;p.getAbilities().mayfly=false;p.onUpdateAbilities();
        p.removeAllEffects();p.setAbsorptionAmount(0);p.getInventory().clearContent();
        try{
            var upgrades=Class.forName("com.ksqsnk.timeadventure.upgrade.AttributeUpgrades");
            var resetType=Class.forName(upgrades.getName()+"$ResetType");
            upgrades.getMethod("reset",ServerPlayer.class,resetType).invoke(null,p,resetType.getField("ALL").get(null));
            var type=Class.forName(upgrades.getName()+"$Type");var upgrade=upgrades.getMethod("upgrade",ServerPlayer.class,type);
            for(int i=0;i<40;i++)upgrade.invoke(null,p,type.getField("HEALTH").get(null));
            for(int i=0;i<20;i++)upgrade.invoke(null,p,type.getField("DEFENSE").get(null));
            for(int i=0;i<10;i++)upgrade.invoke(null,p,type.getField("ATTACK").get(null));
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        Item[] armor={Items.NETHERITE_BOOTS,Items.NETHERITE_LEGGINGS,Items.NETHERITE_CHESTPLATE,Items.NETHERITE_HELMET};
        EquipmentSlot[] slots={EquipmentSlot.FEET,EquipmentSlot.LEGS,EquipmentSlot.CHEST,EquipmentSlot.HEAD};
        for(int i=0;i<4;i++){var stack=new ItemStack(armor[i]);enchant(p,stack,"minecraft:protection",4);enchant(p,stack,"minecraft:unbreaking",3);if(i==2)enchant(p,stack,"wsee:holy_light",3);p.setItemSlot(slots[i],stack);}
        var bow=item("wset:wraith_bow");enchant(p,bow,"minecraft:power",5);enchant(p,bow,"minecraft:unbreaking",3);enchant(p,bow,"wsee:overcharge",3);enchant(p,bow,"wsee:tracking",3);
        var spear=new ItemStack(Items.NETHERITE_SPEAR);enchant(p,spear,"minecraft:sharpness",5);enchant(p,spear,"wsee:bleeding",3);
        p.getInventory().setItem(0,bow);p.getInventory().setItem(1,item("wset:starlight_staff"));p.getInventory().setItem(2,spear);
        p.getInventory().setItem(3,new ItemStack(Items.COOKED_BEEF,64));p.getInventory().setItem(4,new ItemStack(Items.GOLDEN_APPLE,16));
        p.getInventory().setItem(5,potion(Potions.STRONG_REGENERATION));p.getInventory().setItem(6,potion(Potions.STRONG_HEALING));p.getInventory().setItem(7,potion(Potions.LONG_SWIFTNESS));
        p.getInventory().setItem(8,DevourerMod.COSMIC_WORM.toStack());p.getInventory().setItem(9,new ItemStack(Items.ARROW,64));p.getInventory().setItem(10,new ItemStack(Items.ARROW,64));
        p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);p.getFoodData().setSaturation(5);p.inventoryMenu.broadcastChanges();
        if(p.getMaxHealth()!=100)throw new IllegalStateException("Unexpected loadout health "+p.getMaxHealth());
        System.out.println("WSDOG_SURVIVAL_SETUP attempt="+attempt+" health="+p.getMaxHealth()+" gameMode=survival boss_health="+BossConfig.HEALTH.get()+" apples=16 arrows=128 arena=129x129_end_stone normal=true");
        ready=true;
    }
    private static ItemStack item(String id){var value=BuiltInRegistries.ITEM.getValue(Identifier.parse(id));if(value==Items.AIR)throw new IllegalArgumentException(id);return new ItemStack(value);}
    private static ItemStack potion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> type){var s=new ItemStack(Items.POTION);s.set(DataComponents.POTION_CONTENTS,new PotionContents(type));return s;}
    private static void enchant(ServerPlayer p,ItemStack stack,String id,int n){stack.enchant(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT,Identifier.parse(id))),n);}
    private static void select(Minecraft mc,int slot){mc.player.getInventory().setSelectedSlot(slot);activeSlot=slot;}
    private static void use(Minecraft mc,int slot,boolean shift){select(mc,slot);mc.options.keyShift.setDown(shift);mc.player.setShiftKeyDown(shift);mc.options.keyUse.setDown(true);mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);}
    private static void release(Minecraft mc){mc.options.keyUse.setDown(false);if(mc.player.isUsingItem())mc.gameMode.releaseUsingItem(mc.player);mc.options.keyShift.setDown(false);}
    private static void aim(net.minecraft.client.player.LocalPlayer p,Vec3 head,double dist,double speed){
        Vec3 predicted=head.add(observedVelocity.scale(Math.min(14,dist/speed)));
        if(speed==4)predicted=predicted.add(0,.025*Math.pow(dist/speed,2),0);
        Vec3 delta=predicted.subtract(p.getEyePosition());
        float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z)),pitch=(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance()));
        p.setYRot(p.getYRot()+Mth.clamp(Mth.wrapDegrees(yaw-p.getYRot()),-12,12));p.setXRot(p.getXRot()+Mth.clamp(pitch-p.getXRot(),-10,10));
    }
    private static void movement(Minecraft mc,Vec3 world,boolean sneak){
        double yaw=Math.toRadians(mc.player.getYRot());Vec3 forward=new Vec3(-Math.sin(yaw),0,Math.cos(yaw)),left=new Vec3(Math.cos(yaw),0,Math.sin(yaw));
        double f=world.dot(forward),l=world.dot(left);
        mc.options.keyUp.setDown(f>.25);mc.options.keyDown.setDown(f<-.25);mc.options.keyLeft.setDown(l>.25);mc.options.keyRight.setDown(l<-.25);
        mc.options.keyJump.setDown(mc.player.horizontalCollision&&world.lengthSqr()>0);mc.options.keySprint.setDown(f>.5&&!sneak);mc.options.keyShift.setDown(sneak);
    }
    @SubscribeEvent public static void serverTick(ServerTickEvent.Post event){
        if(!Boolean.getBoolean("devourer.qaSurvival")||!ready||finished)return;
        var p=event.getServer().getPlayerList().getPlayer(playerId);if(p==null)return;var level=p.level();long now=level.getGameTime();
        if(summonAt<0){
            var stale=new ArrayList<Entity>();for(var e:level.getAllEntities())
                if(e.getType()==EntityTypes.ENDER_DRAGON||e instanceof ItemEntity||e instanceof net.minecraft.world.entity.projectile.Projectile)stale.add(e);
            for(var e:stale)if(e.getType()==EntityTypes.ENDER_DRAGON)e.kill(level);else e.discard();
        }
        if(summonAt<0)for(var e:level.getAllEntities())if(e instanceof SummoningRitual){
            if(p.getMaxHealth()!=100||p.getArmorValue()!=40){finish(p,"wrong_loadout");return;}
            summonAt=now;System.out.println("WSDOG_SURVIVAL ritual_started="+now+" armor="+p.getArmorValue()+" toughness="+p.getAttributeValue(Attributes.ARMOR_TOUGHNESS));}
        if(serverBoss==null)for(var e:level.getAllEntities())if(e instanceof DevourerEntity b){serverBoss=b;spawnAt=now;System.out.println("WSDOG_SURVIVAL boss_spawned="+now);}
        minimumHealth=Math.min(minimumHealth,p.getHealth());
        if(p.isAlive()){lastApples=count(p,Items.GOLDEN_APPLE);lastArrows=count(p,Items.ARROW);}
        if(serverBoss==null){if(summonAt<0&&tick-readyTick>1000)finish(p,"summon_failed");return;}
        if(serverBoss.stage()==2&&stageTwoAt<0){stageTwoAt=now;System.out.println("WSDOG_SURVIVAL phase_two seconds="+(now-spawnAt)/20.0);}
        if(now%20==0){
            String row=String.format(Locale.ROOT,"%d,%.1f,%.3f,%.3f,%d,%.3f,%d,%s,%d,%d,%.2f,%.2f,%.2f,%.2f%n",now,(now-spawnAt)/20.0,p.getHealth(),p.getAbsorptionAmount(),p.getFoodData().getFoodLevel(),serverBoss.getHealth(),serverBoss.stage(),serverBoss.phase(),count(p,Items.GOLDEN_APPLE),count(p,Items.ARROW),p.getX(),p.getY(),p.getZ(),event.getServer().getAverageTickTimeNanos()/1e6);samples.append(row);
            if(now%200==0)System.out.print("WSDOG_SURVIVAL_SAMPLE "+row);
        }
        if(!p.isAlive()){finish(p,"player_died");return;}
        if(serverBoss.isDeadOrDying()&&deathAt<0){deathAt=now;System.out.println("WSDOG_SURVIVAL boss_killed combat_seconds="+(now-spawnAt)/20.0);}
        if(deathAt>=0&&now-deathAt>=205){finish(p,"victory");return;}
        if(serverBoss.isRemoved()&&deathAt<0){finish(p,"boss_vanished");return;}
        if(now-spawnAt>24000)finish(p,"timeout_20min");
    }
    @SubscribeEvent public static void damage(LivingDamageEvent.Post event){
        if(!Boolean.getBoolean("devourer.qaSurvival")||!ready||finished)return;
        String target=event.getEntity() instanceof DevourerEntity?"boss":event.getEntity().getUUID().equals(playerId)?"player":null;if(target==null)return;
        if(target.equals("boss"))damageDealt+=event.getHealthDamage();else{damageTaken+=event.getHealthDamage();hits++;}
        var direct=event.getSource().getDirectEntity();events.append(event.getEntity().level().getGameTime()).append(',').append(target).append(',').append(event.getSource().getMsgId()).append(',').append(direct==null?"none":BuiltInRegistries.ENTITY_TYPE.getKey(direct.getType())).append(',').append(event.getHealthDamage()).append(',').append(event.getEntity().getHealth()).append(',').append(event.getOriginalDamage()).append(',').append(event.getEntity().getArmorValue());
        for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){var s=event.getEntity().getItemBySlot(slot);events.append(',').append(s.isEmpty()?0:s.getMaxDamage()-s.getDamageValue());}events.append('\n');
    }
    private static int count(ServerPlayer p,Item item){int n=0;for(int i=0;i<p.getInventory().getContainerSize();i++){var s=p.getInventory().getItem(i);if(s.is(item))n+=s.getCount();}return n;}
    private static void finish(ServerPlayer p,String result){
        finished=true;long now=p.level().getGameTime();
        String report=String.format(Locale.ROOT,"outcome=%s\nattempt=%s\ncombat_seconds=%.2f\nritual_to_result_seconds=%.2f\nwall_seconds=%.2f\nplayer_hp=%.3f\nminimum_hp=%.3f\nboss_hp=%.3f\nboss_max=%.3f\nphase_two_seconds=%.2f\nplayer_damage=%.3f\nboss_damage=%.3f\nplayer_hits=%d\napples_used=%d\narrows_used=%d\nbow_sessions=%d\nspecial_sessions=%d\nstaff_casts=%d\n",result,attempt,spawnAt<0?0:((deathAt<0?now:deathAt)-spawnAt)/20.0,summonAt<0?0:(now-summonAt)/20.0,(System.nanoTime()-startedWall)/1e9,p.getHealth(),minimumHealth,serverBoss==null?0:serverBoss.getHealth(),serverBoss==null?0:serverBoss.getMaxHealth(),stageTwoAt<0?-1:(stageTwoAt-spawnAt)/20.0,damageTaken,damageDealt,hits,applesStart-count(p,Items.GOLDEN_APPLE),128-count(p,Items.ARROW),shots,specialCasts,staffCasts);
        try{Path dir=Path.of("survival-results","attempt-"+attempt);Files.createDirectories(dir);Files.writeString(dir.resolve("summary.txt"),report);Files.writeString(dir.resolve("samples.csv"),samples);Files.writeString(dir.resolve("damage.csv"),events);}catch(Exception e){throw new IllegalStateException(e);}
        report+="actual_apples_used="+(applesStart-lastApples)+"\nactual_arrows_used="+(128-lastArrows)+"\nmelee_attacks="+meleeHits+"\n";
        try{Files.writeString(Path.of("survival-results","attempt-"+attempt,"summary.txt"),report);}catch(Exception e){throw new IllegalStateException(e);}
        System.out.println("WSDOG_SURVIVAL_RESULT\n"+report);outcome=result;
    }
    private static void capture(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,"survival-"+attempt+"-"+name+".png",mc.gameRenderer.mainRenderTarget(),1,m->{});}
}
