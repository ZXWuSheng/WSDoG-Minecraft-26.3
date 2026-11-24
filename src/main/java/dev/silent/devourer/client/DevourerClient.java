package dev.silent.devourer.client;

import dev.silent.devourer.DevourerMod;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.modlist.DefaultModDisplayInfo;
import net.neoforged.neoforge.client.gui.modlist.ModDisplayInfo;

@Mod(value = DevourerMod.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = DevourerMod.ID, value = Dist.CLIENT)
public final class DevourerClient {
    public DevourerClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        container.registerExtensionPoint(ModDisplayInfo.class, new DefaultModDisplayInfo(container) {
            @Override
            public Component displayName() {
                return Component.translatableWithFallback("wsdog.mod_menu.name", super.displayName().getString());
            }

            @Override
            public Component credits() {
                return Component.translatableWithFallback("wsdog.mod_menu.credits", super.credits().getString());
            }

            @Override
            public Component license() {
                Component license = super.license();
                return Component.translatableWithFallback("wsdog.mod_menu.license", license.getString())
                        .withStyle(license.getStyle());
            }
        });
    }

    @SubscribeEvent
    public static void localizeConfigHeading(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof ConfigurationScreen screen)
                || !(screen.getTitle().getContents() instanceof TranslatableContents title)
                || !"wsdog.configuration.title".equals(title.getKey())) {
            return;
        }

        // NeoForge shares the original translation across mods. Only change the widget on this page.
        for (var listener : event.getListenersList()) {
            if (!(listener instanceof OptionsList options)) continue;
            for (ContainerEventHandler row : options.children()) {
                for (var child : row.children()) {
                    if (child instanceof StringWidget heading
                            && heading.getMessage().getContents() instanceof TranslatableContents text
                            && "neoforge.configuration.uitext.synced".equals(text.getKey())) {
                        heading.setMessage(Component.translatable("wsdog.configuration.synced_options")
                                .withStyle(heading.getMessage().getStyle()));
                        return;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void registerScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(DevourerMod.DIFFICULTY_MENU.get(), DifficultyScreen::new);
    }
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DevourerMod.BOSS.get(), DevourerRenderer::new);
        event.registerEntityRenderer(DevourerMod.SEGMENT.get(), DevourerRenderer::new);
        event.registerEntityRenderer(DevourerMod.HAZARD.get(), CosmicHazardRenderer::new);
        event.registerEntityRenderer(DevourerMod.VOLLEY.get(), LaserVolleyRenderer::new);
        event.registerEntityRenderer(DevourerMod.RITUAL.get(), RitualRenderer::new);
    }
}
