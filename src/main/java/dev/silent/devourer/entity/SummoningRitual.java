package dev.silent.devourer.entity;

import dev.silent.devourer.*;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** Server-timed 410 tick arrival. The boss does not exist until the sky opens. */
public final class SummoningRitual extends Entity {
    public static final int ARRIVAL=410;
    public static final Vec3 SKY_DIRECTION=new Vec3(Math.cos(1.9)*Math.cos(.72),Math.sin(.72),Math.sin(1.9)*Math.cos(.72));
    private static final EntityDataAccessor<Integer> AGE=SynchedEntityData.defineId(SummoningRitual.class,EntityDataSerializers.INT);
    private int absent;
    private boolean held;
    private BossDifficulty difficulty = BossDifficulty.NORMAL;
    private BossDifficulty.Stats stats = BossDifficulty.NORMAL.snapshot();
    public void configureDifficulty(BossDifficulty tier, BossDifficulty.Stats values) { difficulty = tier; stats = values; }
    public BossDifficulty difficulty() { return difficulty; }
    public SummoningRitual(EntityType<? extends SummoningRitual> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(AGE,0);}
    @Override protected void readAdditionalSaveData(ValueInput in){}
    @Override protected void addAdditionalSaveData(ValueOutput out){}
    @Override public boolean shouldBeSaved(){return false;}
    @Override public boolean hurtServer(ServerLevel level,net.minecraft.world.damagesource.DamageSource source,float amount){return false;}
    public int age(){return entityData.get(AGE);}
    public int crackStage(){int stage=0;for(int tick:new int[]{140,160,200,260,300})if(age()>=tick)stage++;return stage;}
    public static Vec3 arrivalPosition(Level level, Vec3 anchor) {
        double height = Math.min(90, Math.max(16, level.getMaxY() - 16 - anchor.y));
        return anchor.add(SKY_DIRECTION.scale(height / SKY_DIRECTION.y));
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 320 * 320; }
    public void prepare(){BossEvents.track(this);renew();}
    public void renew(){if(level() instanceof ServerLevel s){var c=ChunkPos.containing(blockPosition());s.getChunkSource().addTicketWithRadius(DevourerMod.BATTLE_TICKET.get(),c,2);if(!held){s.getChunk(c.x(),c.z());held=true;}}}
    public void release(){if(held&&level() instanceof ServerLevel s)s.getChunkSource().removeTicketWithRadius(DevourerMod.BATTLE_TICKET.get(),ChunkPos.containing(blockPosition()),2);held=false;}
    @Override public void tick(){
        super.tick();if(!(level() instanceof ServerLevel s))return;
        if(s.getDifficulty()==Difficulty.PEACEFUL){discard();return;}
        var player=s.players().stream().filter(p->p.isAlive()&&!p.isSpectator()&&p.distanceToSqr(this)<256*256)
                .min(java.util.Comparator.comparingDouble(p->p.distanceToSqr(this))).orElse(null);
        if(player==null){if(++absent>=BossConfig.ABANDON_TICKS.get())discard();return;}absent=0;
        int t=age()+1;entityData.set(AGE,t);
        if(t==110)playSound(BossSounds.RIFT_OPEN.get(),1,.7F);
        if(t==140||t==160||t==200||t==260||t==300)playSound(t==300?BossSounds.RIFT_BREAK.get():BossSounds.RIFT_CRACK.get(),2,1.15F-crackStage()*.08F);
        if(t==360)playSound(BossSounds.RIFT_OPEN.get(),2,.9F);
        if(t>=ARRIVAL){
            // Release this ticket before the new head can claim the same chunk.
            release();DevourerEntity.arriveFromRitual(s,player,position(),difficulty,stats);discard();
        }
    }
}
