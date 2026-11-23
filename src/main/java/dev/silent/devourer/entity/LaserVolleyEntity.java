package dev.silent.devourer.entity;

import dev.silent.devourer.BossSounds;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.combat.DevourerDamage;
import dev.silent.devourer.combat.LaserPatterns.Beam;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import java.util.ArrayList;
import java.util.List;

/** A whole stationary laser pattern is one entity; beams share an authoritative timeline. */
public final class LaserVolleyEntity extends Entity implements IEntityWithComplexSpawn {
    public static final int FIRE_TICKS = 15, FADE_TICKS = 8, MAX_BEAMS = 2048;
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(LaserVolleyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DX = SynchedEntityData.defineId(LaserVolleyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DY = SynchedEntityData.defineId(LaserVolleyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DZ = SynchedEntityData.defineId(LaserVolleyEntity.class, EntityDataSerializers.FLOAT);
    private List<List<Beam>> groups = List.of(List.of());
    private List<Beam> union = List.of();
    private DevourerEntity owner;
    private int warning = 24, mode, ownerId = -1, targetId = -1, lockTick;
    private Vec3 muzzle = Vec3.ZERO;
    private AABB localDamageBounds;

    public LaserVolleyEntity(EntityType<? extends LaserVolleyEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public static LaserVolleyEntity spawn(DevourerEntity boss, Vec3 position, List<List<Beam>> groups,
                                          int warning, int mode, int targetId, int lockTick, Vec3 muzzle, Vec3 direction) {
        var volley = new LaserVolleyEntity(DevourerMod.VOLLEY.get(), boss.level());
        volley.owner = boss; volley.ownerId = boss.getId(); volley.groups = groups.stream().map(List::copyOf).toList();
        volley.union = volley.groups.stream().flatMap(List::stream).toList();
        volley.warning = warning; volley.mode = mode; volley.targetId = targetId; volley.lockTick = lockTick; volley.muzzle = muzzle;
        volley.direction(direction); volley.setPos(position);
        if (boss.level() instanceof ServerLevel level) boss.holdChunk(level, position);
        boss.level().addFreshEntity(volley); return volley;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(AGE, 0); b.define(DX, 0F); b.define(DY, 0F); b.define(DZ, 1F); }
    public int age() { return entityData.get(AGE); }
    public int warning() { return warning; }
    public int mode() { return mode; }
    public List<List<Beam>> groups() { return groups; }
    public List<Beam> allBeams() { return union; }
    public int start(int group) { return warning + group * (mode == 2 ? 9 : 19); }
    public int fireEnd() { return start(groups.size() - 1) + FIRE_TICKS; }
    public boolean firing(int group, float age) { return age > start(group) && age <= start(group) + FIRE_TICKS; }
    public Vec3 direction(Beam beam) { return beam.big() ? new Vec3(entityData.get(DX), entityData.get(DY), entityData.get(DZ)) : beam.direction(); }
    private void direction(Vec3 d) { entityData.set(DX, (float)d.x); entityData.set(DY, (float)d.y); entityData.set(DZ, (float)d.z); localDamageBounds=null; }
    private AABB damageBounds() {
        if (localDamageBounds==null) {
            for (Beam beam : union) {
                Vec3 tip=beam.origin().add(direction(beam).scale(beam.length()));
                AABB bounds=new AABB(beam.origin(),tip).inflate(.5+beam.radius());
                localDamageBounds=localDamageBounds==null ? bounds : localDamageBounds.minmax(bounds);
            }
        }
        return localDamageBounds==null ? getBoundingBox() : localDamageBounds.move(position());
    }
    @Override public void tick() {
        super.tick(); if (!(level() instanceof ServerLevel level)) return;
        if (owner == null || owner.isRemoved() || !owner.isAlive()) { discard(); return; }
        int age = age() + 1; entityData.set(AGE, age);
        if (age > fireEnd() + FADE_TICKS) { discard(); return; }
        if (targetId >= 0 && age < lockTick) {
            var target = level.getEntity(targetId);
            if (target != null) direction(target.getEyePosition().subtract(position().add(muzzle)).normalize());
        }
        int warningGroup = mode == 2 ? (age == 1 ? 0 : age == (int)(warning * .22F) + 1 ? 1 : age == (int)(warning * .44F) + 1 ? 2 : -1)
                : age == 1 ? 0 : mode == 1 && age == (int)(warning * .55F) + 1 ? 1 : -1;
        if (warningGroup >= 0) playSound(BossSounds.LASER_WARN.get(), 1.5F, 1 + warningGroup * .15F);
        List<LivingEntity> victims=null;
        for (int group = 0; group < groups.size(); group++) {
            if (!firing(group, age)) continue;
            if (victims==null) victims=DevourerDamage.victims(level,damageBounds());
            if (age == start(group) + 1) {
                playSound(BossSounds.LASER_FIRE.get(), 1.5F, 1);
                if (groups.get(group).stream().anyMatch(Beam::big)) playSound(BossSounds.LASER_BIG.get(), 1F, 1);
            }
            for (Beam beam : groups.get(group)) {
                Vec3 from = position().add(beam.origin()), to = from.add(direction(beam).scale(beam.length()));
                owner.laserContact(level,victims,from,to,.5+beam.radius(),owner.attackDamage(owner.stats().laser()*(beam.big()?1.75F:1)));
            }
        }
    }
    @Override public void writeSpawnData(RegistryFriendlyByteBuf b) {
        b.writeVarInt(ownerId); b.writeVarInt(warning); b.writeVarInt(mode); b.writeVarInt(groups.size());
        for (var group : groups) {
            b.writeVarInt(group.size());
            for (Beam beam : group) { vector(b, beam.origin()); vector(b, beam.direction()); b.writeFloat(beam.length()); b.writeFloat(beam.radius()); }
        }
    }
    @Override public void readSpawnData(RegistryFriendlyByteBuf b) {
        ownerId = b.readVarInt(); warning = b.readVarInt(); mode = b.readVarInt();
        int count = b.readVarInt(); if (count < 1 || count > 3) throw new IllegalArgumentException("Invalid volley group count");
        var result = new ArrayList<List<Beam>>(count);
        for (int i = 0; i < count; i++) {
            int size = b.readVarInt(); if (size < 0 || size > MAX_BEAMS) throw new IllegalArgumentException("Invalid beam count");
            var group = new ArrayList<Beam>(size);
            for (int j = 0; j < size; j++) group.add(new Beam(vector(b), vector(b), b.readFloat(), b.readFloat()));
            result.add(List.copyOf(group));
        }
        groups = List.copyOf(result); union = groups.stream().flatMap(List::stream).toList();
    }
    private static void vector(RegistryFriendlyByteBuf b, Vec3 v) { b.writeFloat((float)v.x); b.writeFloat((float)v.y); b.writeFloat((float)v.z); }
    private static Vec3 vector(RegistryFriendlyByteBuf b) { return new Vec3(b.readFloat(), b.readFloat(), b.readFloat()); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 512 * 512; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) { }
    @Override protected void addAdditionalSaveData(ValueOutput output) { }
}
