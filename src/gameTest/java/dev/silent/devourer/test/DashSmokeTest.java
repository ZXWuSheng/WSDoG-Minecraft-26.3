package dev.silent.devourer.test;

import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Set;

/** Observe a real wind-up and launch in the End from a stationary player's perspective. */
final class DashSmokeTest {
    private static int ticks, waitingTicks, windupFrames, launchFrames;
    private static boolean hidHud;
    private static DevourerEntity boss;

    static void tick(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (mc.player == null || server == null) {
            if (mc.isGameLoadFinished() && ++waitingTicks > 1200) throw new IllegalStateException("QA world did not open: " + mc.gui.screen());
            return;
        }
        if (mc.isPaused()) return;
        var id = mc.player.getUUID();
        ticks++;
        if (ticks == 1) server.execute(() -> {
            var end = server.getLevel(Level.END);
            var stale = new ArrayList<Entity>();
            for (var entity : end.getAllEntities()) {
                if (entity instanceof DevourerEntity || entity instanceof DevourerSegment || entity instanceof CosmicHazard
                        || entity instanceof LaserVolleyEntity || entity instanceof SummoningRitual) stale.add(entity);
            }
            stale.forEach(Entity::discard);
            var player = server.getPlayerList().getPlayer(id);
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(end, 0, 148, -30, Set.of(), 0, 0, true);
        });
        if (ticks == 100) server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            var end = server.getLevel(Level.END);
            boss = new DevourerEntity(DevourerMod.BOSS.get(), end);
            boss.setPos(player.position().add(0, 0, 28));
            boss.motion(new Vec3(0, 0, -1));
            boss.combatPhase(DevourerEntity.Phase.AGGRESSIVE);
            end.addFreshEntity(boss);
        });
        if (ticks >= 100 && ticks < 178 && launchFrames < 3) {
            for (var entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof DevourerEntity head)) continue;
                if (head.chargeTell() == 1 && ++windupFrames == 12) {
                    for (var effect : mc.level.entitiesForRendering()) {
                        if (effect instanceof CosmicHazard) throw new IllegalStateException("Positional effect during ordinary wind-up");
                    }
                    capture(mc, "windup");
                } else if (head.chargeTell() == 2 && ++launchFrames == 3) capture(mc, "launch");
            }
        }
        if (ticks == 178) server.execute(() -> {
            boss.discard();
            var end = server.getLevel(Level.END);
            var player = server.getPlayerList().getPlayer(id);
            var center = new Vec3(380, 221, 15);
            lookFrom(player, end, center.add(12, 8, -27), center.add(0, 3, -19));
            end.getChunk(net.minecraft.core.BlockPos.containing(center));
            boss = new DevourerEntity(DevourerMod.BOSS.get(), end);
            boss.setNoAi(true);
            boss.setPos(center);
            // LivingEntity starts with a random yaw. Match the pose across shader comparisons.
            DevourerEntity.faceMovement(boss, new Vec3(0, 0, 1));
            end.addFreshEntity(boss);
        });
        if (ticks == 192 && !mc.gui.hud.isHidden()) { mc.gui.hud.toggle(); hidHud = true; }
        if (ticks == 270) {
            if (Boolean.getBoolean("devourer.qaShader")) {
                int visibleSegments = 0;
                for (var entity : mc.level.entitiesForRendering())
                    if (entity instanceof DevourerSegment segment && !segment.isTail()) visibleSegments++;
                if (visibleSegments == 0 || !net.neoforged.fml.ModList.get().isLoaded("sodium"))
                    throw new IllegalStateException("Shader comparison requires Sodium and visible body segments");
                System.out.println("WSDOG_INLAYS shader=" + RemoteSmokeTest.activeShaderPack() + " sodium=true segments="
                        + visibleSegments + " packs=" + mc.getResourcePackRepository().getSelectedIds());
            }
            capture(mc, "body-inlays");
        }
        if (ticks == 274) server.execute(() -> {
            var center = boss.position();
            lookFrom(server.getPlayerList().getPlayer(id), server.getLevel(Level.END),
                    center.add(2.3, 9.15, 12.6), center.add(0, 3.8, 2.1));
            boss.chargeTell(1);
        });
        if (ticks == 307) captureFace(mc, "face-windup", 27);
        if (ticks == 314) server.execute(() -> boss.chargeTell(2));
        if (ticks == 350) captureFace(mc, "face-open", 40);
        if (ticks == 360 && hidHud) mc.gui.hud.toggle();
        if (ticks == 363) server.execute(() -> {
            boss.discard();
            server.getPlayerList().getPlayer(id).teleportTo(server.overworld(), 12, 93, -40, Set.of(), 0, 0, true);
        });
        if (ticks == 395) {
            if (windupFrames < 12 || launchFrames < 3 || mc.level.dimension() != Level.OVERWORLD)
                throw new IllegalStateException("Missed dash or cleanup: wind-up=" + windupFrames + ", launch=" + launchFrames);
            System.out.println("WSDOG_DASH_CLIENT no_position_marker=true launch=true master="
                    + mc.options.getFinalSoundSourceVolume(SoundSource.MASTER));
            mc.stop();
        }
    }

    private static void lookFrom(ServerPlayer player, ServerLevel level, Vec3 eye, Vec3 aim) {
        Vec3 look = aim.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
        player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, Set.of(), yaw, pitch, true);
    }

    private static void captureFace(Minecraft mc, String name, float expectedAngle) {
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof DevourerEntity head && mc.player.distanceToSqr(head) < 32 * 32
                    && Math.abs(head.jawOpening(1) - expectedAngle) < .5F) {
                String shader = Boolean.getBoolean("devourer.qaShader") ? RemoteSmokeTest.activeShaderPack() : "vanilla";
                System.out.println("WSDOG_FACE name=" + name + " jaw=" + head.jawOpening(1) + " yaw=" + head.getYRot() + " shader=" + shader
                        + " packs=" + mc.getResourcePackRepository().getSelectedIds());
                capture(mc, name);
                return;
            }
        }
        throw new IllegalStateException("Missing head or unexpected jaw opening during " + name);
    }

    private static void capture(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "dash-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> {});
    }
}
