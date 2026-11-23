package dev.silent.devourer.entity;

import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.combat.DevourerDamage;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.*;

/** Bounded server hazards, also used for harmless portal/arrival/death visuals. */
public final class CosmicHazard extends Entity {
    public static final int FIREBALL = 0, PORTAL = 1, LASER = 2, BURST = 3;
    public static final int VORTEX=4,RIFT=5,SHOCKWAVE=6,CHARGE_RING=7,CRACK=8,UNLEASH=9,CHARGE_BURST=10,DEATH_PUFF=11;
    public static final int ARRIVAL_RIFT = 12, PHASE_BREAK = 13, CONTACT_SPARK = 14, DASH_BITE = 15;
    public static final int ARRIVAL_CLOSE_TICKS = 30, ARRIVAL_MAX_TICKS = 600;
    public static final int LASER_WARNING = 60, LASER_END = 120;
    public static final float LASER_LENGTH = 7, LASER_RADIUS = .24F;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WARNING = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INTAKE_AT = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEALED_AT = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PHASE_TWO_WAKE = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FAN_SHOT = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DX = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DY = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DZ = SynchedEntityData.defineId(CosmicHazard.class, EntityDataSerializers.FLOAT);
    private DevourerEntity owner;
    private int lifetime = 100;
    public CosmicHazard(EntityType<? extends CosmicHazard> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public static CosmicHazard spawn(DevourerEntity owner, int kind, Vec3 position, Vec3 direction, int lifetime) {
        return spawn(owner,kind,position,direction,lifetime,false);
    }
    static CosmicHazard spawn(DevourerEntity owner, int kind, Vec3 position, Vec3 direction, int lifetime, boolean fanShot) {
        var fx = new CosmicHazard(DevourerMod.HAZARD.get(), owner.level());
        fx.owner = owner; fx.lifetime = lifetime;
        fx.entityData.set(LIFE, lifetime);
        fx.entityData.set(KIND, kind);
        if (fanShot) fx.entityData.set(FAN_SHOT, true);
        if (kind == CHARGE_RING || kind == CHARGE_BURST || kind == DASH_BITE) fx.entityData.set(PHASE_TWO_WAKE, owner.phaseTwo());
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
    public boolean phaseTwoWake() { return entityData.get(PHASE_TWO_WAKE); }
    public boolean fanShot() { return entityData.get(FAN_SHOT); }
    public int intakeAt() { return entityData.get(INTAKE_AT); }
    public int sealedAt() { return entityData.get(SEALED_AT); }
    public void startIntake() { entityData.set(INTAKE_AT, age()); }
    public void sealVortex() { entityData.set(SEALED_AT, age()); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) {
        return switch (kind()) {
            case ARRIVAL_RIFT, VORTEX, CRACK, PHASE_BREAK -> distance < 320 * 320;
            case CHARGE_RING, CHARGE_BURST, DASH_BITE -> distance < 160 * 160;
            default -> super.shouldRenderAtSqrDistance(distance);
        };
    }
    public int warningTicks() { return entityData.get(WARNING); }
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
        b.define(INTAKE_AT, -1); b.define(SEALED_AT, -1);
        b.define(PHASE_TWO_WAKE, false);
        b.define(FAN_SHOT, false);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        int age = age() + 1; entityData.set(AGE, age);
        if (kind() == ARRIVAL_RIFT && owner != null && age > 2 && lifetime - age >= ARRIVAL_CLOSE_TICKS) {
            if (age == ARRIVAL_MAX_TICKS - ARRIVAL_CLOSE_TICKS || owner.phase() == DevourerEntity.Phase.TRANSITION || owner.tailHasEmerged()) {
                owner.finishEmerging();
                closeIn(ARRIVAL_CLOSE_TICKS);
            }
        }
        if (age >= lifetime || owner == null || owner.isRemoved() || (kind() < BURST && !owner.isAlive())) { discard(); return; }
        if (kind() == LASER && age == warningTicks() && getId() % 5 == 0)
            playSound(dev.silent.devourer.BossSounds.LASER_FIRE.get(), .45F, 1F);
        if (kind() == FIREBALL) {
            Vec3 motion = direction(); setDeltaMovement(motion);
            // The supplied reference uses large, straight, terrain-piercing cosmic fireballs.
            Vec3 from=position(), to=from.add(motion);
            record Hit(LivingEntity victim, double distance) {}
            var hits=new java.util.ArrayList<Hit>();
            for (LivingEntity victim : DevourerDamage.victims(server,new AABB(from,to).inflate(2.7))) {
                AABB target=victim.getBoundingBox().inflate(2.7);
                if (target.contains(from)) hits.add(new Hit(victim,0));
                else target.clip(from,to).ifPresent(hit -> hits.add(new Hit(victim,from.distanceToSqr(hit))));
            }
            hits.sort(java.util.Comparator.comparingDouble(Hit::distance).thenComparingInt(hit -> hit.victim().getId()));
            for (Hit hit : hits) {
                if (DevourerDamage.hurt(server, hit.victim(), damageSources().mobAttack(owner), owner.attackDamage(owner.stats().fireball()))) {
                    dev.silent.devourer.GodslayerBurn.apply(hit.victim(), owner.burnDamage());
                    Vec3 impact=hit.victim().getBoundingBox().getCenter();
                    owner.effect(BURST,impact,motion.normalize(),16);
                    discard(); return;
                }
            }
            owner.holdChunk(server, position().add(motion));
            setPos(position().add(motion));
        } else if (activeLaser()) {
            Vec3 previous = position();
            owner.holdChunk(server, previous.add(direction()));
            setPos(previous.add(direction()));
            Vec3 trailingEnd = previous.subtract(direction().normalize().scale(LASER_LENGTH));
            owner.laserContact(server, trailingEnd, position(), LASER_RADIUS, owner.attackDamage(owner.stats().laser()));
        }
    }
}
