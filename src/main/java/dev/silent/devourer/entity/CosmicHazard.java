package dev.silent.devourer.entity;

import dev.silent.devourer.DevourerMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.*;

/** Bounded server hazards, also used for harmless portal/arrival/death visuals. */
public final class CosmicHazard extends Entity {
    public static final int FIREBALL = 0, PORTAL = 1, LASER = 2, BURST = 3;
    public static final int VORTEX=4,RIFT=5,SHOCKWAVE=6,CHARGE_RING=7,CRACK=8,UNLEASH=9,CHARGE_BURST=10,DEATH_PUFF=11;
    public static final int DASH_TRACK=12, DASH_FADE_TICKS=6;
    public static final int LASER_WARNING = 60, LASER_END = 120;
    public static final float LASER_LENGTH = 7, LASER_RADIUS = .24F;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WARNING = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DX = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DY = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DZ = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.FLOAT);
    private DevourerEntity owner;
    private int lifetime = 100;
    public CosmicHazard(EntityType<? extends CosmicHazard> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public static CosmicHazard spawn(DevourerEntity owner, int kind, Vec3 position, Vec3 direction, int lifetime) {
        var fx = new CosmicHazard(DevourerMod.HAZARD.get(), owner.level());
        fx.owner = owner; fx.lifetime = lifetime;
        fx.entityData.set(LIFE, lifetime);
        fx.entityData.set(KIND, kind);
        fx.entityData.set(DX, (float)direction.x); fx.entityData.set(DY, (float)direction.y); fx.entityData.set(DZ, (float)direction.z);
        fx.setPos(position);
        if (owner.level() instanceof ServerLevel server) owner.holdChunk(server, position);
        owner.level().addFreshEntity(fx);
        return fx;
    }
    public int kind() { return entityData.get(KIND); }
    @Override protected net.minecraft.world.entity.InterpolationHandler createInterpolationHandler() {
        return net.minecraft.world.entity.SteppedInterpolationHandler.create(this);
    }
    public int age() { return entityData.get(AGE); }
    public int lifetime() { return entityData.get(LIFE); }
    public int warningTicks() { return entityData.get(WARNING); }
    public void dashWarning(int ticks) { entityData.set(WARNING,ticks); lifetime=ticks+DASH_FADE_TICKS+2;entityData.set(LIFE,lifetime); }
    public void releaseDash() { entityData.set(WARNING,age()); closeIn(DASH_FADE_TICKS); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) {
        return kind()==DASH_TRACK ? distance<512*512 : super.shouldRenderAtSqrDistance(distance);
    }
    public void closeIn(int ticks) { lifetime=age()+ticks;entityData.set(LIFE,lifetime); }
    public static CosmicHazard laser(DevourerEntity owner, Vec3 position, Vec3 motion, int warning) {
        var fx = spawn(owner, LASER, position, motion, warning + 60);
        fx.entityData.set(WARNING, warning);
        return fx;
    }
    public Vec3 direction() { return new Vec3(entityData.get(DX), entityData.get(DY), entityData.get(DZ)); }
    public boolean activeLaser() { return kind() == LASER && age() >= warningTicks() && age() < lifetime; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0); b.define(AGE, 0); b.define(LIFE, 100); b.define(WARNING, LASER_WARNING); b.define(DX, 0F); b.define(DY, 0F); b.define(DZ, 1F);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        int age = age() + 1; entityData.set(AGE, age);
        if (age >= lifetime || owner == null || owner.isRemoved() || ((kind() < BURST || kind()==DASH_TRACK) && !owner.isAlive())) { discard(); return; }
        if (kind() == LASER && age == warningTicks() && getId() % 5 == 0)
            playSound(dev.silent.devourer.BossSounds.LASER_FIRE.get(), .45F, 1F);
        if (kind() == FIREBALL) {
            Vec3 motion = direction(); setDeltaMovement(motion);
            // The supplied reference uses large, straight, terrain-piercing cosmic fireballs.
            for (var player : server.players()) {
                if (!player.isAlive() || player.isSpectator() || player.isCreative()) continue;
                AABB target = player.getBoundingBox().inflate(2.7);
                if (!target.contains(position()) && target.clip(position(), position().add(motion)).isEmpty()) continue;
                if (player.hurtServer(server, damageSources().mobAttack(owner), owner.attackDamage(dev.silent.devourer.BossConfig.FIREBALL_DAMAGE.get().floatValue()))) {
                    player.addEffect(new MobEffectInstance(DevourerMod.GODSLAYER_BURN, 100, 0));
                    server.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 8, .3, .3, .3, .02);
                    spawn(owner, BURST, position(), Vec3.ZERO, 20); discard(); return;
                }
            }
            owner.holdChunk(server, position().add(motion));
            setPos(position().add(motion));
        } else if (activeLaser()) {
            Vec3 previous = position();
            owner.holdChunk(server, previous.add(direction()));
            setPos(previous.add(direction()));
            Vec3 trailingEnd = previous.subtract(direction().normalize().scale(LASER_LENGTH));
            owner.laserContact(server, trailingEnd, position(), LASER_RADIUS, owner.attackDamage(dev.silent.devourer.BossConfig.LASER_DAMAGE.get().floatValue()));
        }
    }
}
