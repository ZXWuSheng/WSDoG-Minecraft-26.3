package dev.silent.devourer.test;

import dev.silent.devourer.BossDifficulty;
import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

/** Ground pursuit and hit reactions use the real AI and normal survival damage pipeline. */
final class PursuitGameTest {
    private final GameTestHelper test;
    private final ServerLevel end;
    private final ServerPlayer player;
    private final BlockPos floor;
    private DevourerEntity boss;
    private int scene, ticks, contactAt;
    private float healthAfterContact;
    private double firstDodge;

    static void run(GameTestHelper test) { new PursuitGameTest(test).start(); }

    private PursuitGameTest(GameTestHelper test) {
        this.test = test;
        end = test.getLevel().getServer().getLevel(Level.END);
        Vec3 anchor = test.absoluteVec(new Vec3(96, 0, 32));
        floor = BlockPos.containing(anchor.x, 180, anchor.z);
        player = DevourerGameTests.player(test, "pursuit-survival", Vec3.ZERO, false);
    }

    private void start() {
        for (var pos : BlockPos.betweenClosed(floor.offset(-42, 0, -5), floor.offset(8, 0, 10))) {
            test.assertTrue(end.isEmptyBlock(pos), "Expected an empty QA platform location");
            end.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState());
        }
        player.teleportTo(end, floor.getX() + .5, floor.getY() + 1, floor.getZ() + .5, Set.of(), 0, 0, true);
        player.connection.markClientLoaded();
        player.hasChangedDimension();
        player.getAbilities().invulnerable = false;
        player.setHealth(player.getMaxHealth());
        spawnBoss(player.position().add(-32, 4, -2));
        test.onEachTick(this::tick);
    }

    private void spawnBoss(Vec3 position) {
        boss = new DevourerEntity(DevourerMod.BOSS.get(), end);
        boss.configureDifficulty(BossDifficulty.NORMAL, BossDifficulty.NORMAL.snapshot());
        boss.setPos(position);
        boss.motion(new Vec3(1, 0, 0));
        boss.combatPhase(DevourerEntity.Phase.ORBIT);
        if (scene == 2) boss.enterPhaseTwo();
        boss.refreshBattleChunks(end);
        end.addFreshEntity(boss);
    }

    private void tick() {
        if (boss.tickCount == 0) return;
        ticks++;
        test.assertTrue(boss.battleTarget() == player && boss.chargeTell() == 0 && boss.committedDash() == null,
                "Ordinary pursuit lost its target or started a special dash");
        if (scene == 0) {
            if (ticks == 5) player.setPos(player.position().add(0, 0, 6));
            if (contactAt == 0 && player.getHealth() < player.getMaxHealth()) {
                test.assertTrue(player.getLastDamageSource().getEntity() == boss
                        && player.getMaxHealth() - player.getHealth() > boss.stats().body(), "Expected head contact");
                contactAt = ticks;
                healthAfterContact = player.getHealth();
                System.out.println("WSDOG_PURSUIT ground_head_hit tick=" + ticks + " hp=" + healthAfterContact);
            }
            if (contactAt > 0 && ticks < contactAt + 20)
                test.assertTrue(player.getHealth() == healthAfterContact, "Head/body contact bypassed shared cooldown");
            if (contactAt > 0 && ticks >= contactAt + 20 && player.getHealth() < healthAfterContact) {
                test.assertTrue(player.getLastDamageSource().getEntity() == boss && boss.distanceToSqr(player) > 10 * 10,
                        "Expected a following body segment to hit");
                System.out.println("WSDOG_PURSUIT body_hit tick=" + ticks + " hp=" + player.getHealth());
                nextScene();
            }
            test.assertTrue(ticks < 105, "Ordinary AI failed to hit a grounded survival player with head and body");
            return;
        }
        if (ticks == 2 || ticks == 6) {
            float before = boss.getHealth();
            var source = player.damageSources().playerAttack(player);
            boolean hit = ticks == 2 && scene == 2
                    ? boss.segments().getFirst().hurtServer(end, source, 2) : boss.hurtServer(end, source, ticks == 2 ? 2 : 6);
            test.assertTrue(hit && boss.getHealth() < before, "Boss stopped taking damage during its evasive turn");
        }
        if (ticks == (scene == 1 ? 12 : 16)) {
            double lateral = Math.abs(boss.getZ() - player.getZ());
            test.assertTrue(lateral > 3, "Boss failed to sidestep after taking damage: " + lateral);
            if (scene == 1) firstDodge = lateral;
            else test.assertTrue(lateral > firstDodge, "Phase-two dodge did not cover more lateral distance");
            System.out.println("WSDOG_PURSUIT evade_phase=" + scene + " lateral=" + lateral);
        }
        if (ticks > 17 && player.getHealth() < player.getMaxHealth()) {
            if (scene == 1) nextScene();
            else {
                boss.discard(); player.discard();
                for (var pos : BlockPos.betweenClosed(floor.offset(-42, 0, -5), floor.offset(8, 0, 10)))
                    end.removeBlock(pos, false);
                System.out.println("WSDOG_PURSUIT reacquired_after_both_dodges=true");
                test.succeed();
            }
        }
        test.assertTrue(ticks < 175, "Boss failed to return to ordinary pursuit after evading");
    }

    private void nextScene() {
        boss.discard();
        scene++;
        ticks = 0;
        player.setHealth(player.getMaxHealth());
        double baseY = player.getBoundingBox().getCenter().y - BossDimensions.HEAD_CONTACT / 2;
        spawnBoss(new Vec3(player.getX() - 30, baseY, player.getZ()));
    }
}
