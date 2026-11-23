package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.silent.devourer.entity.CosmicHazard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;

/** First-person glass fractures. Already exposed joints keep their screen coordinates at every strength. */
final class ScreenFracture {
    private record Knot(int parent, int tick, int x, int y) {}
    private static final Knot[] UPPER = {
            new Knot(-1,0,-2,0),new Knot(0,2,12,8),new Knot(1,5,21,5),new Knot(2,9,34,16),
            new Knot(2,14,24,-5),new Knot(3,23,44,14),new Knot(5,27,54,25),new Knot(4,30,34,-11),
            new Knot(3,33,36,27),new Knot(6,63,63,22),new Knot(9,67,75,33),
            new Knot(8,65,46,36),new Knot(10,74,85,31),new Knot(6,77,53,37)
    };
    private static final Knot[] LOWER = {
            new Knot(-1,0,-2,0),new Knot(0,3,9,-6),new Knot(1,7,21,-4),new Knot(2,12,25,-13),
            new Knot(2,22,31,2),new Knot(4,26,42,0),new Knot(3,30,40,-18),new Knot(6,34,43,-27),
            new Knot(5,62,55,8),new Knot(8,68,69,4),new Knot(6,65,53,-15),new Knot(9,73,77,11)
    };
    // Four hairlines from the earlier glass pattern, fixed at their drawn positions.
    private record GlassVein(boolean right, float anchor, int delay, Knot[] path) {}
    private static final GlassVein[] GLASS = {
            new GlassVein(false,.75F,8, hairline(11,-12,31,-13,43,0,58,8)),
            new GlassVein(true,.30F,24, hairline(10,12,34,13,43,31,67,27)),
            new GlassVein(false,.25F,56, hairline(19,19,35,36,51,30,60,47)),
            new GlassVein(true,.94F,63, hairline(15,-5,26,6,49,4,65,-17))
    };
    private static Knot[] hairline(int x1,int y1,int x2,int y2,int x3,int y3,int x4,int y4) {
        return new Knot[]{new Knot(-1,0,-2,0),new Knot(0,3,x1,y1),new Knot(1,7,x2,y2),
                new Knot(2,11,x3,y3),new Knot(3,15,x4,y4)};
    }

    static void draw(Minecraft mc, GuiGraphicsExtractor gui, float partial, float intensity, boolean phaseTwo, boolean quiet) {
        if (!mc.options.getCameraType().isFirstPerson() || mc.gui.hud.isHidden() || !mc.player.isAlive()) return;
        double clock=0, opacity=0, retreat=0;
        int priority=0;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof CosmicHazard fx)) continue;
            double age=fx.age()+partial, t, visibility, range, release=0;
            int rank;
            switch (fx.kind()) {
                case CosmicHazard.VORTEX -> {
                    if (fx.sealedAt()<0) continue;
                    t=age-fx.sealedAt()-110; visibility=1; range=155; rank=3;
                }
                case CosmicHazard.PHASE_BREAK -> {
                    t=78+age; release=RiftMesh.ease(3,29,age); visibility=1-release*.5; range=155; rank=4;
                }
                case CosmicHazard.RIFT -> {
                    if (!phaseTwo) continue;
                    t=Math.min(68,age*2.5); release=RiftMesh.ease(22,48,age); visibility=.76*(1-release); range=78; rank=2;
                }
                case CosmicHazard.CHARGE_BURST -> {
                    if (!fx.phaseTwoWake()) continue;
                    t=Math.min(28,age*3); visibility=.52*(1-RiftMesh.ease(7,17,age)); range=56; rank=1;
                }
                default -> {continue;}
            }
            if (t<=0 || release>=1 || rank<priority) continue;
            visibility *= 1-RiftMesh.ease(range*.42,range,mc.player.distanceTo(fx));
            if (visibility<=.015 || (rank==priority && visibility<=opacity)) continue;
            clock=t; opacity=visibility; retreat=release; priority=rank;
        }
        if (priority==0) return;
        int w=gui.guiWidth(), h=gui.guiHeight();
        gui.submitGuiElementRenderState(new Mesh(new Matrix3x2f(gui.pose()),
                new ScreenRectangle(0,0,w,h).transformMaxBounds(gui.pose()),gui.peekScissorStack(),
                w,h,(float)clock,(float)opacity*intensity*(quiet ? .60F : 1),(float)retreat,priority>=3,quiet));
    }

    private record Mesh(Matrix3x2f pose, ScreenRectangle bounds, ScreenRectangle scissorArea, int w, int h,
                        float time, float alpha, float retreat, boolean transition, boolean quiet) implements GuiElementRenderState {
        public RenderPipeline pipeline(){return RenderPipelines.GUI;}
        public TextureSetup textureSetup(){return TextureSetup.noTexture();}
        public void buildVertices(VertexConsumer out) {
            for(int i=0;i<(transition ? GLASS.length : 2);i++) {
                GlassVein vein=GLASS[i];
                fault(out,vein.path,vein.right,vein.anchor,1,vein.delay,0xF8D9FF,true);
            }
            fault(out,UPPER,false,.27F,1,0,0xA9E6EF,false);
            fault(out,LOWER,true,.68F,1,3,0xE6AEDE,false);
            if (transition) {
                fault(out,LOWER,true,.22F,-.73F,20,0xBDC9F0,false);
                fault(out,UPPER,false,.79F,-.65F,58,0xD7B5E8,false);
            }
        }
        private void fault(VertexConsumer out,Knot[] path,boolean right,float yAnchor,float yScale,int delay,int tint,boolean hairline) {
            float unit=Math.min(w/640F,h/360F), x0=right?w:0, xScale=right?-unit:unit;
            for(int i=1;i<path.length;i++) {
                Knot b=path[i], a=path[b.parent];
                float local=time-delay;
                float start=Math.max(a.tick,b.tick-4);
                if (local<=start)continue;
                float f=(float)RiftMesh.ease(start,b.tick,local);
                float ax=x0+a.x*xScale, ay=h*yAnchor+a.y*unit*yScale;
                float bx=x0+Mth.lerp(f,a.x,b.x)*xScale, by=h*yAnchor+Mth.lerp(f,a.y,b.y)*unit*yScale;
                float dx=bx-ax,dy=by-ay,length=(float)Math.hypot(dx,dy);
                if(length<.01F)continue;
                float taper=1-.54F*b.x/85F, sx=-dy/length*unit*taper, sy=dx/length*unit*taper;
                float hot=quiet ? 0 : 1-(float)RiftMesh.ease(b.tick,b.tick+7,local);
                double startFade=.64*(1-Mth.clamp((a.x+b.x)/170F,0,1));
                float light=alpha*(float)(1-RiftMesh.ease(startFade,startFade+.36,retreat));
                if(hairline) {
                    stroke(out,ax,ay,bx,by,sx*1.8F,sy*1.8F,0x7B1DAB,70*light);
                    stroke(out,ax,ay,bx,by,sx*.42F,sy*.42F,tint,144*light);
                } else {
                    stroke(out,ax,ay,bx,by,sx*1.1F,sy*1.1F,0x27243E,140*light);
                    stroke(out,ax+sx*.45F,ay+sy*.45F,bx+sx*.45F,by+sy*.45F,sx*.46F,sy*.46F,tint,(175+55*hot)*light);
                    if (hot>0)stroke(out,Mth.lerp(.68F,ax,bx),Mth.lerp(.68F,ay,by),bx,by,sx*.51F,sy*.51F,0xEDFAFF,175*hot*light);
                }
            }
        }
        private void stroke(VertexConsumer v,float ax,float ay,float bx,float by,float sx,float sy,int tint,float opacity) {
            int color=(int)opacity<<24 | tint;
            v.addVertexWith2DPose(pose,ax-sx,ay-sy).setColor(color);
            v.addVertexWith2DPose(pose,ax+sx,ay+sy).setColor(color);
            v.addVertexWith2DPose(pose,bx+sx*.76F,by+sy*.76F).setColor(color);
            v.addVertexWith2DPose(pose,bx-sx*.76F,by-sy*.76F).setColor(color);
        }
    }
    private ScreenFracture() {}
}
