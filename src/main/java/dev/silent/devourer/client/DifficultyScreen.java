package dev.silent.devourer.client;

import dev.silent.devourer.*;
import dev.silent.devourer.menu.DifficultyMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** All plate, sigil and button artwork is authored in the dedicated Blockbench project. */
public final class DifficultyScreen extends AbstractContainerScreen<DifficultyMenu> {
    private BossDifficulty selected = BossDifficulty.NORMAL;
    private boolean submitted, compact;
    private int cardY, cardHeight, detailY, panelWidth, panelHeight, hintY;
    private final long opened = System.nanoTime();
    private long lastFrame = opened;
    private final float[] selectionGlow = {1, 0, 0, 0};
    private float animationTime;

    public DifficultyScreen(DifficultyMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
    @Override protected void init() {
        panelWidth = Math.min(500, width - 8);
        panelHeight = Math.min(300, height - 8);
        compact = panelHeight < 260;
        super.init();
        leftPos = (width - panelWidth) / 2; topPos = (height - panelHeight) / 2;
        // Allocate from the footer upwards: card artwork never borrows the text area.
        // The inward-facing bottom spikes reach source Y=286, not the canvas edge.
        int buttonY = topPos + panelHeight * 286 / 320 - 30;
        hintY = buttonY - 14;
        detailY = compact ? (panelHeight >= 218 ? hintY - 32 : buttonY - 28) : hintY - 52;
        cardY = topPos + (compact ? 42 : 62);
        cardHeight = detailY - 10 - cardY;
        int gap = 4, cardWidth = (panelWidth - 44 - gap * 3) / 4;
        int start = (width - (4 * cardWidth + gap * 3)) / 2;
        for (var tier : BossDifficulty.values()) {
            var card = new ArtButton(start + tier.ordinal() * (cardWidth + gap), cardY, cardWidth, cardHeight,
                    Component.translatable(tier.translation()), b -> selected = tier, tier);
            card.setTooltip(Tooltip.create(Component.translatable(tier.translation() + ".desc")));
            addRenderableWidget(card);
        }
        addRenderableWidget(new ArtButton(width / 2 - 120, buttonY, 88, 24,
                Component.translatable("gui.cancel"), b -> onClose(), null));
        addRenderableWidget(new ArtButton(width / 2 - 26, buttonY, 146, 24,
                Component.translatable("screen.wsdog.confirm"), b -> {
                    if (!submitted && minecraft.gameMode != null) {
                        submitted = true;
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected.ordinal());
                        for (var child : children()) if (child instanceof Button button) button.active = false;
                    }
                }, null));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, 0xB0050816);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        long now = System.nanoTime();
        float dt = Math.min(.1F, (now - lastFrame) / 1_000_000_000F); lastFrame = now;
        boolean quiet = ClientConfig.LOW_FLASH.get();
        animationTime = quiet ? 0 : (now - opened) / 1_000_000_000F;
        for (var tier : BossDifficulty.values()) {
            float target = selected == tier ? 1 : 0;
            selectionGlow[tier.ordinal()] += (target - selectionGlow[tier.ordinal()]) * (quiet ? 1 : 1 - (float)Math.exp(-dt * 10));
        }
        art(g, "panel", leftPos, topPos, panelWidth, panelHeight, 512, 320, -1);
        float t = animationTime;
        if (!quiet) frameLights(g, t);
        centered(g, CosmicNames.gradient(title.getString(), t), width / 2, topPos + (compact ? 24 : 28), panelWidth - 64, -1);
        if (!compact) centered(g, Component.translatable("screen.wsdog.subtitle"), width / 2, topPos + 42, panelWidth - 64, 0xFF9FAFC6);
        var stats = menu.preview(selected);
        int y = detailY;
        if (!compact) {
            centered(g, Component.translatable(selected.translation() + ".desc"), width / 2, y, panelWidth - 64, 0xFFCFC3E1);
            y += 13;
        }
        centered(g, Component.translatable("screen.wsdog.damage", number(stats.head()), number(stats.body()),
                number(stats.fireball()), number(stats.laser())), width / 2, y, panelWidth - 48, 0xFFB8D8E5);
        centered(g, Component.translatable("screen.wsdog.defense", number(stats.bodyTaken() * 100), number(stats.burn())),
                width / 2, y + 12, panelWidth - 48, 0xFFB5A4C9);
        if (!compact && panelHeight >= 260)
            centered(g, Component.translatable("screen.wsdog.phase", number(selected.phaseTwoDamageMultiplier()),
                    number(selected.phaseTwoBurnMultiplier())), width / 2, y + 24, panelWidth - 48, 0xFF8496AE);
        for (var renderable : renderables) renderable.extractRenderState(g, mouseX, mouseY, partial);
        if (panelHeight >= 218) centered(g, Component.translatable("screen.wsdog.ritual"), width / 2, hintY, panelWidth - 48, 0xFF829BB1);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int x, int y) { }
    private void centered(GuiGraphicsExtractor g, Component text, int x, int y, int available, int color) {
        float scale = Math.min(1F, available / (float)Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y); g.pose().scale(scale, scale);
        g.centeredText(font, text, 0, 0, color);
        g.pose().popMatrix();
    }
    private void frameLights(GuiGraphicsExtractor g, float time) {
        // Tiny travelling engravings follow the plates; no flash across the reading area.
        for (int i = 0; i < 12; i++) {
            float light = (float)Math.pow(Math.max(0, Math.sin(time * 1.6 - i * .65)), 7);
            int alpha = (int)(light * 145), x = leftPos + Math.round((40 + i * 39) * panelWidth / 512F);
            int top = topPos + Math.round(19 * panelHeight / 320F), bottom = topPos + Math.round(301 * panelHeight / 320F);
            for (int p = -3; p <= 3; p++) {
                int rise = Math.abs(p) / 2;
                g.fill(x + p, top + rise, x + p + 1, top + rise + 1, (alpha << 24) | 0x8DDFEC);
                g.fill(x - p, bottom - rise, x - p + 1, bottom - rise + 1, (alpha << 24) | 0xD69BEF);
            }
        }
    }
    private static String number(float value) { return value == (int) value ? Integer.toString((int) value) : String.format(java.util.Locale.ROOT, "%.2f", value).replaceAll("\\.?0+$", ""); }
    private static void art(GuiGraphicsExtractor g, String name, int x, int y, int w, int h, int tw, int th, int tint) {
        g.blit(RenderPipelines.GUI_TEXTURED, DevourerMod.id("textures/gui/difficulty/" + name + ".png"),
                x, y, 0, 0, w, h, tw, th, tw, th, tint);
    }
    private final class ArtButton extends Button {
        private final BossDifficulty tier;
        ArtButton(int x, int y, int w, int h, Component name, OnPress action, BossDifficulty tier) {
            super(x, y, w, h, name, action, DEFAULT_NARRATION); this.tier = tier;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
            boolean focus = isHoveredOrFocused();
            if (tier == null) {
                art(g, focus ? "button_hover" : "button", getX(), getY(), getWidth(), getHeight(), 208, 36, active ? -1 : 0xFF8B829E);
                g.centeredText(font, getMessage(), getX() + getWidth() / 2, getY() + 8, focus ? -1 : 0xFFD1CCE6);
                return;
            }
            boolean chosen = selected == tier;
            art(g, "card", getX(), getY(), getWidth(), getHeight(), 112, 144, -1);
            float strength = Math.max(selectionGlow[tier.ordinal()], focus ? .35F : 0);
            if (strength > .005F) art(g, "card_selected", getX(), getY(), getWidth(), getHeight(), 112, 144, ((int)(strength * 255) << 24) | 0xFFFFFF);
            int label = getY() + getHeight() - 30;
            int iconTop = getY() + 6;
            int icon = Math.max(1, Math.min(64, Math.min(getWidth() - 16, label - iconTop - 4)));
            int iconX = getX() + (getWidth() - icon) / 2;
            DifficultyLightning.submit(g, iconX, iconTop, icon, tier.ordinal(), animationTime,
                    strength, ClientConfig.LOW_FLASH.get());
            art(g, "sigil_" + tier.ordinal(), iconX, iconTop, icon, icon, 80, 80, -1);
            centered(g, chosen ? CosmicNames.gradient(getMessage().getString(), animationTime) : getMessage(),
                    getX() + getWidth() / 2, label, getWidth() - 16, chosen ? 0xFFB9F7ED : 0xFFD6C6EC);
            centered(g, Component.literal(number(menu.preview(tier).health()) + " HP"), getX() + getWidth() / 2, label + 12, getWidth() - 16, 0xFFADBDD3);
            if (chosen && !ClientConfig.LOW_FLASH.get()) {
                float time = (System.nanoTime() - opened) / 1_000_000_000F;
                int yp = getY() + 8 + (int)((.5 + .5 * Math.sin(time * 1.3)) * (getHeight() - 19));
                g.fill(getX() + 3, yp, getX() + 4, yp + 3, 0xBF9CE4F1);
                g.fill(getX() + getWidth() - 4, getY() + getHeight() - (yp - getY()) - 3,
                        getX() + getWidth() - 3, getY() + getHeight() - (yp - getY()), 0xBFD8A6F6);
            }
            if (focus) g.fill(getX() + 12, getY() + getHeight() - 4, getX() + getWidth() - 12, getY() + getHeight() - 3, 0xFFA5C1E8);
        }
    }
}
