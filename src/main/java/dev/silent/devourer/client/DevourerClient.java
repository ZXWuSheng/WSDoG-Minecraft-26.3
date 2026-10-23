package dev.silent.devourer.client;

import dev.silent.devourer.DevourerMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = DevourerMod.ID, value = Dist.CLIENT)
public final class DevourerClient {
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
