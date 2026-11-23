package dev.silent.devourer.client;

import com.mojang.renderpearl.api.pipeline.*;
import dev.silent.devourer.DevourerMod;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/** Glows test scene depth but never write it, so coplanar layers cannot fight. */
@EventBusSubscriber(modid=DevourerMod.ID,value=Dist.CLIENT)
public final class CosmicRenderTypes {
    private static final RenderPipeline GLOW=RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(DevourerMod.id("pipeline/cosmic_glow"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)).build();
    private static final OitPipelineSet GLOW_OIT=OitPipelineSet.builder(DevourerMod.id("cosmic_glow"),
            RenderPipeline.builder(RenderPipelines.OIT_DEBUG_FILLED_SNIPPET).withShaderDefine("OIT_ADDITIVE")).build();
    private static final RenderPipeline SURFACE=RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(DevourerMod.id("pipeline/cosmic_surface")).withCull(false).build();
    private static final OitPipelineSet SURFACE_OIT=OitPipelineSet.builder(DevourerMod.id("cosmic_surface"),RenderPipeline.builder(RenderPipelines.OIT_DEBUG_FILLED_SNIPPET)).build();
    public static final RenderType ADDITIVE=RenderType.create("devourer_cosmic_glow",RenderSetup.builder(GLOW).setOitPipelines(GLOW_OIT).createRenderSetup());
    static final RenderType RIFT_EDGE = RenderType.create("wsdog_rift_edge", RenderSetup.builder(GLOW)
            .setOitPipelines(GLOW_OIT).setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());
    public static final RenderType SURFACE_TYPE=RenderType.create("wsdog_cosmic_surface",RenderSetup.builder(SURFACE).setOitPipelines(SURFACE_OIT).createRenderSetup());
    @SubscribeEvent public static void register(RegisterRenderPipelinesEvent event){
        event.registerPipeline(GLOW);event.registerOitPipelineSet(GLOW_OIT);
        event.registerPipeline(SURFACE);event.registerOitPipelineSet(SURFACE_OIT);
        registerIris(GLOW,SURFACE);
    }
    /** Optional public Iris API; no Iris classes are linked on a plain client or server. */
    @SuppressWarnings({"unchecked","rawtypes"})
    private static void registerIris(RenderPipeline... pipelines){
        if(!net.neoforged.fml.ModList.get().isLoaded("iris"))return;
        try{
            Class<?> api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<? extends Enum> program=(Class<? extends Enum>)Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            Object instance=api.getMethod("getInstance").invoke(null),basic=Enum.valueOf(program,"BASIC");
            var assign=api.getMethod("assignPipeline",RenderPipeline.class,program);
            for(var pipeline:pipelines)assign.invoke(instance,pipeline,basic);
            Class<? extends Enum> shadow=(Class<? extends Enum>)Class.forName("net.irisshaders.iris.api.v0.IrisShadowProgram");
            var assignShadow=api.getMethod("assignPipelineShadow",RenderPipeline.class,shadow);
            Object lightning=Enum.valueOf(shadow,"SHADOW_LIGHTNING");
            for(var pipeline:pipelines)assignShadow.invoke(instance,pipeline,lightning);
            org.slf4j.LoggerFactory.getLogger(CosmicRenderTypes.class).info("WSDoG cosmic geometry registered with Iris BASIC pipeline");
        }catch(ReflectiveOperationException|LinkageError e){org.slf4j.LoggerFactory.getLogger(CosmicRenderTypes.class).warn("Iris pipeline compatibility registration failed",e);}
    }
    private CosmicRenderTypes(){}
}
