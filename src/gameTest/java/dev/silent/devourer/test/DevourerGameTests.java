package dev.silent.devourer.test;

import dev.silent.devourer.BossConfig;
import dev.silent.devourer.BossDifficulty;
import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.BossEvents;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.DevourerEntity;
import dev.silent.devourer.entity.DevourerSegment;
import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.menu.DifficultyMenu;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.List;
import java.util.function.Consumer;

@Mod("devourer_tests")
public final class DevourerGameTests {
    private static Runnable observation = () -> {};
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, DevourerMod.ID);
    public DevourerGameTests(IEventBus bus) {
        // Iris #3374: use the same render-validation flag as a normal installed client.
        // Explicit shader QA only; normal development and regression runs keep strict validation.
        if(Boolean.getBoolean("devourer.qaShader")){
            net.minecraft.SharedConstants.IS_RUNNING_IN_IDE=false;
            System.out.println("WSDOG_SHADER_QA production_render_validation=true (Iris #3374)");
        }
        FUNCTIONS.register("base_lifecycle", () -> DevourerGameTests::lifecycle);
        FUNCTIONS.register("difficulty", () -> DifficultyGameTest::run);
        FUNCTIONS.register("dash_tracks", () -> DashTrackGameTest::run);
        FUNCTIONS.register("pursuit_contact", () -> PursuitGameTest::run);
        FUNCTIONS.register("shared_damage", () -> SharedDamageGameTest::run);
        FUNCTIONS.register("mob_damage", () -> MobDamageGameTest::run);
        FUNCTIONS.register("large_hitboxes", () -> ArrowHitboxGameTest::run);
        FUNCTIONS.register("combat_damage", () -> CombatDamageGameTest::run);
        FUNCTIONS.register("endgame_health", () -> EndgameHealthGameTest::run);
        FUNCTIONS.register("equipment_combat", () -> EquipmentCombatGameTest::run);
        FUNCTIONS.register("dragon_rewards", () -> DragonRewardGameTest::run);
        FUNCTIONS.register("global_targeting", () -> TargetingGameTest::run);
        FUNCTIONS.register(bus);
        bus.addListener(DevourerGameTests::register);
    }
    private static void register(RegisterGameTestsEvent event) {
        var env = event.registerEnvironment(DevourerMod.id("test_environment"), new TestEnvironmentDefinition.SetDifficulty(Difficulty.NORMAL));
        if (Boolean.getBoolean("devourer.qaDifficulty")) {
            event.registerTest(DevourerMod.id("mob_damage"), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, DevourerMod.id("mob_damage")), new TestData<>(env, DevourerMod.id("empty"), 240, 0, true)));
            event.registerTest(DevourerMod.id("shared_damage"), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, DevourerMod.id("shared_damage")), new TestData<>(env, DevourerMod.id("empty"), 180, 0, true)));
            event.registerTest(DevourerMod.id("difficulty"), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, DevourerMod.id("difficulty")), new TestData<>(env, DevourerMod.id("empty"), 1600, 0, true)));
            return;
        }
        if(Boolean.getBoolean("devourer.qaEquipment")) {
            event.registerTest(DevourerMod.id("equipment_combat"),new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION,DevourerMod.id("equipment_combat")),new TestData<>(env,DevourerMod.id("empty"),400,0,true)));
            return;
        }
        if(Boolean.getBoolean("devourer.qaHealth")) {
            event.registerTest(DevourerMod.id("endgame_health"),new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION,DevourerMod.id("endgame_health")),new TestData<>(env,DevourerMod.id("empty"),1000,0,true)));
            return;
        }
        if(Boolean.getBoolean("devourer.qaRules")) {
            for(String test:java.util.List.of("dragon_rewards","global_targeting"))event.registerTest(DevourerMod.id(test),new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION,DevourerMod.id(test)),new TestData<>(env,DevourerMod.id("empty"),3000,0,true)));
            return;
        }
        if(Boolean.getBoolean("devourer.qaBalance")) {
            event.registerTest(DevourerMod.id("combat_damage"),new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION,DevourerMod.id("combat_damage")),
                    new TestData<>(env,DevourerMod.id("empty"),1000,0,true)));
            return;
        }
        if(Boolean.getBoolean("devourer.qaArrows")) {
            event.registerTest(DevourerMod.id("large_hitboxes"),new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION,DevourerMod.id("large_hitboxes")),
                    new TestData<>(env,DevourerMod.id("empty"),2000,0,true)));
            return;
        }
        if(Boolean.getBoolean("devourer.qaDash")) {
            event.registerTest(DevourerMod.id("pursuit_contact"),new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION,DevourerMod.id("pursuit_contact")),
                    new TestData<>(env,DevourerMod.id("empty"),650,0,true)));
            event.registerTest(DevourerMod.id("dash_tracks"),new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION,DevourerMod.id("dash_tracks")),
                    new TestData<>(env,DevourerMod.id("empty"),2400,0,true)));
            return;
        }
        event.registerTest(DevourerMod.id("base_lifecycle"), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, DevourerMod.id("base_lifecycle")),
                new TestData<>(env, DevourerMod.id("empty"), 9000, 0, true)));
    }
    private static void lifecycle(GameTestHelper h) {
        validateGeometry(h);
        observation = () -> {};
        h.onEachTick(() -> observation.run());
        var level=arena(h);long startClock=level.getOverworldClockTime(),startGame=level.getGameTime();
        boolean advance=level.getGameRules().get(GameRules.ADVANCE_TIME);
        h.onEachTick(()->{
            h.assertTrue(level.getGameRules().get(GameRules.ADVANCE_TIME)==advance,"Battle changed daylight rule");
            h.assertTrue(level.getOverworldClockTime()-startClock==(advance?level.getGameTime()-startGame:0),"Battle changed world time");
        });
        forceArena(h,true);
        h.runAfterDelay(40,()->lifecycleInEnd(h));
    }
    private static void forceArena(GameTestHelper h,boolean forced) {
        var pos=net.minecraft.core.BlockPos.containing(h.absoluteVec(new Vec3(96,108,32)));
        var chunk=net.minecraft.world.level.ChunkPos.containing(pos);
        // The initial worm extends along +Z beyond the mock player's loaded area.
        // Warm its entire tail and the firing margin so real arrows can tick there.
        int trailChunks=(int)Math.ceil((32+(BossConfig.BODY_SEGMENTS.get()+1)*DevourerEntity.SEGMENT_SPACING+32)/16);
        for(int x=-3;x<=3;x++)for(int z=-3;z<=trailChunks;z++)arena(h).setChunkForced(chunk.x()+x,chunk.z()+z,forced);
    }
    private static void lifecycleInEnd(GameTestHelper h) {
        ServerLevel level = arena(h);
        ServerPlayer player = player(h,"dog-lifecycle",new Vec3(96,8,32),true);
        validateTrophy(h,player);
        var initial=h.absoluteVec(new Vec3(96,108,32));
        player.teleportTo(level,initial.x,initial.y,initial.z,java.util.Set.of(),0,0,true);player.connection.markClientLoaded();player.hasChangedDimension();

        player.setNoGravity(true);
        player.getAbilities().flying = true;
        player.getAbilities().invulnerable = true;
        player.setItemInHand(InteractionHand.MAIN_HAND, DevourerMod.COSMIC_WORM.toStack());
        var result = DevourerEntity.trySummonImmediately(level,player);
        h.assertTrue(player.getMainHandItem().getCount() == 1, "Summoning consumed the reusable worm");
        DevourerEntity boss = findBoss(level);
        h.assertTrue(boss != null, "Cosmic worm did not spawn a boss: " + result);
        h.assertTrue(DevourerEntity.trySummonImmediately(level, player) != null, "Duplicate summon was accepted");
        Vec3 spawn = boss.position();
        h.runAfterDelay(12, () -> {
            h.assertTrue(boss.segments().size() == 25, "Expected 24 body parts + one tail");
            h.assertTrue(boss.position().distanceTo(spawn) > 0.5, "Boss did not move");
            h.assertTrue(Math.abs(boss.position().distanceTo(boss.segments().getFirst().position()) - DevourerEntity.SEGMENT_SPACING) < 0.2, "Segment spacing is wrong");
            boss.setNoAi(true);
            float health = boss.getHealth();
            boss.damageCooldownTime = 0;
            boss.segments().getFirst().hurtServer(level, level.damageSources().playerAttack(player), 20);
            h.assertTrue(boss.segments().getFirst().hitFlash()&&!boss.hitFlash()&&boss.segments().stream().skip(1).noneMatch(DevourerSegment::hitFlash),"Body hit flashed other parts");
            float bodyDamage = 20 * BossDifficulty.HARD.snapshot().bodyTaken();
            h.assertTrue(Math.abs(health - boss.getHealth() - bodyDamage) < 0.01, "Body damage did not use the Hard preset");
            boss.hurtServer(level, level.damageSources().playerAttack(player), 20);
            h.assertTrue(boss.hitFlash(),"Head hit did not flash head");
            h.assertTrue(Math.abs(boss.getHealth() - health + 20) < 0.01, "Same-tick body/head damage multiplied");
            boss.damageCooldownTime = 0;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
            player.attack(boss.segments().getLast());
            h.assertTrue(boss.segments().getLast().hitFlash(),"Tail hit did not flash tail");
            h.assertTrue(boss.getHealth() < health - 20, "A real melee attack on the tail did not reach shared health");
            boss.damageCooldownTime = 0;
            float beforeArrow = boss.getHealth();
            Arrow tailArrow = shoot(level, player, boss.segments().getLast());
            h.runAfterDelay(10, () -> {
                h.assertTrue(boss.getHealth() < beforeArrow, "A real arrow did not hit the tail: ticks=" + tailArrow.tickCount + " pos=" + tailArrow.position() + " target=" + boss.segments().getLast().position());
                h.assertTrue(!boss.segments().getFirst().hitFlash(), "Part damage flash never expired");
                boss.damageCooldownTime = 0;
                float beforeHeadArrow = boss.getHealth();
                var headArrow=shoot(level, player, boss);
                h.runAfterDelay(10, () -> {
                    h.assertTrue(boss.getHealth() < beforeHeadArrow, "A real arrow did not hit the head: arrow="+headArrow.position()+" removed="+headArrow.isRemoved()+" box="+boss.getBoundingBox()+" cooldown="+boss.damageCooldownTime);
                    List<DevourerSegment> parts = boss.segments();
                    boss.damageCooldownTime = 0;
                    boss.setHealth(1);
                    parts.getLast().hurtServer(level, level.damageSources().playerAttack(player), 100);
                    boss.hurtServer(level, level.damageSources().playerAttack(player), 100);
                    h.assertTrue(parts.stream().noneMatch(Entity::isPickable), "Dissolving segments still have active hitboxes");
                    h.assertTrue(count(level, DevourerMod.TROPHY.get()) == 1, "Trophy was missing or duplicated");
                    long itemDrops=0;for(Entity e:level.getAllEntities())if(e instanceof ItemEntity)itemDrops++;
                    h.assertTrue(itemDrops==1,"Boss dropped something other than its single trophy");
                    h.runAfterDelay(320, () -> {
                        h.assertTrue(parts.stream().allMatch(Entity::isRemoved), "Dissolve left segments");
                        h.assertTrue(boss.heldChunkCount() == 0, "Death left chunk tickets: removed="+boss.isRemoved()+" deathTime="+boss.deathTime+" count="+boss.heldChunkCount());
                        dragonAndCleanup(h, player);
                    });
                });
            });
        });
    }
    private static void dragonAndCleanup(GameTestHelper h, ServerPlayer player) {
        ServerLevel level = arena(h);
        double originalChance=BossConfig.DRAGON_DROP_CHANCE.get(); BossConfig.DRAGON_DROP_CHANCE.set(1D);
        long before = count(level, DevourerMod.COSMIC_WORM.get());
        EnderDragon first = dragon(level, player);
        first.kill(level);
        h.runAfterDelay(2, () -> {
            h.assertTrue(count(level, DevourerMod.COSMIC_WORM.get()) == before + 1, "First dragon kill did not drop exactly one worm");
            BossEvents.dropDragonReward(level, first);
            h.assertTrue(count(level, DevourerMod.COSMIC_WORM.get()) == before + 1, "Repeated reward callback duplicated the worm");
            EnderDragon second = dragon(level, player);
            second.kill(level);
            EnderDragon unloaded = dragon(level, player);
            unloaded.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            h.runAfterDelay(2, () -> {
                h.assertTrue(count(level, DevourerMod.COSMIC_WORM.get()) == before + 2, "Repeat dragon kill/unload rewards incorrect");
                BossConfig.DRAGON_DROP_CHANCE.set(originalChance);
                h.assertTrue(DevourerEntity.trySummonImmediately(level, player) == null, "Cannot summon again after defeat");
                DevourerEntity cleared = findBoss(level);
                h.runAfterDelay(2, () -> {
                    var parts = cleared.segments();
                    cleared.discard();
                    h.assertTrue(parts.stream().allMatch(Entity::isRemoved), "Admin removal left segments");
                    h.assertTrue(DevourerEntity.trySummonImmediately(level, player) == null, "Cannot summon after admin removal");
                    DevourerEntity abandoned = findBoss(level);
                    player.discard();
                    h.runAfterDelay(BossConfig.ABANDON_TICKS.get() + 5, () -> {
                        h.assertTrue(abandoned.isRemoved(), "Boss did not retreat without players");
                        for (Entity entity : level.getAllEntities()) h.assertTrue(!(entity instanceof DevourerSegment), "Orphan segments remain");
                        advancedCombat(h);
                    });
                });
            });
        });
    }
    private static void validateGeometry(GameTestHelper h) {
        // Include pitched/rotated model corners, not only the registered static width.
        for(boolean head:new boolean[]{false,true})for(int yaw=0;yaw<360;yaw+=30)for(int pitch=-90;pitch<=90;pitch+=30){
            var box=BossDimensions.bounds(Vec3.ZERO,yaw,pitch,head).deflate(BossDimensions.HIT_PADDING-.01);
            double hx=head?1.27056:.677887,loZ=head?-1.353274:-.50892,hiZ=head?.46875:.73383;
            var matrix=new org.joml.Matrix4f().rotateY((float)Math.toRadians(180-yaw)).rotateX((float)Math.toRadians(-pitch));
            for(double x:new double[]{-hx,hx})for(double y:new double[]{-.3,head?.2625:.325})for(double z:new double[]{loZ,hiZ}){
                var p=matrix.transformPosition(new org.joml.Vector3f((float)x,(float)y,(float)z)).mul(dev.silent.devourer.BossDimensions.MODEL_SCALE);
                h.assertTrue(box.contains(p.x,p.y+dev.silent.devourer.BossDimensions.PART_CENTER_Y,p.z),"Rotated model escaped hitbox margin");
            }
        }
        int[] expected={96,124,107,304};
        for(var pattern:dev.silent.devourer.combat.LaserPatterns.Pattern.values())for(int seed=0;seed<20;seed++) {
            var beams=dev.silent.devourer.combat.LaserPatterns.create(pattern,net.minecraft.util.RandomSource.create(seed),new Vec3(0,1.62,0));
            h.assertTrue(beams.size()==expected[pattern.ordinal()],"Reference beam count mismatch: "+pattern);
            h.assertTrue(dev.silent.devourer.combat.LaserPatterns.combat(pattern,net.minecraft.util.RandomSource.create(seed),Vec3.ZERO).size()==Math.round(expected[pattern.ordinal()]*BossConfig.LASER_DENSITY.get()),"Combat laser density differs from configured layout");
            for(var beam:beams)h.assertTrue(Math.abs(beam.direction().length()-1)<1e-6&&Double.isFinite(beam.origin().lengthSqr())&&beam.length()>0&&beam.length()<=250,"Invalid laser geometry");
        }
        var from=new Vec3(0,0,1);
        for(var to:new Vec3[]{new Vec3(0,0,-1),new Vec3(1,0,0),new Vec3(0,1,0),from}) {
            Vec3 result=dev.silent.devourer.combat.ReferenceFight.turn(from,to,8);
            h.assertTrue(Math.abs(result.length()-1)<1e-6&&Math.toDegrees(Math.acos(Math.min(1,from.dot(result))))<=8.00001,"Turn exceeded the limit or produced invalid motion");
        }
    }
    static ServerPlayer player(GameTestHelper h, String name, Vec3 relative, boolean creative) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name), false);
        // ConfigSync recognizes GameTest subclasses as mock connections without
        // a real CONFIGURATION handshake; payload channels are configured below.
        var player = Boolean.getBoolean("devourer.qaInterop")
                ? new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {}
                : new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        if(Boolean.getBoolean("devourer.qaInterop"))net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.connection.markClientLoaded();
        player.setGameMode(creative ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL);
        player.setNoGravity(true); player.setPos(h.absoluteVec(relative));
        return player;
    }
    private static ServerLevel arena(GameTestHelper h) { return h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.END); }
    private static ServerPlayer arenaPlayer(GameTestHelper h,String name,Vec3 relative,boolean creative) {
        var p=player(h,name,relative,creative);var position=h.absoluteVec(relative).add(0,100,0);
        p.teleportTo(arena(h),position.x,position.y,position.z,java.util.Set.of(),0,0,true);
        p.connection.markClientLoaded();
        p.hasChangedDimension();
        return p;
    }
    private static void advancedCombat(GameTestHelper h) {
        var level = arena(h);
        var first = arenaPlayer(h, "dog-stage-one", new Vec3(96, 15, 80), true);
        var second = arenaPlayer(h, "dog-stage-two", new Vec3(100, 15, 80), true);
        h.assertTrue(DevourerEntity.trySummonImmediately(level, first) == null, "Advanced battle did not summon");
        var boss = findBoss(level);
        var phases = java.util.EnumSet.noneOf(DevourerEntity.Phase.class);
        var kinds = new java.util.HashSet<Integer>();
        int[] observations = {0, 0};
        boolean[] observing = {true};
        observation = () -> {
            if (!observing[0]) return;
            observations[0]++;
            if (observations[0] % 250 == 0) System.out.println("DEVOURER_COMBAT_CHECK stage=" + boss.stage() + " phase=" + boss.phase() + " phaseTicks=" + boss.phaseTicks() + " bossTicks=" + boss.tickCount + " ticking=" + level.isPositionEntityTicking(boss.blockPosition()) + " chunks=" + boss.heldChunkCount() + " boss=" + boss.position() + " player=" + first.position());
            phases.add(boss.phase());
            if(!boss.volleys().isEmpty())kinds.add(CosmicHazard.LASER);
            if (boss.phase() == DevourerEntity.Phase.TRANSITION && boss.phaseTicks() == 1) observations[1]++;
            h.assertTrue(!boss.isRemoved(), "Large boss vanished crossing chunks");
            h.assertTrue(boss.heldChunkCount() <= 256, "Unbounded battle chunk tickets");
            h.assertTrue(boss.hazards().stream().filter(f -> f.kind() == CosmicHazard.FIREBALL && !f.isRemoved()).count() <= 48, "Fireball cap exceeded");
            for (var hazard : boss.hazards()) {
                kinds.add(hazard.kind());
                if (hazard.kind() == CosmicHazard.LASER && hazard.age() < hazard.warningTicks())
                    h.assertTrue(!hazard.activeLaser(), "Laser became damaging before warning finished");
            }
            Vec3 ahead = boss.position();
            for (var segment : boss.segments()) {
                h.assertTrue(!segment.isRemoved(), "Live battle lost a segment");
                h.assertTrue(ahead.distanceTo(segment.position()) <= DevourerEntity.SEGMENT_SPACING + .05, "Portal stretched the body");
                ahead = segment.position();
            }
        };
        h.runAfterDelay(15, () -> {
            h.assertTrue(Math.abs(boss.battleMaxHealth() - BossDifficulty.HARD.snapshot().health() * 1.6) < .1, "Two-player health scale wrong");
            h.assertTrue(!boss.shouldBeSaved() && boss.segments().stream().noneMatch(Entity::shouldBeSaved), "Battle entities can persist as orphans");
            boss.hurtServer(level, level.damageSources().playerAttack(first), 16);
            boss.damageCooldownTime = 0;
            boss.hurtServer(level, level.damageSources().playerAttack(second), 16);
        });
        h.runAfterDelay(220, () -> boss.setHealth(boss.getMaxHealth() * .6F));
        h.runAfterDelay(650, () -> boss.setHealth(boss.getMaxHealth() * .2F));
        h.runAfterDelay(1850, () -> {
            observing[0] = false;
            h.assertTrue(phases.containsAll(java.util.EnumSet.of(DevourerEntity.Phase.ARRIVING,DevourerEntity.Phase.ORBIT,DevourerEntity.Phase.AGGRESSIVE,DevourerEntity.Phase.TRANSITION,DevourerEntity.Phase.LASERS,DevourerEntity.Phase.MAELSTROM)), "Missing combat phases: " + phases);
            h.assertTrue(kinds.containsAll(java.util.List.of(CosmicHazard.FIREBALL, CosmicHazard.VORTEX, CosmicHazard.LASER)), "Missing attack effects: " + kinds);
            h.assertTrue(observations[1] == 1 && boss.stage() == 3, "Repeated transition or missing final stage");
            boss.setNoAi(true); boss.damageCooldownTime = 0; boss.setHealth(1);
            boss.hurtServer(level, level.damageSources().playerAttack(first), 100);
            var team = level.getServer().getAdvancements().get(DevourerMod.id("team_defeat"));
            h.assertTrue(first.getAdvancements().getOrStartProgress(team).isDone() && second.getAdvancements().getOrStartProgress(team).isDone(), "Team advancement missing for contributors");
            h.runAfterDelay(320, () -> {
                h.assertTrue(boss.isRemoved() && boss.heldChunkCount() == 0, "Battle death did not clean up");
                first.discard(); second.discard();
                transitionRegression(h);
            });
        });
    }
    private static void transitionRegression(GameTestHelper h) {
        var level=arena(h);var player=arenaPlayer(h,"dog-roaming-transition",new Vec3(96,15,80),true);
        h.assertTrue(DevourerEntity.trySummonImmediately(level,player)==null,"Regression summon failed");
        var boss=findBoss(level);
        h.runAfterDelay(20,()->{
            // Both conditions occurred only in normal play, never in the old stationary fixture.
            Vec3 moved=player.position().add(220,0,0);moved=new Vec3(moved.x,level.getMaxY()-26,moved.z);
            player.setPos(moved);boss.emerge(moved.add(25,0,0),new Vec3(-1,0,0));boss.setHealth(boss.getMaxHealth()*.6F);
            h.runAfterDelay(800,()->{
                h.assertTrue(!boss.isRemoved()&&boss.phaseTwo(),"Roaming/high-altitude transition stuck or despawned: "+boss.phase()+" step="+boss.transitionStep());
                h.assertTrue(boss.transitionCenter().y<=level.getMaxY()-16,"Vortex escaped the world height");
                Vec3 before=boss.position();
                h.runAfterDelay(20,()->{
                    h.assertTrue(boss.position().distanceToSqr(before)>1,"Boss failed to resume motion after transition");
                    System.out.println("DEVOURER_REGRESSION roaming_high_transition=passed stage="+boss.stage());
                    boss.discard();player.discard();hazardDamage(h);
                });
            });
        });
    }
    private static void hazardDamage(GameTestHelper h) {
        var level = arena(h);
        var player = arenaPlayer(h, "dog-fx-target", new Vec3(96, 15, 80), false);
        player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        player.setHealth(1000);
        h.assertTrue(DevourerEntity.trySummonImmediately(level, player) == null, "Cannot summon damage-test boss");
        var boss = findBoss(level); boss.setNoAi(true);
        h.runAfterDelay(320, () -> {
            CosmicHazard.spawn(boss, CosmicHazard.FIREBALL, player.position().add(0, 1, -4), new Vec3(0, 0, .7), 100);
            h.runAfterDelay(10, () -> {
                h.assertTrue(player.isAlive() && player.getHealth() < 1000 && player.hasEffect(DevourerMod.GODSLAYER_BURN), "Fireball did not damage and apply burn");
                player.removeAllEffects(); player.setHealth(1000); player.damageCooldownTime = 0;
                var laser = dev.silent.devourer.entity.LaserVolleyEntity.spawn(boss, player.position().add(0, 1, -2), java.util.List.of(java.util.List.of(new dev.silent.devourer.combat.LaserPatterns.Beam(Vec3.ZERO,new Vec3(0,0,1),20,0))),60,0,-1,0,Vec3.ZERO,new Vec3(0,0,1)); boss.trackVolley(laser);
                h.runAfterDelay(55, () -> h.assertTrue(player.getHealth() == 1000 && !laser.firing(0,laser.age()), "Laser warning dealt damage"));
                h.runAfterDelay(65, () -> {
                    h.assertTrue(player.isAlive() && player.getHealth() < 1000 && laser.firing(0,laser.age()), "Active laser failed to damage");
                    player.setPos(player.position().add(4, 0, 0)); player.setHealth(1000); player.damageCooldownTime = 0;
                    h.runAfterDelay(15, () -> {
                        h.assertTrue(player.getHealth() == 1000, "Laser hit outside its beam bounds");
                        boss.discard();
                        h.runAfterDelay(3, () -> {
                            h.assertTrue(laser.isRemoved(), "Removed owner left a harmful laser");
                            repeatCleanup(h, player, 0);
                        });
                    });
                });
            });
        });
    }
    private static void repeatCleanup(GameTestHelper h, ServerPlayer player, int iteration) {
        var level = arena(h);
        if (iteration == 10) { naturalDragonDeath(h, player); return; }
        h.assertTrue(DevourerEntity.trySummonImmediately(level, player) == null, "Repeat summon failed at " + iteration);
        var boss = findBoss(level); boss.setNoAi(true);
        h.runAfterDelay(3, () -> {
            var parts = boss.segments();
            h.assertTrue(parts.size() == 25, "Repeat body count wrong");
            boss.discard();
            h.assertTrue(parts.stream().allMatch(Entity::isRemoved) && boss.heldChunkCount() == 0, "Removal leaked parts or tickets");
            repeatCleanup(h, player, iteration + 1);
        });
    }
    private static void naturalDragonDeath(GameTestHelper h, ServerPlayer player) {
        var level = arena(h);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        double originalChance=BossConfig.DRAGON_DROP_CHANCE.get(); BossConfig.DRAGON_DROP_CHANCE.set(1D);
        long before = count(level, DevourerMod.COSMIC_WORM.get());
        var dragon = dragon(level, player); dragon.setHealth(0);
        h.runAfterDelay(205, () -> {
            h.assertTrue(dragon.isRemoved(), "Natural dragon death animation did not finish");
            h.assertTrue(count(level, DevourerMod.COSMIC_WORM.get()) == before + 1, "Natural dragon death did not drop a worm");
            level.getGameRules().set(GameRules.MOB_DROPS, false, level.getServer());
            dragon(level, player).kill(level);
            h.assertTrue(count(level, DevourerMod.COSMIC_WORM.get()) == before + 1, "Reward ignored mob drops gamerule");
            level.getGameRules().set(GameRules.MOB_DROPS, true, level.getServer());
            BossConfig.DRAGON_DROP_CHANCE.set(originalChance);
            h.assertTrue(DevourerEntity.trySummonImmediately(level, player) == null, "Final summon failed");
            var peaceful = findBoss(level);
            level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            h.runAfterDelay(3, () -> {
                h.assertTrue(peaceful.isRemoved() && peaceful.heldChunkCount() == 0, "Peaceful transition left battle active");
                h.assertTrue(DevourerEntity.trySummonImmediately(level, player) != null, "Peaceful summon was allowed");
                level.getServer().setDifficulty(Difficulty.NORMAL, true);
                player.discard(); ritualLifecycle(h);
            });
        });
    }
    private static void ritualLifecycle(GameTestHelper h) {
        var level=arena(h);var player=arenaPlayer(h,"dog-ritual",new Vec3(96,15,80),true);
        player.setItemInHand(InteractionHand.MAIN_HAND,DevourerMod.COSMIC_WORM.toStack());
        DevourerMod.COSMIC_WORM.get().use(level,player,InteractionHand.MAIN_HAND);
        h.assertTrue(player.containerMenu instanceof DifficultyMenu menu && menu.clickMenuButton(player, BossDifficulty.NORMAL.ordinal()),
                "Selecting Normal did not start the ritual");
        h.assertTrue(findBoss(level)==null,"Summon skipped the preparation ceremony");
        h.assertTrue(player.getMainHandItem().getCount()==1,"Ritual consumed the reusable summon");
        h.assertTrue(DevourerEntity.trySummon(level,player)!=null,"Duplicate summon during preparation accepted");
        h.runAfterDelay(390,()->h.assertTrue(findBoss(level)==null,"Boss appeared before 410-tick ritual finished"));
        h.runAfterDelay(470,()->{
            var boss=findBoss(level);h.assertTrue(boss!=null,"Ritual did not spawn the boss");
            h.assertTrue(boss.segments().size()==25,"Ritual spawned incomplete body");
            boss.discard();
            h.assertTrue(DevourerEntity.trySummon(level,player)==null,"Cannot summon again after ritual cleanup");
            level.getServer().setDifficulty(Difficulty.PEACEFUL,true);
            h.runAfterDelay(3,()->{
                for(var entity:level.getAllEntities())h.assertTrue(!(entity instanceof dev.silent.devourer.entity.SummoningRitual),"Peaceful left summon ritual");
                level.getServer().setDifficulty(Difficulty.NORMAL,true);player.discard();
                forceArena(h,false);System.out.println("DEVOURER_REGRESSION ritual_delay_dedup_cleanup=passed trophy_only=passed");h.succeed();
            });
        });
    }
    private static EnderDragon dragon(ServerLevel level, ServerPlayer player) {
        EnderDragon dragon = new EnderDragon(EntityTypes.ENDER_DRAGON, level);
        dragon.setPos(player.position().add(0, 15, 0));
        level.addFreshEntity(dragon);
        dragon.hurt(level,dragon.head,level.damageSources().playerAttack(player),1);
        return dragon;
    }
    private static Arrow shoot(ServerLevel level, ServerPlayer owner, Entity target) {
        Arrow arrow = new Arrow(EntityTypes.ARROW, level);
        var box = target.getBoundingBox();
        var center = box.getCenter();
        // Approach the head from the front to avoid grazing overlapping body boxes first.
        Vec3 outward = target instanceof DevourerEntity ? target.getLookAngle() : new Vec3(1, 0, 0);
        Vec3 edge = box.clip(center.add(outward.scale(40)), center).orElseThrow();
        arrow.setPos(edge.add(outward.scale(3)));
        arrow.setOwner(owner);
        arrow.setNoGravity(true);
        arrow.setBaseDamage(8);
        arrow.setDeltaMovement(outward.scale(-1));
        level.addFreshEntity(arrow);
        return arrow;
    }
    private static void validateTrophy(GameTestHelper h,ServerPlayer player){
        var level=player.level();
        var legacy=net.minecraft.resources.Identifier.fromNamespaceAndPath("devourer_of_gods","devourer_trophy");
        h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(legacy)==DevourerMod.TROPHY.get(),"Legacy trophy ID did not migrate");
        h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(legacy.withPath("cosmic_worm"))==DevourerMod.COSMIC_WORM.get(),"Legacy summon ID did not migrate");
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(10,2,10));
        level.setBlockAndUpdate(pos.below(),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND,DevourerMod.TROPHY.toStack());
        var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos.below()).add(0,.5,0),net.minecraft.core.Direction.UP,pos.below(),false);
        DevourerMod.TROPHY.get().useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,hit));
        h.assertTrue(level.getBlockState(pos).is(DevourerMod.TROPHY_BLOCK.get()),"Trophy could not be placed");
        long before=count(level,DevourerMod.TROPHY.get());level.destroyBlock(pos,true,player);
        h.assertTrue(count(level,DevourerMod.TROPHY.get())==before+1,"Broken trophy did not drop exactly one item");
        var drops=new java.util.ArrayList<Entity>();for(var e:level.getAllEntities())if(e instanceof ItemEntity)drops.add(e);drops.forEach(Entity::discard);
        player.setItemInHand(InteractionHand.MAIN_HAND,DevourerMod.TROPHY.toStack());
        DevourerMod.TROPHY.get().use(level,player,InteractionHand.MAIN_HAND);
        h.assertTrue(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(DevourerMod.TROPHY.get()),"Trophy could not equip on head");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,ItemStack.EMPTY);
        System.out.println("WSDOG_UPGRADE legacy_ids=passed trophy_place_break_equip=passed rotated_hitboxes=passed");
    }
    private static DevourerEntity findBoss(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) if (entity instanceof DevourerEntity boss && boss.isAlive()) return boss;
        return null;
    }
    private static long count(ServerLevel level, Item item) {
        long count = 0;
        for (Entity entity : level.getAllEntities()) if (entity instanceof ItemEntity drop && drop.isAlive() && drop.getItem().is(item)) count += drop.getItem().getCount();
        if(item==DevourerMod.COSMIC_WORM.get())for(var p:level.players())for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(item))count+=p.getInventory().getItem(i).getCount();
        return count;
    }
}
