package dev.silent.devourer.entity;

import dev.silent.devourer.BossConfig;
import dev.silent.devourer.BossDifficulty;
import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.BossProgress;
import dev.silent.devourer.BossSounds;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.combat.BossTargeting;
import dev.silent.devourer.combat.DashRoute;
import dev.silent.devourer.combat.DevourerDamage;
import dev.silent.devourer.combat.ReferenceFight;
import dev.silent.devourer.math.DistanceTrail;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class DevourerEntity extends Monster {
    public enum Phase { ARRIVING, ORBIT, WINDUP, CHARGE, RECOVER, TRANSITION, PORTAL, LASERS, BARRAGE, CAGE, AGGRESSIVE, MAELSTROM }
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<BlockPos>> ARRIVAL_MOUTH = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    public static final double SEGMENT_SPACING = BossDimensions.SPACING;
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DIFFICULTY = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private BossDifficulty.Stats encounterStats = BossDifficulty.HARD.snapshot();
    private static final EntityDataAccessor<Integer> CHARGE_TELL = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRANSITION_STEP = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> COLLAPSE_MUSIC = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> QUOTE = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> QUOTE_SEQUENCE = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> QUOTE_AGE = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VORTEX_X = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VORTEX_Y = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VORTEX_Z = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.FLOAT);
    private final ServerBossEvent bossBar = new ServerBossEvent(getUUID(),
            Component.translatable("entity.wsdog.devourer"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final List<DevourerSegment> segments = new ArrayList<>();
    private final List<CosmicHazard> hazards = new ArrayList<>();
    private final List<LaserVolleyEntity> volleys = new ArrayList<>();
    private final ReferenceFight fight = new ReferenceFight(this);
    private final DistanceTrail trail = new DistanceTrail(SEGMENT_SPACING * 52);
    private final java.util.Set<ChunkPos> battleChunks = new java.util.HashSet<>();
    private int phaseTicks;
    private int absentTicks;
    private boolean initialized;
    private int attackCycle;
    private int contactGrace;
    private Vec3 portalExit = Vec3.ZERO;
    private Vec3 arenaCenter;
    private final java.util.Set<UUID> contributors = new java.util.HashSet<>();
    private float partDamageMultiplier = 1;
    private final BossTargeting targeting = new BossTargeting();
    private final java.util.Set<java.util.UUID> combatants=new java.util.HashSet<>();
    private Player combatTarget;
    private int absenceLimit;
    public Player battleTarget(){return combatTarget;}
    public DashRoute committedDash() { return fight.committedDash(); }
    private boolean deathEffectsHandled;
    private static final EntityDataAccessor<Long> HEAD_HIT_AT = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> DASH_BITE_AT = SynchedEntityData.defineId(DevourerEntity.class, EntityDataSerializers.LONG);
    private float jawAngle = 5, previousJawAngle = 5;
    private int visualWindupTicks;
    private float dashLight, previousDashLight;
    private Vec3 velocity = new Vec3(0, 0, 0.3);
    private Vec3 chargeDirection = new Vec3(0, 0, 1);

    public DevourerEntity(EntityType<? extends DevourerEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setPersistenceRequired();
        xpReward = 100;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1000)
                .add(Attributes.FOLLOW_RANGE, 128).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_DAMAGE, 16);
    }

    @Override public void onAddedToLevel() { super.onAddedToLevel();dev.silent.devourer.combat.LargeHitboxes.add(this); }
    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel();dev.silent.devourer.combat.LargeHitboxes.remove(this); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, Phase.ARRIVING.ordinal());
        builder.define(ARRIVAL_MOUTH, Optional.empty());
        builder.define(STAGE, 1);
        builder.define(DIFFICULTY, BossDifficulty.HARD.ordinal());
        builder.define(CHARGE_TELL, 0); builder.define(TRANSITION_STEP, 0); builder.define(COLLAPSE_MUSIC, false);
        builder.define(VORTEX_X, 0F); builder.define(VORTEX_Y, 0F); builder.define(VORTEX_Z, 0F);
        builder.define(QUOTE, 0); builder.define(QUOTE_SEQUENCE, 0);builder.define(QUOTE_AGE,200);
        builder.define(HEAD_HIT_AT,-1000L);
        builder.define(DASH_BITE_AT,-1000L);
    }

    public Phase phase() { return Phase.values()[entityData.get(PHASE)]; }
    public boolean hitFlash() { long age=level().getGameTime()-entityData.get(HEAD_HIT_AT); return age>=0&&age<8; }
    @Override protected AABB makeBoundingBox(Vec3 position) {
        return BossDimensions.bounds(position, getYRot(), getXRot(), true, chargeTell() == 2);
    }
    public int stage() { return entityData.get(STAGE); }
    public int phaseTicks() { return phaseTicks; }
    public List<CosmicHazard> hazards() { return List.copyOf(hazards); }
    public float battleHealth() { return getHealth(); }
    public float battleMaxHealth() { return getMaxHealth(); }
    public float currentPartDamageMultiplier() { return partDamageMultiplier; }
    public BossDifficulty difficulty() { return BossDifficulty.byId(entityData.get(DIFFICULTY)); }
    public BossDifficulty.Stats stats() { return encounterStats; }
    public void configureDifficulty(BossDifficulty tier, BossDifficulty.Stats stats) {
        if (initialized) throw new IllegalStateException("An active encounter cannot change difficulty");
        entityData.set(DIFFICULTY, tier.ordinal()); encounterStats = stats;
    }
    public float attackDamage(float base) { return base * (phaseTwo() ? difficulty().phaseTwoDamageMultiplier() : 1); }
    public float burnDamage() { return stats().burn() * (phaseTwo() ? difficulty().phaseTwoBurnMultiplier() : 1); }
    public boolean phaseTwo() { return stage() > 1; }
    public int musicStage() { return entityData.get(COLLAPSE_MUSIC) || phaseTwo() ? 2 : 1; }
    public int quote() { return entityData.get(QUOTE); }
    public int quoteSequence() { return entityData.get(QUOTE_SEQUENCE); }
    public int quoteAge() { return entityData.get(QUOTE_AGE); }
    public void announce(int quote) { entityData.set(QUOTE,quote); entityData.set(QUOTE_SEQUENCE,quoteSequence()+1);entityData.set(QUOTE_AGE,0); }
    public void collapseMusic() { entityData.set(COLLAPSE_MUSIC, true); }
    public void enterPhaseTwo() { entityData.set(STAGE, getHealth()/getMaxHealth() <= .3F ? 3 : 2); contactGrace=70; }
    public void combatPhase(Phase phase) { switchPhase(phase); }
    public void combatTicks(int ticks) { phaseTicks=ticks; }
    public int chargeTell() { return entityData.get(CHARGE_TELL); }
    public void chargeTell(int tell) { entityData.set(CHARGE_TELL,tell); }
    public int transitionStep() { return entityData.get(TRANSITION_STEP); }
    public void transitionStep(int value) { entityData.set(TRANSITION_STEP,value); }
    public boolean behindArrivalMouth(Vec3 part) {
        var mouth = entityData.get(ARRIVAL_MOUTH);
        return mouth.isPresent() && part.subtract(Vec3.atCenterOf(mouth.get())).dot(SummoningRitual.SKY_DIRECTION) > 2;
    }
    void finishEmerging() { entityData.set(ARRIVAL_MOUTH, Optional.empty()); }
    boolean tailHasEmerged() { return !segments.isEmpty() && !behindArrivalMouth(segments.getLast().position()); }
    public Vec3 transitionCenter() { return new Vec3(entityData.get(VORTEX_X),entityData.get(VORTEX_Y),entityData.get(VORTEX_Z)); }
    public void transitionCenter(Vec3 pos) { entityData.set(VORTEX_X,(float)pos.x);entityData.set(VORTEX_Y,(float)pos.y);entityData.set(VORTEX_Z,(float)pos.z); }
    public Vec3 motion() { return velocity; }
    public void motion(Vec3 value) { velocity=value;setDeltaMovement(value); }
    public List<LaserVolleyEntity> volleys() { return List.copyOf(volleys); }
    public void trackVolley(LaserVolleyEntity volley) { volleys.add(volley); }
    public CosmicHazard effect(int kind,Vec3 pos,Vec3 direction,int life) { var fx=CosmicHazard.spawn(this,kind,pos,direction,life);hazards.add(fx);return fx; }
    public void fireball(Vec3 pos,Vec3 direction) {
        fireball(pos,direction,false);
    }
    public void fireball(Vec3 pos,Vec3 direction,boolean fanShot) {
        var active=hazards.stream().filter(h->h.kind()==CosmicHazard.FIREBALL&&!h.isRemoved()).toList();
        if(active.size()>=48)active.getFirst().discard();
        hazards.add(CosmicHazard.spawn(this,CosmicHazard.FIREBALL,pos,direction,140,fanShot));
    }
    public void emerge(Vec3 exit,Vec3 direction) {
        if(level() instanceof ServerLevel server)holdChunk(server,exit);
        setPos(exit);motion(direction);trail.clear();trail.add(point(exit));
        for(var segment:segments){segment.setPos(exit);faceMovement(segment,direction);}
        contactGrace=5;
    }
    public List<DevourerSegment> segments() { return List.copyOf(segments); }
    public int heldChunkCount() { return battleChunks.size(); }
    public float jawOpening(float partialTick) { return Mth.lerp(partialTick, previousJawAngle, jawAngle); }
    public float dashLight(float partialTick) { return Mth.lerp(partialTick, previousDashLight, dashLight); }
    public void dashBite(Vec3 mouth, Vec3 direction) {
        entityData.set(DASH_BITE_AT, level().getGameTime());
        effect(CosmicHazard.DASH_BITE, mouth, direction, 24);
    }
    public float windupProgress(float partialTick) { return Mth.clamp((visualWindupTicks+partialTick)/ReferenceFight.DASH_WINDUP_TICKS,0,1); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public void travel(Vec3 input) { }
    @Override public void checkDespawn() { }

    public static String trySummon(ServerLevel level, Player player) {
        return trySummon(level, player, BossDifficulty.NORMAL, BossDifficulty.NORMAL.snapshot());
    }
    public static String trySummon(ServerLevel level, Player player, BossDifficulty tier, BossDifficulty.Stats stats) {
        return summon(level, player, true, tier, stats);
    }
    /** Bypasses only the ritual for automated combat fixtures. */
    public static String trySummonImmediately(ServerLevel level, Player player) {
        return summon(level,player,false,BossDifficulty.HARD,BossDifficulty.HARD.snapshot());
    }
    public static String summonError(ServerLevel level, Player player) {
        if (player.level() != level) return "message.wsdog.invalid_player";
        if (player.isSpectator() || !player.isAlive()) return "message.wsdog.invalid_player";
        if (level.getDifficulty() == Difficulty.PEACEFUL) return "message.wsdog.peaceful";
        if (level.dimension() != Level.END) return "message.wsdog.dimension";
        if (BossConfig.REQUIRE_OPEN_SKY.get() && !level.canSeeSky(player.blockPosition().above(2))) return "message.wsdog.open_sky";
        double margin = 40 + (BossConfig.BODY_SEGMENTS.get() + 1) * SEGMENT_SPACING;
        for (int x : new int[] {-1, 1}) for (int z : new int[] {-1, 1}) {
            if (!level.getWorldBorder().isWithinBounds(BlockPos.containing(player.position().add(x * margin, 0, z * margin))))
                return "message.wsdog.border";
        }
        if (dev.silent.devourer.BossEvents.hasEncounter(level)) return "message.wsdog.already_present";
        for (Entity entity : level.getAllEntities()) {
            if ((entity instanceof DevourerEntity || entity instanceof SummoningRitual) && !entity.isRemoved()) return "message.wsdog.already_present";
        }
        return null;
    }
    private static String summon(ServerLevel level, Player player, boolean ritual, BossDifficulty tier, BossDifficulty.Stats stats) {
        String error = summonError(level, player);
        if (error != null) return error;
        if(ritual) {
            var effect=new SummoningRitual(DevourerMod.RITUAL.get(),level);
            effect.configureDifficulty(tier, stats);
            effect.setPos(player.position());
            if(!level.addFreshEntity(effect))return "message.wsdog.spawn_failed";
            effect.prepare();
            if(player instanceof ServerPlayer p)BossProgress.award(p,"summon");
            return null;
        }
        Vec3 direction = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z).normalize();
        if (direction.lengthSqr() < 0.1) direction = new Vec3(0, 0, 1);
        Vec3 position = player.position().add(direction.scale(32)).add(0, 14, 0);
        position = new Vec3(position.x, Mth.clamp(position.y, level.getMinY() + 8, level.getMaxY() - 8), position.z);
        if (!level.getWorldBorder().isWithinBounds(BlockPos.containing(position))) return "message.wsdog.border";
        DevourerEntity boss = new DevourerEntity(DevourerMod.BOSS.get(), level);
        boss.configureDifficulty(tier, stats);
        boss.setPos(position);
        boss.arenaCenter = player.position();
        boss.velocity = direction.scale(-0.3);
        faceMovement(boss, boss.velocity);
        boss.setTarget(player);
        boss.holdChunk(level,position);
        if (!level.addFreshEntity(boss)) return "message.wsdog.spawn_failed";
        dev.silent.devourer.BossEvents.track(boss);
        if (player instanceof ServerPlayer serverPlayer) BossProgress.award(serverPlayer, "summon");
        boss.playSound(BossSounds.SPAWN.get(), 2, 1F);
        return null;
    }
    public static void arriveFromRitual(ServerLevel level, Player player, Vec3 anchor, BossDifficulty tier, BossDifficulty.Stats stats) {
        Vec3 spawn = SummoningRitual.arrivalPosition(level, anchor);
        DevourerEntity head=new DevourerEntity(DevourerMod.BOSS.get(),level);
        head.configureDifficulty(tier, stats);
        head.entityData.set(ARRIVAL_MOUTH, Optional.of(BlockPos.containing(spawn)));
        head.setPos(spawn);head.arenaCenter=player.position();head.motion(anchor.subtract(spawn).normalize().scale(.65));
        faceMovement(head,head.motion());head.setTarget(player);
        if (level.addFreshEntity(head)) {
            head.effect(CosmicHazard.ARRIVAL_RIFT, spawn, SummoningRitual.SKY_DIRECTION, CosmicHazard.ARRIVAL_MAX_TICKS);
            head.announce(1);
            head.playSound(BossSounds.SPAWN.get(), 2, 1);
        }
    }

    @Override public void tick() {
        super.tick();
        setBoundingBox(makeBoundingBox(position()));
        previousJawAngle = jawAngle;
        float targetJaw = chargeTell() == 2 ? 40 : chargeTell() == 1 ? 27 : switch (phase()) {
            case WINDUP, PORTAL, TRANSITION -> 27;
            case CHARGE -> 40;
            default -> 5 + (float)Math.sin(tickCount * .12) * 3;
        };
        long biteAge = level().getGameTime() - entityData.get(DASH_BITE_AT);
        boolean biting = biteAge >= 0 && biteAge < 5;
        jawAngle += ((biting ? -12F : targetJaw) - jawAngle) * (biting ? .67F : .3F);
        if (!(level() instanceof ServerLevel server)) {
            visualWindupTicks=chargeTell()==1 ? Math.min(ReferenceFight.DASH_WINDUP_TICKS,visualWindupTicks+1) : 0;
            previousDashLight = dashLight;
            dashLight = chargeTell() == 2 ? Math.min(1, dashLight + .6F) : Math.max(0, dashLight - .10F);
            return;
        }
        if(quoteAge()<200)entityData.set(QUOTE_AGE,quoteAge()+1);
        if (!isAlive()) { bossBar.setProgress(0); return; }
        if (server.getDifficulty() == Difficulty.PEACEFUL) { discard(); return; }
        if (!initialized) initialize(server);
        if (contactGrace > 0) contactGrace--;
        hazards.removeIf(Entity::isRemoved);
        volleys.removeIf(Entity::isRemoved);
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        bossBar.setName(getDisplayName());
        if (isNoAi()) return;
        boolean routeLocked = committedDash() != null;
        Player target = targeting.select(server, position(), tickCount, routeLocked);
        if (target != combatTarget) {
            if (combatTarget != null) fight.cancelDash();
            combatTarget = target;
            if (target != null) combatants.add(target.getUUID());
        }
        Player nativeTarget = target != null && target.isCreative() ? null : target;
        if (getTargetUnchecked() != nativeTarget) setTarget(nativeTarget);
        if (target == null) {
            if (absentTicks == 0) {
                fight.cancelDash();
                clearHazards();
                absenceLimit = BossConfig.ABANDON_TICKS.get();
            }
            int returnLimit = BossConfig.DIMENSION_RETURN_TICKS.get();
            if (absenceLimit < returnLimit && combatants.stream().map(server.getServer().getPlayerList()::getPlayer)
                    .anyMatch(p -> p != null && p.isAlive() && p.level() != server)) absenceLimit = returnLimit;
            if (++absentTicks >= absenceLimit) { discard(); return; }
            // Slow orbit around the encounter, without contact damage or a climb to the ceiling.
            Vec3 waiting=arenaCenter.add(Math.cos(tickCount*.015)*28,20,Math.sin(tickCount*.015)*28);
            approach(clampBattlePosition(waiting),.25,.04);
        } else {
            if(absentTicks>0){contactGrace=Math.max(contactGrace,40);fight.resetForRetarget();}
            absentTicks = 0;
            arenaCenter=target.position();
            if (distanceToSqr(target) > BossTargeting.RIFT_DISTANCE_SQR && committedDash() == null) relocateToTarget(server,target);
            if (stage()==2 && getHealth()/getMaxHealth()<=.3F) {entityData.set(STAGE,3);announce(4);}
            fight.tick(target);
        }
        Vec3 previous = position();
        Vec3 next = previous.add(velocity);
        if (next.y < server.getMinY() + 4 || next.y > server.getMaxY() - 4
                || !server.getWorldBorder().isWithinBounds(BlockPos.containing(next))) {
            // Do not reset TRANSITION when clipping a world boundary: doing so
            // restarts the entire transition every tick at high altitudes.
            next = clampBattlePosition(next);
            velocity=next.subtract(previous);
        }
        // A fast dash can enter an intermediate chunk between periodic look-ahead samples.
        // Hold the destination before moving so the head cannot stop ticking there.
        holdChunk(server, next);
        setPos(next);
        setDeltaMovement(velocity);
        faceMovement(this, phase() == Phase.WINDUP ? chargeDirection : velocity);
        trail.add(point(next));
        updateSegments(server);
        if (isRemoved()) return;
        if (canContact()) {
            sweptContact(server, previous, next, BossDimensions.HEAD_CONTACT, BossDimensions.HEAD_CONTACT, attackDamage(stats().head()));
        }
    }
    private void relocateToTarget(ServerLevel server,Player target) {
        clearHazards();fight.resetForRetarget();
        Vec3 away=new Vec3(getX()-target.getX(),0,getZ()-target.getZ()).normalize();
        if(away.lengthSqr()<.1)away=new Vec3(0,0,1);
        Vec3 exit=clampBattlePosition(target.position().add(away.scale(96)).add(0,24,0));
        effect(CosmicHazard.PORTAL,position(),motion().normalize(),50);
        Vec3 heading=target.getEyePosition().subtract(exit).normalize();
        emerge(exit,heading.scale(.25));
        effect(CosmicHazard.PORTAL,exit,heading,60);
        contactGrace=60;
        playSound(BossSounds.RIFT_OPEN.get(),2,1);
        refreshBattleChunks(server);
    }

    private void initialize(ServerLevel level) {
        dev.silent.devourer.BossEvents.track(this);
        initialized = true;
        if (arenaCenter == null) arenaCenter = position();
        float healthFraction = getHealth() / getMaxHealth();
        long countPlayers = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(arenaCenter) < 96 * 96).count();
        double scale = 1 + .6 * (Math.min(4, Math.max(1, countPlayers)) - 1);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats().health()*scale);
        setHealth(getMaxHealth() * healthFraction);
        int count = BossConfig.BODY_SEGMENTS.get() + 1;
        holdChunk(level, position());
        Vec3 backward = velocity.normalize().scale(-1);
        for (int i = count + 2; i >= 0; i--) trail.add(point(position().add(backward.scale(i * SEGMENT_SPACING))));
        for (int i = 0; i < count; i++) {
            DevourerSegment segment = new DevourerSegment(DevourerMod.SEGMENT.get(), level);
            segment.attach(this, i == count - 1, i);
            Vec3 pos = vector(trail.sample((i + 1) * SEGMENT_SPACING));
            holdChunk(level, pos);
            segment.setPos(pos);
            faceMovement(segment, velocity);
            if (level.addFreshEntity(segment)) segments.add(segment);
        }
    }

    private void resetTrail() {
        trail.clear();
        Vec3 backward = chargeDirection.normalize().scale(-1);
        for (int i = segments.size() + 2; i >= 0; i--) trail.add(point(position().add(backward.scale(i * SEGMENT_SPACING))));
        for (int i = 0; i < segments.size(); i++) {
            var segment = segments.get(i);
            Vec3 pos = vector(trail.sample((i + 1) * SEGMENT_SPACING));
            if (level() instanceof ServerLevel server) holdChunk(server, pos);
            segment.setPos(pos);
            faceMovement(segment, chargeDirection);
        }
    }
    private boolean canContact() {
        return absentTicks==0 && contactGrace == 0 && chargeTell()!=1 && phase()!=Phase.ARRIVING && phase()!=Phase.TRANSITION;
    }
    public Vec3 clampBattlePosition(Vec3 point) {
        var border=level().getWorldBorder();
        return new Vec3(Mth.clamp(point.x,border.getMinX()+12,border.getMaxX()-12),
                Mth.clamp(point.y,level().getMinY()+12,level().getMaxY()-16),
                Mth.clamp(point.z,border.getMinZ()+12,border.getMaxZ()-12));
    }

    private void switchPhase(Phase phase) {
        fight.cancelDash();
        entityData.set(PHASE, phase.ordinal()); phaseTicks = 0;
        if (phase == Phase.RECOVER && velocity.length() > .65) velocity = velocity.normalize().scale(.65);
        bossBar.setColor(phase == Phase.WINDUP ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.PURPLE);
    }
    private void approach(Vec3 destination, double speed, double turning) {
        Vec3 desired = destination.subtract(position()).normalize().scale(speed);
        velocity = velocity.add(desired.subtract(velocity).scale(turning));
    }
    private void updateSegments(ServerLevel level) {
        for (int i = 0; i < segments.size(); i++) {
            DevourerSegment segment = segments.get(i);
            if (segment.isRemoved()) { discard(); return; }
            Vec3 previous = segment.position();
            Vec3 position = vector(trail.sample((i + 1) * SEGMENT_SPACING));
            Vec3 ahead = vector(trail.sample((i + 1) * SEGMENT_SPACING - 0.5));
            segment.setPos(position);
            segment.setDeltaMovement(Vec3.ZERO);
            faceMovement(segment, ahead.subtract(position));
            if (canContact())
                sweptContact(level, previous, position, BossDimensions.BODY_CONTACT, BossDimensions.BODY_CONTACT, attackDamage(stats().body()));
        }
    }
    private void contact(ServerLevel level, AABB bounds, float damage) {
        if (damage <= 0) return;
        for (LivingEntity victim : DevourerDamage.victims(level,bounds)) {
            if (bounds.intersects(victim.getBoundingBox()))
                DevourerDamage.hurt(level, victim, damageSources().mobAttack(this), damage);
        }
    }
    public void hazardContact(ServerLevel level, AABB bounds, float damage) { contact(level, bounds, damage); }
    private void sweptContact(ServerLevel level, Vec3 from, Vec3 to, double width, double height, float damage) {
        if (damage <= 0) return;
        AABB sweep = new AABB(from,to).inflate(width/2,0,width/2).expandTowards(0,height,0);
        for (LivingEntity victim : DevourerDamage.victims(level,sweep)) {
            AABB box = victim.getBoundingBox();
            AABB expanded = new AABB(box.minX - width / 2, box.minY - height, box.minZ - width / 2,
                    box.maxX + width / 2, box.maxY, box.maxZ + width / 2);
            if (!expanded.contains(from) && expanded.clip(from, to).isEmpty()) continue;
            if (DevourerDamage.hurt(level, victim, damageSources().mobAttack(this), damage))
                effect(CosmicHazard.CONTACT_SPARK,victim.getBoundingBox().getCenter(),to.subtract(from).normalize(),9);
        }
    }
    public void laserContact(ServerLevel level, Vec3 from, Vec3 to, double radius, float damage) {
        laserContact(level,DevourerDamage.victims(level,new AABB(from,to).inflate(radius)),from,to,radius,damage);
    }
    void laserContact(ServerLevel level, List<LivingEntity> victims, Vec3 from, Vec3 to, double radius, float damage) {
        for (LivingEntity victim : victims) {
            AABB target = victim.getBoundingBox().inflate(radius);
            if (!target.contains(from) && target.clip(from, to).isEmpty()) continue;
            DevourerDamage.hurt(level, victim, damageSources().mobAttack(this), damage);
        }
    }
    public boolean hurtPart(ServerLevel level, DamageSource source, float damage, boolean tail) {
        return isAlive() && hurtWithPart(level,source,damage,tail?1:stats().bodyTaken(),true);
    }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return hurtWithPart(level,source,damage,1,false);
    }
    private boolean hurtWithPart(ServerLevel level, DamageSource source, float damage, float multiplier, boolean fromPart) {
        if(phase()==Phase.TRANSITION)return false;
        float previous=partDamageMultiplier;
        final boolean hit;
        partDamageMultiplier=multiplier;
        // Apply after other mods normalize incoming damage, but before vanilla's
        // shared cooldown. Nested damage restores the surrounding part context.
        try { hit=super.hurtServer(level,source,damage); }
        finally { partDamageMultiplier=previous; }
        if (hit && !fromPart) {
            entityData.set(HEAD_HIT_AT,level.getGameTime());
            BossSounds.hit(this);
        }
        if (hit && source.getEntity() instanceof ServerPlayer player) {
            contributors.add(player.getUUID());
            fight.evadeAfterHit(player);
        }
        return hit;
    }
    @Override public void die(DamageSource source) {
        super.die(source);
        if (isDeadOrDying() && !deathEffectsHandled) {
            deathEffectsHandled = true;
            // The lethal attacker is added here because LivingEntity calls die inside hurtServer.
            if (source.getEntity() instanceof ServerPlayer killer) contributors.add(killer.getUUID());
            if (level() instanceof ServerLevel server) for (ServerPlayer player : server.players()) {
                if (contributors.contains(player.getUUID()) && player.isAlive() && player.distanceToSqr(arenaCenter) < 160 * 160) {
                    BossProgress.award(player, "defeat");
                    if (contributors.size() >= 2) BossProgress.award(player, "team_defeat");
                }
            }
            clearHazards(); bossBar.removeAllPlayers();
            playSound(BossSounds.DEATH.get(), 2, 1F);
        }
    }
    @Override protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel server)) return;
        if(deathTime<172) {
            double speed=Math.max(.05,velocity.length()*.95);velocity=velocity.normalize().scale(speed);
            Vec3 next=position().add(velocity);holdChunk(server,next);setPos(next);faceMovement(this,velocity);trail.add(point(next));
            for(int i=0;i<segments.size();i++)if(!segments.get(i).isRemoved()) {
                var part=segments.get(i);Vec3 pos=vector(trail.sample((i+1)*SEGMENT_SPACING));part.setPos(pos);
                faceMovement(part,vector(trail.sample((i+1)*SEGMENT_SPACING-.5)).subtract(pos));
            }
        }
        int targetRemoved=(int)(segments.size()*Math.pow(Math.min(1,deathTime/168.0),2.2));
        var alive=segments.stream().filter(p->!p.isRemoved()).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        int removed=segments.size()-alive.size();
        for(int budget=0;removed<targetRemoved&&!alive.isEmpty()&&budget<5;budget++,removed++) {
            var segment=alive.remove(random.nextInt(alive.size()));
            effect(CosmicHazard.DEATH_PUFF,segment.position(),Vec3.ZERO,35);
            segment.playSound(BossSounds.SEGMENT_BREAK.get(),.6F,.8F+random.nextFloat()*.4F);segment.discard();
        }
        if(deathTime==182) {effect(CosmicHazard.UNLEASH,position(),Vec3.ZERO,18);playSound(BossSounds.DEATH_IMPACT.get(),2,1);}
        if (deathTime >= 200) {
            clearSegments(); remove(Entity.RemovalReason.KILLED);
        }
    }
    @Override protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        spawnAtLocation(level, DevourerMod.TROPHY.get());
    }
    public void clearSegments() {
        clearHazards();
        for (DevourerSegment segment : segments) if (!segment.isRemoved()) segment.discard();
        segments.clear();
        if (level() instanceof ServerLevel server) {
            for (ChunkPos pos : battleChunks) server.getChunkSource().removeTicketWithRadius(DevourerMod.BATTLE_TICKET.get(), pos, 2);
            battleChunks.clear();
        }
        bossBar.removeAllPlayers();
    }
    private void clearHazards() {
        finishEmerging();
        for (var hazard : hazards) if (!hazard.isRemoved()) hazard.discard();
        hazards.clear();
        for(var volley:volleys)if(!volley.isRemoved())volley.discard();
        volleys.clear();
    }
    void holdChunk(ServerLevel server, Vec3 position) {
        ChunkPos pos = ChunkPos.containing(BlockPos.containing(position));
        server.getChunkSource().addTicketWithRadius(DevourerMod.BATTLE_TICKET.get(), pos, 2);
        battleChunks.add(pos);
        if (server.getChunkSource().getChunkNow(pos.x(), pos.z())==null) server.getChunk(pos.x(), pos.z());
    }
    public void refreshBattleChunks(ServerLevel server) {
        java.util.Set<ChunkPos> required = new java.util.HashSet<>();
        required.add(ChunkPos.containing(blockPosition()));
        var headChunk = ChunkPos.containing(blockPosition());
        // Load the turning envelope as well as a continuous forward corridor.
        // Merely requesting a ticket does not make neighbouring chunks ready.
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)required.add(new ChunkPos(headChunk.x()+x,headChunk.z()+z));
        int samples=(int)Math.ceil(velocity.length()*15/8);
        for(int i=1;i<=samples;i++)required.add(ChunkPos.containing(BlockPos.containing(position().add(velocity.scale(15.0*i/samples)))));
        for (var segment : segments) required.add(ChunkPos.containing(segment.blockPosition()));
        for (var hazard : hazards) if (!hazard.isRemoved()) required.add(ChunkPos.containing(hazard.blockPosition()));
        for (var volley : volleys) if (!volley.isRemoved()) required.add(ChunkPos.containing(volley.blockPosition()));
        for (ChunkPos old : battleChunks) if (!required.contains(old))
            server.getChunkSource().removeTicketWithRadius(DevourerMod.BATTLE_TICKET.get(), old, 2);
        for (ChunkPos pos : required) {
            server.getChunkSource().addTicketWithRadius(DevourerMod.BATTLE_TICKET.get(), pos, 2);
            // FULL neighbours are required before an entity can resume simulation.
            // Skip already-loaded chunks; tickets alone can strand fast-moving bosses.
            if(server.getChunkSource().getChunkNow(pos.x(),pos.z())==null)server.getChunk(pos.x(),pos.z());
        }
        battleChunks.clear(); battleChunks.addAll(required);
    }
    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bossBar.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bossBar.removePlayer(player); }

    public static void faceMovement(Entity entity, Vec3 direction) {
        if (direction.lengthSqr() < 0.00001) return;
        entity.setYRot((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        entity.setXRot((float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
        if (entity instanceof DevourerEntity head) {
            head.yBodyRot = head.getYRot();
            head.yHeadRot = head.getYRot();
            head.setBoundingBox(head.makeBoundingBox(head.position()));
        } else if (entity instanceof DevourerSegment part) {
            part.setBoundingBox(part.makeBoundingBox(part.position()));
        }
    }
    private static DistanceTrail.Point point(Vec3 v) { return new DistanceTrail.Point(v.x, v.y, v.z); }
    private static Vec3 vector(DistanceTrail.Point p) { return new Vec3(p.x(), p.y(), p.z()); }
}
