package dev.silent.devourer.client;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.util.*;
import org.joml.Matrix3x2f;

/** A stable fracture shape whose opacity recedes from inner tips towards the screen edges. */
final class ScreenFracture {
    static void submit(GuiGraphicsExtractor gui,float strength,float fade){
        int w=gui.guiWidth(),h=gui.guiHeight();
        gui.submitGuiElementRenderState(new Mesh(new Matrix3x2f(gui.pose()),new ScreenRectangle(0,0,w,h).transformMaxBounds(gui.pose()),gui.peekScissorStack(),w,h,strength,fade));
    }
    private record Mesh(Matrix3x2f pose,ScreenRectangle bounds,ScreenRectangle scissorArea,int w,int h,float strength,float fade) implements GuiElementRenderState {
        public RenderPipeline pipeline(){return RenderPipelines.GUI;}
        public TextureSetup textureSetup(){return TextureSetup.noTexture();}
        public void buildVertices(VertexConsumer out){
            var random=RandomSource.create(765481);
            for(int i=0;i<8;i++){
                float x=i%2==0?0:w,y=random.nextFloat()*h,sign=i%2==0?1:-1;
                for(int j=0;j<4;j++){
                    float nx=x+sign*w*.018F*(.5F+random.nextFloat())*strength,ny=y+(random.nextFloat()-.5F)*h*.12F;
                    float dx=nx-x,dy=ny-y,length=(float)Math.hypot(dx,dy),sx=-dy/length,sy=dx/length;
                    int a=(int)(170*opacity(j/4F)),b=(int)(170*opacity((j+1)/4F));
                    quad(out,x,y,nx,ny,sx*2,sy*2,(a/2<<24)|0x7B1DAB,(b/2<<24)|0x7B1DAB);
                    quad(out,x,y,nx,ny,sx*.5F,sy*.5F,(a<<24)|0xF8D9FF,(b<<24)|0xF8D9FF);
                    x=nx;y=ny;
                }
            }
        }
        private float opacity(float depth){float t=Mth.clamp((fade-(1-depth)*.75F)/.25F,0,1);return 1-t*t*(3-2*t);}
        private void quad(VertexConsumer v,float x,float y,float nx,float ny,float sx,float sy,int a,int b){
            v.addVertexWith2DPose(pose,x-sx,y-sy).setColor(a);v.addVertexWith2DPose(pose,x+sx,y+sy).setColor(a);
            v.addVertexWith2DPose(pose,nx+sx,ny+sy).setColor(b);v.addVertexWith2DPose(pose,nx-sx,ny-sy).setColor(b);
        }
    }
}
