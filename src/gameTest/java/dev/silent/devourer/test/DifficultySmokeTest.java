package dev.silent.devourer.test;

import dev.silent.devourer.*;
import dev.silent.devourer.client.DifficultyScreen;
import dev.silent.devourer.entity.*;
import dev.silent.devourer.menu.DifficultyMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.Set;

/** Silent, isolated menu/network/arrival QA. No automated survival battle. */
final class DifficultySmokeTest {
    private static int scene, waiting;
    private static volatile boolean failed;
    private static boolean reloading;
    static void tick(Minecraft mc) {
        if (mc.player == null || mc.getSingleplayerServer() == null) { if (++waiting > 2000) mc.stop(); return; }
        if (failed) { mc.stop(); return; }
        if (reloading || mc.gui.overlay() != null) return;
        scene++; var server = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        if (scene == 1) {
            scale(mc, 2); ClientConfig.LOW_FLASH.set(false);
            server.execute(() -> {
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                var end = server.getLevel(Level.END);
                var stale = new ArrayList<net.minecraft.world.entity.Entity>();
                for (var e : end.getAllEntities()) if (e instanceof DevourerEntity || e instanceof SummoningRitual || e instanceof DevourerSegment || e instanceof CosmicHazard || e instanceof LaserVolleyEntity) stale.add(e);
                stale.forEach(net.minecraft.world.entity.Entity::discard);
                var p = server.getPlayerList().getPlayer(id); p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.getAbilities().flying = true; p.onUpdateAbilities();
                p.teleportTo(end, 0, 130, 0, Set.of(), 0, 0, true);
                p.setItemInHand(InteractionHand.MAIN_HAND, DevourerMod.COSMIC_WORM.toStack());
            });
        }
        if (scene == 60) server.execute(() -> {
            var p = server.getPlayerList().getPlayer(id);
            DevourerMod.COSMIC_WORM.get().use(p.level(), p, InteractionHand.MAIN_HAND);
        });
        if (scene == 90) { require(mc.gui.screen() instanceof DifficultyScreen, "Actual item did not open the menu"); capture(mc, "01-normal"); }
        if (scene == 100) press(mc, 3);
        if (scene >= 110 && scene <= 128 && scene % 2 == 0) capture(mc, "lightning-" + (scene - 110) / 2);
        if (scene == 115) capture(mc, "02-inferno");
        if (scene == 125) capture(mc, "03-flow");
        if (scene == 130) scale(mc, 3);
        if (scene == 145) capture(mc, "04-gui3");
        if (scene == 155) scale(mc, 4);
        if (scene == 170) capture(mc, "05-gui4");
        if (scene == 180) { ClientConfig.LOW_FLASH.set(true); press(mc, 0); }
        if (scene == 190) capture(mc, "06-low-flash");
        if (scene == 193) capture(mc, "10-low-flash-still");
        if (scene == 195) language(mc, "en_us");
        if (scene == 200) capture(mc, "09-english-small");
        if (scene == 205) language(mc, "zh_cn");
        if (scene == 210) press(mc, 4);
        if (scene == 220) {
            require(!(mc.gui.screen() instanceof DifficultyScreen), "Cancel did not close selection");
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                for (var e : p.level().getAllEntities()) if (e instanceof SummoningRitual || e instanceof DevourerEntity) fail("Cancel started an encounter");
                p.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.OFF_HAND, DevourerMod.COSMIC_WORM.toStack());
                String error = DifficultyMenu.open(p, InteractionHand.OFF_HAND); if (error != null) fail(error);
            });
        }
        if (scene == 235) { scale(mc, 2); ClientConfig.LOW_FLASH.set(false); }
        if (scene == 250) { capture(mc, "07-offhand"); press(mc, 5); }
        if (scene == 270) {
            require(!(mc.gui.screen() instanceof DifficultyScreen), "Confirm did not close menu");
            server.execute(() -> {
                int count = 0;
                for (var e : server.getLevel(Level.END).getAllEntities()) {
                    if (e instanceof SummoningRitual ritual) { count++; if (ritual.difficulty() != BossDifficulty.NORMAL) fail("Wrong ritual difficulty"); }
                    if (e instanceof DevourerEntity) fail("Arrival happened immediately");
                }
                if (count != 1) fail("Confirmed ritual count " + count);
            });
        }
        if (scene == 690) server.execute(() -> {
            DevourerEntity arrived = null;
            for (var e : server.getLevel(Level.END).getAllEntities()) if (e instanceof DevourerEntity boss) arrived = boss;
            if (arrived == null || arrived.difficulty() != BossDifficulty.NORMAL || arrived.getMaxHealth() != 1000) fail("Normal arrival did not retain 1000 native HP");
            else { arrived.setNoAi(true); System.out.println("WSDOG_DIFFICULTY_CLIENT item_menu=passed offhand=passed cancel=passed actual_network_confirm=passed ritual=passed synced_difficulty=passed native_hp=" + arrived.getMaxHealth()); }
        });
        if (scene == 710) capture(mc, "08-arrived");
        if (scene == 730) server.execute(() -> {
            var stale = new ArrayList<net.minecraft.world.entity.Entity>();
            for (var e : server.getLevel(Level.END).getAllEntities()) if (e instanceof DevourerEntity || e instanceof SummoningRitual) stale.add(e);
            stale.forEach(net.minecraft.world.entity.Entity::discard);
        });
        if (scene == 750) {
            System.out.println("WSDOG_DIFFICULTY_CLIENT completed=" + !failed + " master=" + mc.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));
            mc.stop();
        }
    }
    private static void scale(Minecraft mc, int scale) { mc.options.guiScale().set(scale); mc.resizeGui(); }
    private static void language(Minecraft mc, String language) {
        mc.getLanguageManager().setSelected(language); mc.options.languageCode = language; reloading = true;
        mc.reloadResourcePacks().thenRun(() -> reloading = false);
    }
    private static void press(Minecraft mc, int index) {
        require(mc.gui.screen() instanceof DifficultyScreen, "Missing selection screen at " + scene);
        var buttons = mc.gui.screen().children().stream().filter(e -> e instanceof Button).map(e -> (Button)e).toList();
        buttons.get(index).onPress(null);
    }
    private static void capture(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "difficulty-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {});
    }
    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static void fail(String message) { failed = true; System.err.println("WSDOG_DIFFICULTY_CLIENT FAILED " + message); }
}
