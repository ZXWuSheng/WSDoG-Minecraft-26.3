package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.SummoningRitual;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.util.Mth;

public final class RitualRenderer extends EntityRenderer<SummoningRitual,RitualRenderer.State> {
    private final ItemModelResolver resolver;
    public RitualRenderer(EntityRendererProvider.Context context){super(context);resolver=context.getItemModelResolver();}
    @Override public State createRenderState(){return new State();}
    @Override protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(SummoningRitual e,float partial){return e.getBoundingBox().inflate(8);}
    @Override public void extractRenderState(SummoningRitual entity,State s,float partial){
        super.extractRenderState(entity,s,partial);s.age=entity.age()+partial;
        resolver.updateForNonLiving(s.item,DevourerMod.COSMIC_WORM.toStack(),ItemDisplayContext.GROUND,entity);
    }
    @Override public void submit(State s,PoseStack p,SubmitNodeCollector c,CameraRenderState camera){
        if(s.age>=110)return;float t=Mth.clamp(s.age/110,0,1),ease=t*t*(3-2*t);
        p.pushPose();p.translate(Math.cos(s.age*.14)*.9*t,1+4.5*ease,Math.sin(s.age*.14)*.9*t);
        p.rotateDegrees(Axis.YP,s.age*6);p.rotateDegrees(Axis.XP,s.age*3);
        float scale=1.25F*(1-Mth.clamp((t-.9F)/.1F,0,1));p.scale(scale,scale,scale);
        s.item.submit(p,c,0xF000F0,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,0);p.popPose();
    }
    public static final class State extends EntityRenderState {float age;final ItemStackRenderState item=new ItemStackRenderState();}
}
