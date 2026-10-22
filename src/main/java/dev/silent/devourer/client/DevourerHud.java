package dev.silent.devourer.client;

import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import java.util.WeakHashMap;

/** Blockbench v5 art: curved, matching masks for the empty slot and both energy layers. */
@EventBusSubscriber(modid = DevourerMod.ID, value = Dist.CLIENT)
public final class DevourerHud {
    private static final Identifier FRAME = texture("frame"), EMPTY = texture("empty"),
            BLUE = texture("energy_blue"), PURPLE = texture("energy_purple"), CRACKS = texture("cracks");
    private static final WeakHashMap<LerpingBossEvent, Animation> ANIMATIONS = new WeakHashMap<>();
    // Short plate engravings in the approved 512 x 96 artwork, not a top-edge stripe.
    private static final int[][][] ENGRAVINGS = {
            {{108,26},{120,25},{133,30}}, {{177,25},{192,27},{186,30}},
            {{245,24},{255,24},{261,29}}, {{314,25},{329,22},{333,27}},
            {{381,27},{394,29},{391,32}}, {{444,30},{455,34}},
            {{111,64},{125,68}}, {{173,64},{189,68}}, {{240,64},{256,67}},
            {{314,64},{329,70}}, {{381,64},{396,69}}, {{444,65},{455,67}}
    };

    @SubscribeEvent public static void bossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !ClientConfig.CUSTOM_BAR.get()) return;
        DevourerEntity boss = null;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof DevourerEntity candidate && candidate.getUUID().equals(event.getBossEvent().getId())) {
                boss = candidate; break;
            }
        }
        if (boss == null) return;
        event.setCanceled(true);
        var g = event.getGuiGraphics();
        int width = Math.min(380, g.guiWidth() - 24), height = Math.round(width * 96F / 512 * .68F);
        float scale = width / 512F, vertical = height / 96F;
        // The approved head keeps its aspect ratio when the body is flattened.
        // Its narrower draw leaves unused space on the left of the 512px canvas;
        // center the visible frame, rather than centering that padded canvas.
        int split = Math.round(width * 99 / 512F), headWidth = Math.round(height * 99 / 96F);
        // Nontransparent artwork spans source x=[3,504); account for both margins.
        float frameLeft = split - headWidth + headWidth * 3 / 99F;
        float frameRight = split + (width - split) * (504 - 99) / 413F;
        int x = Math.round((g.guiWidth() - frameLeft - frameRight) / 2F), y = event.getY() - 3;
        event.setIncrement(height + 16);
        int left = x + Math.round(87 * scale), right = x + Math.round(472 * scale);
        int top = y + Math.round(38 * vertical), bottom = y + Math.round(61 * vertical);
        // LerpingBossEvent uses wall time and would keep draining through pause.
        float progress = Mth.clamp(boss.battleHealth() / Math.max(1, boss.battleMaxHealth()), 0, 1);
        boolean transforming = boss.phase() == DevourerEntity.Phase.TRANSITION;
        float targetStyle = boss.stage() > 2 ? 2 : boss.stage() > 1 ? 1 : transforming ? .85F : 0;
        double clock = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var state = ANIMATIONS.get(event.getBossEvent());
        if (state == null) {
            state = new Animation(progress, targetStyle, clock);
            ANIMATIONS.put(event.getBossEvent(), state);
        }
        state.update(progress, targetStyle, clock, mc.isPaused());
        boolean quiet = ClientConfig.LOW_FLASH.get();
        float time = quiet ? 0 : state.time, style = state.style;
        int filled = Math.round((right - left) * state.front), delayed = Math.round((right - left) * state.trail);
        blit(g, EMPTY, x, y, width, height, -1);
        // Every fill layer uses the same curved aperture, including the rightmost tip.
        if (delayed > filled) {
            g.enableScissor(left + filled, y, left + delayed, y + height);
            blit(g, PURPLE, x, y, width, height, 0xCFFF7DB1);
            g.disableScissor();
        }
        if (filled > 0) {
            g.enableScissor(left, y, left + filled, y + height);
            blit(g, BLUE, x, y, width, height, -1);
            g.disableScissor();
            HudEnergy.submit(g,PURPLE,x,y,width,height,state.front,time,style,state.pulse,quiet);
        }
        int metal = blend(0xFFFFFF, 0xDCC4FF, Math.min(1, style));
        metal = blend(metal, 0xF4AEEB, Math.max(0, style - 1) * .6F);
        frame(g,x,y,width,height,0xFF000000|metal);
        if (style > .05F) {
            float opacity = Math.min(1, style * .42F + Math.max(0, style - 1) * .5F);
            if (!quiet) opacity *= .78F + .22F * (.5F + .5F * Mth.sin(time * 2));
            blit(g, CRACKS, x, y, width, height, ((int)(opacity * 255) << 24) | 0xFFFFFF);
        }
        frameLights(g, x, y, scale, vertical, state, quiet);
        if(!quiet)HudHalo.submit(g,x,y,width,height,time,style,state.pulse);
        int center = g.guiWidth() / 2;
        g.centeredText(mc.font, CosmicNames.gradient(event.getBossEvent().getName().getString(),time), center, y - 3, 0xFFE7DEF5);
        String health = Math.round(boss.battleHealth()) + " / " + Math.round(boss.battleMaxHealth());
        g.centeredText(mc.font, Component.literal(health), center, top + Math.max(0, (bottom - top - 8) / 2), 0xFFFFFFFF);
        for (float threshold : new float[] {.65F, .25F}) {
            int mark = left + Math.round((right - left) * threshold);
            g.fill(mark, bottom + 1, mark + 1, bottom + 3, 0xFFD0B8EF);
        }
    }

    private static void frameLights(GuiGraphicsExtractor g, int x, int y, float scale, float vertical, Animation state, boolean quiet) {
        float time = quiet ? 0 : state.time;
        int color = blend(0x77EADB, 0xDC8CF6, Math.min(1, state.style));
        if (!quiet) for (int i = 0; i < ENGRAVINGS.length; i++) {
            float shine = (float)Math.pow(Math.max(0, Math.sin(time * 1.6 - i * .65)), 7);
            if (shine < .04F) continue;
            int[][] points = ENGRAVINGS[i];
            for (int p = 1; p < points.length; p++) {
                int[] a = points[p - 1], b = points[p];
                int steps = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
                for (int k = 0; k <= steps; k += 2) {
                    int px = x + Math.round(Mth.lerp(k / (float)steps, a[0], b[0]) * scale);
                    int py = y + Math.round(Mth.lerp(k / (float)steps, a[1], b[1]) * vertical);
                    g.fill(px, py, px + 1, py + 1, ((int)(Math.min(1,shine+state.pulse*.3F) * 205) << 24) | color);
                }
            }
        }
        for (int[] gem : new int[][] {{120,30},{247,30},{386,30},{481,49}}) {
            float breath = quiet ? .3F : .45F + .25F * Mth.sin(time * 1.8F - gem[0] * .014F);
            int gx = x + Math.round(gem[0] * scale), gy = y + Math.round(gem[1] * vertical);
            int alpha = (int)(Math.min(.95F, breath + (quiet ? 0 : state.pulse * .2F)) * 200);
            g.fill(gx - 1, gy - 2, gx + 1, gy + 2, (alpha << 24) | color);
            g.fill(gx - 2, gy - 1, gx + 2, gy + 1, ((alpha / 2) << 24) | color);
        }
    }

    private static void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,int color){
        int split=Math.round(w*99/512F),headW=Math.round(h*99/96F);
        g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x+split-headW,y,0,0,headW,h,99,96,512,96,color);
        g.blit(RenderPipelines.GUI_TEXTURED,FRAME,x+split,y,99,0,w-split,h,413,96,512,96,color);
    }
    private static Identifier texture(String suffix) { return DevourerMod.id("textures/gui/devourer_" + suffix + ".png"); }
    private static void blit(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, w, h, 512, 96, 512, 96, color);
    }
    private static int blend(int a, int b, float t) {
        int rgb = 0;
        for (int shift : new int[] {0,8,16}) rgb |= (int)Mth.lerp(t, (a >>> shift) & 255, (b >>> shift) & 255) << shift;
        return rgb;
    }
    private static final class Animation {
        float front, trail, lastHealth, style, lastStyle, time, hold, hit, pulse;
        double clock;
        Animation(float health, float style, double clock) {
            front = trail = lastHealth = health; this.style = lastStyle = style; this.clock = clock;
        }
        void update(float health, float targetStyle, double now, boolean paused) {
            float dt = paused ? 0 : Mth.clamp((float)((now - clock) / 20), 0, .1F);
            clock = now;
            if (paused) return;
            if (health < lastHealth - .0001F) { hold = .45F; hit = 1; }
            if (targetStyle != lastStyle) pulse = 1;
            front += (health - front) * (1 - (float)Math.exp(-dt * 18));
            if (Math.abs(front - health) < .0001F) front = health;
            hold = Math.max(0, hold - dt);
            trail = Math.max(front, hold > 0 ? trail : trail - dt * .28F);
            style += (targetStyle - style) * (1 - (float)Math.exp(-dt * 1.8));
            hit = Math.max(0, hit - dt * 2.5F); pulse = Math.max(0, pulse - dt * .65F);
            time = (time + dt) % 600; lastHealth = health; lastStyle = targetStyle;
        }
    }
}
