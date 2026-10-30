package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Exercises Minecraft's damage pipeline with actual unenchanted iron equipment. */
final class IronBalanceGameTest {
    static void check(GameTestHelper h, ServerPlayer player) {
        var level = player.level();
        var previousDifficulty = level.getDifficulty();
        var boss = new DevourerEntity(DevourerMod.BOSS.get(), level);
        var stats = BossDifficulty.NORMAL.snapshot();
        boss.configureDifficulty(BossDifficulty.NORMAL, stats);
        boss.setNoAi(true); boss.setPos(player.position().add(60, 0, 0));
        level.addFreshEntity(boss);
        var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        var items = new net.minecraft.world.item.Item[]{Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
        player.setGameMode(GameType.SURVIVAL); player.getAbilities().invulnerable = false;
        player.removeAllEffects(); player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        for (int i = 0; i < slots.length; i++) player.setItemSlot(slots[i], new ItemStack(items[i]));
        player.doTick();
        try {
            h.assertTrue(player.getArmorValue() == 15 && player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0,
                    "Iron equipment modifiers did not apply");
            for (int phase = 1; phase <= 2; phase++) {
                if (phase == 2) boss.enterPhaseTwo();
                for (var worldDifficulty : new Difficulty[]{Difficulty.NORMAL, Difficulty.HARD}) {
                    level.getServer().setDifficulty(worldDifficulty, true);
                    float[] attacks = {stats.head(), stats.body(), stats.fireball(), stats.laser(), stats.laser() * 1.75F};
                    String[] names = {"head", "body", "fireball", "laser", "big_laser"};
                    for (int i = 0; i < attacks.length; i++) {
                        player.setHealth(20); player.setAbsorptionAmount(0); player.damageCooldownTime = 0;
                        for (var slot : slots) player.getItemBySlot(slot).setDamageValue(0);
                        float raw = boss.attackDamage(attacks[i]);
                        h.assertTrue(player.hurtServer(level, player.damageSources().mobAttack(boss), raw), "Iron hit rejected");
                        float actual = 20 - player.getHealth();
                        // Even the worst single hit leaves a useful recovery window at 20 HP.
                        h.assertTrue(actual > 0 && actual < 12 && player.isAlive(), "Iron tier burst exceeds budget: " + actual);
                        System.out.printf(java.util.Locale.ROOT,
                                "WSDOG_IRON phase=%d world=%s attack=%s raw=%.3f actual=%.5f hp=20 armor=15 toughness=0%n",
                                phase, worldDifficulty, names[i], raw, actual);
                    }
                }
            }
            player.setHealth(20); GodslayerBurn.apply(player, stats.burn());
            // Isolate all ten DOT ticks: no invulnerability frames or regeneration hide the maximum loss.
            for (int tick = 100; tick > 0; tick--) if (DevourerMod.GODSLAYER_BURN.get().shouldApplyEffectTickThisTick(tick, 0)) {
                player.damageCooldownTime = 0;
                DevourerMod.GODSLAYER_BURN.get().applyEffectTick(level, player, 0);
            }
            h.assertTrue(Math.abs(20 - player.getHealth() - 2.5F) < .02F, "Iron full-duration burn exceeded 2.5 HP");
            System.out.println("WSDOG_IRON passed direct_cases=20 burn_total=2.5 full_survival_run=false");
        } finally {
            level.getServer().setDifficulty(previousDifficulty, true);
            player.removeAllEffects(); player.setGameMode(GameType.CREATIVE); boss.discard();
        }
    }
}
