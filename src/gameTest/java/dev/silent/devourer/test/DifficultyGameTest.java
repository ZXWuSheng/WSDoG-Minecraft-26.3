package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.*;
import dev.silent.devourer.menu.DifficultyMenu;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

final class DifficultyGameTest {
    // Keep the live damage measurements outside the vanilla Ender Dragon's arena.
    private static final Vec3 ARENA = new Vec3(2048, 150, 0);

    private static void setArenaChunks(ServerLevel end, boolean forced) {
        int centerX = Math.floorDiv((int) ARENA.x, 16), centerZ = Math.floorDiv((int) ARENA.z, 16);
        // The arrival path starts about 97 blocks south of the summon.
        for (int x = centerX - 4; x <= centerX + 4; x++)
            for (int z = centerZ - 4; z <= centerZ + 7; z++) end.setChunkForced(x, z, forced);
    }

    static void run(GameTestHelper h) {
        checkPresets(h);
        var p = DevourerGameTests.player(h, "difficulty-a", new Vec3(0, 130, 0), true);
        var other = DevourerGameTests.player(h, "difficulty-b", new Vec3(8, 130, 0), true);
        p.setItemInHand(InteractionHand.MAIN_HAND, DevourerMod.COSMIC_WORM.toStack());
        h.assertTrue("message.wsdog.dimension".equals(DifficultyMenu.open(p, InteractionHand.MAIN_HAND)), "Selection opened outside the End");
        var end = h.getLevel().getServer().getLevel(Level.END);
        setArenaChunks(end, true);
        for (var player : new ServerPlayer[]{p, other}) {
            player.teleportTo(end, ARENA.x + (player == p ? 0 : 8), ARENA.y, ARENA.z, Set.of(), 0, 0, true);
            player.connection.markClientLoaded(); player.hasChangedDimension();
            player.setItemInHand(InteractionHand.MAIN_HAND, DevourerMod.COSMIC_WORM.toStack());
        }
        h.runAfterDelay(30, () -> {
            h.assertTrue(DifficultyMenu.open(p, InteractionHand.MAIN_HAND) == null, "Cannot open chooser");
            var canceled = (DifficultyMenu)p.containerMenu;
            h.assertTrue(!canceled.clickMenuButton(p, -1) && !canceled.clickMenuButton(p, 4), "Invalid difficulty accepted");
            p.closeContainer();
            h.assertTrue(!canceled.clickMenuButton(p, 0), "Closed menu accepted a replay");
            h.assertTrue(DifficultyMenu.open(p, InteractionHand.MAIN_HAND) == null, "Cannot reopen");
            var stale = (DifficultyMenu)p.containerMenu;
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.assertTrue(!stale.stillValid(p) && !stale.clickMenuButton(p, 0), "Removed summon item still accepted");
            p.closeContainer();
            p.setItemInHand(InteractionHand.OFF_HAND, DevourerMod.COSMIC_WORM.toStack());
            h.assertTrue(DifficultyMenu.open(p, InteractionHand.OFF_HAND) == null, "Offhand selection failed");
            var first = (DifficultyMenu)p.containerMenu;
            h.assertTrue(DifficultyMenu.open(other, InteractionHand.MAIN_HAND) == null, "Concurrent chooser failed");
            var second = (DifficultyMenu)other.containerMenu;
            h.assertTrue(!first.clickMenuButton(other, 0), "Other player committed someone else's menu");
            h.assertTrue(first.clickMenuButton(p, 0), "Valid normal selection failed");
            h.assertTrue(!first.clickMenuButton(p, 0) && !second.clickMenuButton(other, 3), "Double/concurrent summon accepted");
            h.assertTrue(p.getOffhandItem().getCount() == 1, "Reusable summon consumed");
            h.runAfterDelay(60, () -> {
                long rituals = 0;
                for (var e : end.getAllEntities()) if (e instanceof SummoningRitual ritual) {
                    rituals++; h.assertTrue(ritual.difficulty() == BossDifficulty.NORMAL, "Ritual lost selected difficulty");
                }
                h.assertTrue(rituals == 1, "Wrong ritual count: " + rituals + " tracked=" + BossEvents.hasEncounter(end));
            });
            h.runAfterDelay(200, () -> {
                for (var e : end.getAllEntities()) h.assertTrue(!(e instanceof DevourerEntity), "Boss skipped preparation");
            });
            h.runAfterDelay(430, () -> {
                DevourerEntity arrived = null;
                for (var e : end.getAllEntities()) if (e instanceof DevourerEntity boss) arrived = boss;
                h.assertTrue(arrived != null && arrived.difficulty() == BossDifficulty.NORMAL, "No normal boss after full ritual");
                near(h, arrived.getMaxHealth(), 480, "Iron-tier HP with two-player scaling");
                h.assertTrue(arrived.segments().size() == 25, "Body creation regressed");
                arrived.discard();
                checkTier(h, p, other, 0);
            });
        });
    }
    private static void checkTier(GameTestHelper h, ServerPlayer p, ServerPlayer other, int index) {
        if (index == 4) {
            IronBalanceGameTest.check(h, p, () -> {
                setArenaChunks(p.level(), false);
                p.discard(); other.discard();
                System.out.println("WSDOG_DIFFICULTY ritual410=passed four_profiles=passed phase2_laser=passed burn=passed");
                h.succeed();
            });
            return;
        }
        var tier = BossDifficulty.byId(index); var values = tier.snapshot();
        var boss = new DevourerEntity(DevourerMod.BOSS.get(), p.level());
        boss.configureDifficulty(tier, values); boss.setNoAi(true); boss.setPos(p.position().add(20, 0, 0));
        p.level().addFreshEntity(boss);
        h.runAfterDelay(5, () -> {
            near(h, boss.getMaxHealth(), values.health() * 1.6F, "Native tier health " + tier);
            h.assertTrue(boss.battleMaxHealth() == boss.getMaxHealth(), "HUD/native mismatch");
            boss.combatPhase(DevourerEntity.Phase.ORBIT);
            var attack = p.level().damageSources().playerAttack(p);
            float health = boss.getHealth(); boss.damageCooldownTime = 0;
            boss.hurtPart(p.level(), attack, 20, false);
            near(h, health - boss.getHealth(), 20 * values.bodyTaken(), "Body tier reduction " + tier);
            health = boss.getHealth(); boss.damageCooldownTime = 0;
            boss.hurtPart(p.level(), attack, 20, true); near(h, health - boss.getHealth(), 20, "Tail full damage");

            float[] attacks = {values.head(), values.body(), values.fireball(), values.laser(), values.laser() * 1.75F};
            for (float damage : attacks) near(h, boss.attackDamage(damage), damage, "Phase-one damage " + tier);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            checkFireballAndBurn(h, p, boss, values.fireball(), values.burn(),
                    () -> checkPhaseTwo(h, p, boss, attacks, () -> checkTier(h, p, other, index + 1)));
        });
    }

    private static void checkPhaseTwo(GameTestHelper h, ServerPlayer player, DevourerEntity boss,
                                      float[] attacks, Runnable nextTier) {
        var tier = boss.difficulty();
        var values = boss.stats();
        boss.enterPhaseTwo();
        float phaseTwoDamage = tier == BossDifficulty.INFERNO ? 1.5F : 1.35F;
        for (float damage : attacks) near(h, boss.attackDamage(damage), damage * phaseTwoDamage, "Phase-two damage " + tier);
        float phaseTwoBurn = values.burn() * (tier == BossDifficulty.INFERNO ? 1 : .7F);
        // A second-stage fireball refreshes even a still-active first-stage burn.
        GodslayerBurn.apply(player, values.burn());
        checkFireballAndBurn(h, player, boss, values.fireball() * phaseTwoDamage, phaseTwoBurn, () -> {
            player.setHealth(1000);
            player.damageCooldownTime = 0;
            var eye = player.getEyePosition();
            boss.laserContact(player.level(), eye.add(-2, 0, 0), eye.add(2, 0, 0), .5,
                    boss.attackDamage(values.laser()));
            near(h, 1000 - player.getHealth(), values.laser() * phaseTwoDamage, "Real phase-two laser " + tier);
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            double old = BossConfig.HEALTH.get();
            try {
                BossConfig.HEALTH.set(9999D);
                near(h, boss.stats().health(), values.health(), "Config reload changed active encounter");
            } finally {
                BossConfig.HEALTH.set(old);
            }
            System.out.println("WSDOG_DIFFICULTY tier=" + tier + " actual_multiplayer_hp=" + boss.getMaxHealth() + " stats=" + values);
            boss.discard();
            h.runAfterDelay(20, nextTier);
        });
    }
    private static void checkFireballAndBurn(GameTestHelper h, ServerPlayer player, DevourerEntity boss,
                                             float fireballDamage, float burnDamage, Runnable next) {
        var level = player.level();
        player.setHealth(1000);
        player.damageCooldownTime = 0;
        var eye = player.getEyePosition();
        boss.effect(CosmicHazard.FIREBALL, eye.add(0, 0, -4), new Vec3(0, 0, 4), 140).tick();
        h.assertTrue(player.hasEffect(DevourerMod.GODSLAYER_BURN), "Fireball did not apply burn");
        near(h, 1000 - player.getHealth(), fireballDamage, "Fireball damage " + boss.difficulty());
        player.damageCooldownTime = 0;
        DevourerMod.GODSLAYER_BURN.get().applyEffectTick(level, player, 0);
        near(h, 1000 - player.getHealth(), fireballDamage, "Fireball and burn stacked on the same tick");
        player.removeEffect(DevourerMod.GODSLAYER_BURN);
        h.runAfterDelay(20, () -> {
            player.setHealth(1000);
            player.damageCooldownTime = 0;
            DevourerMod.GODSLAYER_BURN.get().applyEffectTick(level, player, 0);
            near(h, 1000 - player.getHealth(), burnDamage, "Fireball burn " + boss.difficulty() + " stage " + boss.stage());
            h.runAfterDelay(20, next);
        });
    }

    private static void near(GameTestHelper h, float actual, float expected, String message) {
        h.assertTrue(Math.abs(actual - expected) < .02F, message + ": " + actual + " != " + expected);
    }
    private static void checkPresets(GameTestHelper h) {
        var settings = java.util.List.of(BossConfig.HEALTH, BossConfig.HEAD_DAMAGE, BossConfig.BODY_DAMAGE,
                BossConfig.FIREBALL_DAMAGE, BossConfig.LASER_DAMAGE, BossConfig.BURN_DAMAGE, BossConfig.BODY_DAMAGE_TAKEN);
        var saved = settings.stream().map(value -> value.get()).toList();
        boolean challenge = BossConfig.CHALLENGE.get();
        try {
            double[] defaults = {6000, 100, 12, 40, 60, 3, .4};
            for (int i = 0; i < defaults.length; i++) settings.get(i).set(defaults[i]);
            BossConfig.CHALLENGE.set(false);
            profile(h, BossDifficulty.NORMAL, new float[]{300, 6, 2, 3, 4, .25F, .75F, 1});
            profile(h, BossDifficulty.STANDARD, new float[]{800, 10, 3, 5, 7, .5F, .65F, 1});
            profile(h, BossDifficulty.HARD, new float[]{3000, 50, 6, 20, 30, 1.5F, .6F, 1});
            profile(h, BossDifficulty.INFERNO, new float[]{12000, 125, 15, 50, 75, 4, .4F, .85F});
            BossConfig.CHALLENGE.set(true);
            profile(h, BossDifficulty.HARD, new float[]{3000, 62.5F, 7.5F, 25, 37.5F, 1.5F, .6F, .85F});
            profile(h, BossDifficulty.INFERNO, new float[]{12000, 125, 15, 50, 75, 4, .4F, .85F});
            double[] custom = {7200, 80, 16, 32, 48, 6, .5};
            for (int i = 0; i < custom.length; i++) settings.get(i).set(custom[i]);
            profile(h, BossDifficulty.INFERNO, new float[]{14400, 100, 20, 40, 60, 8, .5F, .85F});
            System.out.println("WSDOG_PRESETS lower_three=passed inferno_unchanged=passed custom_inferno=passed challenge_not_doubled=passed");
        } finally {
            for (int i = 0; i < saved.size(); i++) settings.get(i).set(saved.get(i));
            BossConfig.CHALLENGE.set(challenge);
        }
    }
    private static void profile(GameTestHelper h, BossDifficulty tier, float[] expected) {
        float[] actual = tier.snapshot().values();
        for (int i = 0; i < actual.length; i++) near(h, actual[i], expected[i], tier + " preset field " + i);
    }
}
