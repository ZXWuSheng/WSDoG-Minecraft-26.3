package dev.silent.devourer.entity;

import dev.silent.devourer.BossDimensions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Independently tracked hitboxes/renderers sharing one authoritative living head. */
public final class DevourerSegment extends Entity {
    private static final EntityDataAccessor<Long> HIT_AT = SynchedEntityData.defineId(DevourerSegment.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> TAIL = SynchedEntityData.defineId(DevourerSegment.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(DevourerSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(DevourerSegment.class, EntityDataSerializers.INT);
    private DevourerEntity owner;

    public DevourerSegment(EntityType<? extends DevourerSegment> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }
    public void attach(DevourerEntity owner, boolean tail, int index) { this.owner = owner; entityData.set(TAIL, tail); entityData.set(OWNER, owner.getId()); entityData.set(INDEX, index); }
    public int index() { return entityData.get(INDEX); }
    @Override public void onAddedToLevel() { super.onAddedToLevel();dev.silent.devourer.combat.LargeHitboxes.add(this); }
    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel();dev.silent.devourer.combat.LargeHitboxes.remove(this); }
    @Override protected net.minecraft.world.entity.InterpolationHandler createInterpolationHandler() {
        return net.minecraft.world.entity.SteppedInterpolationHandler.create(this);
    }
    public DevourerEntity owner() {
        if (owner == null && level().getEntity(entityData.get(OWNER)) instanceof DevourerEntity head) owner = head;
        return owner;
    }
    public boolean isTail() { return entityData.get(TAIL); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(TAIL, false); builder.define(OWNER, -1); builder.define(INDEX, 0); builder.define(HIT_AT,-1000L); }
    public boolean hitFlash() { long age=level().getGameTime()-entityData.get(HIT_AT); return age>=0&&age<8; }
    @Override protected net.minecraft.world.phys.AABB makeBoundingBox(net.minecraft.world.phys.Vec3 position) {
        var head = owner();
        return BossDimensions.bounds(position, getYRot(), getXRot(), false, head != null && head.chargeTell() == 2);
    }
    @Override protected void readAdditionalSaveData(ValueInput input) { }
    @Override protected void addAdditionalSaveData(ValueOutput output) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPickable() { return !isRemoved() && (owner() == null || owner().isAlive()); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hit = owner != null && !owner.isRemoved() && owner.hurtPart(level, source, damage, isTail());
        if (hit) entityData.set(HIT_AT,level.getGameTime());
        if (hit) dev.silent.devourer.BossSounds.hit(this);
        return hit;
    }
    @Override public void tick() {
        super.tick();
        setBoundingBox(makeBoundingBox(position()));
        if (!level().isClientSide() && (owner == null || owner.isRemoved())) discard();
    }
}
