package dev.silent.devourer.test;

import dev.silent.devourer.BossDifficulty;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

final class SharedDamageGameTest {
    static void run(GameTestHelper test) {
        var level = test.getLevel();
        var first = DevourerGameTests.player(test, "cooldown-first", new Vec3(20, 130, 20), false);
        var other = DevourerGameTests.player(test, "cooldown-other", new Vec3(50, 130, 20), false);
        for (var player : new ServerPlayer[]{first, other}) {
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            player.setHealth(100);
            player.getFoodData().setFoodLevel(10);
        }
        var boss = new DevourerEntity(DevourerMod.BOSS.get(), level);
        boss.configureDifficulty(BossDifficulty.NORMAL, BossDifficulty.NORMAL.snapshot());
        boss.setNoAi(true);
        boss.setPos(first.position().add(0, 0, 50));
        level.addFreshEntity(boss);
        test.runAfterDelay(5, () -> {
            fireball(boss, first);
            test.assertTrue(first.getHealth() == 97 && first.hasEffect(DevourerMod.GODSLAYER_BURN), "Initial fireball failed");
            first.removeEffect(DevourerMod.GODSLAYER_BURN);
            laser(boss, first);
            other.getAbilities().invulnerable = true;
            laser(boss, other);
            other.getAbilities().invulnerable = false;
            laser(boss, other);
            test.assertTrue(first.getHealth() == 97 && other.getHealth() == 85, "Victims shared a timer or a rejected hit consumed it");
            first.damageCooldownTime = 0;
            first.hurtServer(level, first.damageSources().generic(), 2);
            test.assertTrue(first.getHealth() == 95, "Unrelated damage was blocked");
            test.runAfterDelay(19, () -> {
                laser(boss, first); fireball(boss, first);
                test.assertTrue(first.getHealth() == 95 && !first.hasEffect(DevourerMod.GODSLAYER_BURN), "Early damage or burn refresh");
            });
            test.runAfterDelay(20, () -> {
                first.damageCooldownTime = 0;
                DevourerMod.GODSLAYER_BURN.get().applyEffectTick(level, first, 0);
                laser(boss, first);
                test.assertTrue(first.getHealth() == 94.75F, "Burn did not take the first available tick and block the laser");
            });
            test.runAfterDelay(39, () -> {
                laser(boss, first);
                test.assertTrue(first.getHealth() == 94.75F, "Stronger laser bypassed burn cooldown");
            });
            test.runAfterDelay(40, () -> {
                laser(boss, first); fireball(boss, first);
                test.assertTrue(first.getHealth() == 79.75F && !first.hasEffect(DevourerMod.GODSLAYER_BURN), "Laser/fireball boundary failed");
                first.discard(); other.discard(); boss.discard();
                System.out.println("WSDOG_SHARED_DAMAGE interval=20 per_player=true rejected_hit_free=true unrelated_damage=true");
                test.succeed();
            });
        });
    }

    private static void laser(DevourerEntity boss, ServerPlayer player) {
        player.damageCooldownTime = 0;
        var eye = player.getEyePosition();
        boss.laserContact(player.level(), eye.add(-3, 0, 0), eye.add(3, 0, 0), .5, 15);
    }

    private static void fireball(DevourerEntity boss, ServerPlayer player) {
        player.damageCooldownTime = 0;
        var shot = boss.effect(CosmicHazard.FIREBALL, player.getEyePosition().add(0, 0, -4), new Vec3(0, 0, 4), 140);
        shot.tick();
        shot.discard();
    }
}
