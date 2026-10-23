package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.*;
import dev.silent.devourer.menu.DifficultyMenu;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

final class DifficultyGameTest {
    static void run(GameTestHelper h) {
        var p = DevourerGameTests.player(h, "difficulty-a", new Vec3(0, 130, 0), true);
        var other = DevourerGameTests.player(h, "difficulty-b", new Vec3(8, 130, 0), true);
        p.setItemInHand(InteractionHand.MAIN_HAND, DevourerMod.COSMIC_WORM.toStack());
        h.assertTrue("message.wsdog.dimension".equals(DifficultyMenu.open(p, InteractionHand.MAIN_HAND)), "Selection opened outside the End");
        var end = h.getLevel().getServer().getLevel(Level.END);
        var base = new Vec3(0, 150, 0);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) end.setChunkForced(x, z, true);
        for (var player : new ServerPlayer[]{p, other}) {
            player.teleportTo(end, base.x + (player == p ? 0 : 8), base.y, base.z, Set.of(), 0, 0, true);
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
                near(h, arrived.getMaxHealth(), 1600, "Original HP with two-player scaling");
                h.assertTrue(arrived.segments().size() == 25, "Body creation regressed");
                arrived.discard();
                checkTier(h, p, other, 0);
            });
        });
    }
    private static void checkTier(GameTestHelper h, ServerPlayer p, ServerPlayer other, int index) {
        if (index == 4) {
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) p.level().setChunkForced(x, z, false);
            p.discard(); other.discard();
            System.out.println("WSDOG_DIFFICULTY cancel=passed replay=passed offhand=passed item_validation=passed ownership=passed race=passed ritual410=passed original_hp=passed four_profiles=passed native_hp=passed body_tail=passed phase2_laser=passed burn=passed");
            h.succeed(); return;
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
            boss.enterPhaseTwo();
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); p.setHealth(1000); p.damageCooldownTime = 0;
            boss.laserContact(p.level(), p.getEyePosition().add(-2, 0, 0), p.getEyePosition().add(2, 0, 0), .5,
                    boss.attackDamage(values.laser()));
            near(h, 1000 - p.getHealth(), values.laser() * 1.5F, "Real phase-two laser " + tier);
            p.damageCooldownTime = 0; p.setHealth(1000); GodslayerBurn.apply(p, values.burn());
            DevourerMod.GODSLAYER_BURN.get().applyEffectTick(p.level(), p, 0);
            near(h, 1000 - p.getHealth(), values.burn(), "Encounter burn " + tier);
            p.removeEffect(DevourerMod.GODSLAYER_BURN);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            double old = BossConfig.HEALTH.get(); BossConfig.HEALTH.set(9999D);
            near(h, boss.stats().health(), values.health(), "Config reload changed active encounter");
            BossConfig.HEALTH.set(old);
            System.out.println("WSDOG_DIFFICULTY tier=" + tier + " actual_multiplayer_hp=" + boss.getMaxHealth() + " stats=" + values);
            boss.discard(); h.runAfterDelay(2, () -> checkTier(h, p, other, index + 1));
        });
    }
    private static void near(GameTestHelper h, float actual, float expected, String message) {
        h.assertTrue(Math.abs(actual - expected) < .02F, message + ": " + actual + " != " + expected);
    }
}
