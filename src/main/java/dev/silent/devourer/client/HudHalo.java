package dev.silent.devourer.client;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;

/** Sparse travelling sparks around the armour tips, in a single GUI batch. */
final class HudHalo {
    static void submit(GuiGraphicsExtractor gui,int x,int y,int w,int h,float time,float style,float pulse){
        gui.submitGuiElementRenderState(new Mesh(new Matrix3x2f(gui.pose()),new ScreenRectangle(x-3,y-3,w+6,h+6).transformMaxBounds(gui.pose()),gui.peekScissorStack(),x,y,w,h,time,style,pulse));
    }
    private record Mesh(Matrix3x2f pose,ScreenRectangle bounds,ScreenRectangle scissorArea,int x,int y,int w,int h,float time,float style,float pulse) implements GuiElementRenderState {
        public RenderPipeline pipeline(){return RenderPipelines.GUI;}
        public TextureSetup textureSetup(){return TextureSetup.noTexture();}
        private static final float[] TIPS={138,203,273,343,410,453};
        public void buildVertices(VertexConsumer v){
            int tint=style>.5F?0xD295FF:0x9AFFF0;
            for(int stream=0;stream<4;stream++){
                float u=(time*.11F+stream*.25F)%1;boolean top=stream%2==0;
                for(int tail=12;tail>=0;tail--){
                    float pos=u-tail*.004F;if(pos<0)continue;
                    float sx=106+355*pos,sy=top?15:78;
                    sy+=(float)Math.sin(pos*15+stream)*3;
                    float alpha=(1-tail/13F)*(.5F+.5F*(float)Math.sin(u*Math.PI));
                    dot(v,x+w*sx/512F,y+h*sy/96F,(.35F+alpha*.4F)*h/48F,((int)(alpha*130)<<24)|tint);
                }
            }
            for(int i=0;i<TIPS.length;i++){
                float power=(float)Math.pow(Math.max(0,Math.sin(time*1.1-i*.85)),10)+pulse*.45F;
                if(power<.08F)continue;
                float px=x+w*TIPS[i]/512F,py=y+h*(i%2==0?12:80)/96F;
                star(v,px,py,(1+power*2)*h/48F,((int)(Math.min(1,power)*200)<<24)|tint);
            }
            float cx=x+w*481/512F,cy=y+h*49/96F;
            for(int i=0;i<3;i++){
                double a=time*.85+i*Math.PI*2/3;float radius=(5+pulse*3)*h/48F;
                dot(v,cx+(float)Math.cos(a)*radius,cy+(float)Math.sin(a)*radius*.75F,.65F*h/48F,0x90D4BEFF);
            }
        }
        private void star(VertexConsumer v,float x,float y,float r,int c){quad(v,x-r,y-.3F,x+r,y+.3F,c);quad(v,x-.3F,y-r,x+.3F,y+r,c);dot(v,x,y,r*.35F,0xCCF4E8FF);}
        private void dot(VertexConsumer v,float x,float y,float r,int c){v.addVertexWith2DPose(pose,x-r,y).setColor(c);v.addVertexWith2DPose(pose,x,y+r).setColor(c);v.addVertexWith2DPose(pose,x+r,y).setColor(c);v.addVertexWith2DPose(pose,x,y-r).setColor(c);}
        private void quad(VertexConsumer v,float x,float y,float r,float b,int c){v.addVertexWith2DPose(pose,x,y).setColor(c);v.addVertexWith2DPose(pose,x,b).setColor(c);v.addVertexWith2DPose(pose,r,b).setColor(c);v.addVertexWith2DPose(pose,r,y).setColor(c);}
    }
}
