package dev.silent.devourer.client;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;

/** One textured mesh plus one energy mesh, replacing hundreds of GUI/scissor objects. */
final class HudEnergy {
    static void submit(GuiGraphicsExtractor g,Identifier texture,int x,int y,int w,int h,float health,float time,float style,float pulse,boolean quiet){
        var t=Minecraft.getInstance().getTextureManager().getTexture(texture);
        var bounds=new ScreenRectangle(x,y,w,h).transformMaxBounds(g.pose());
        g.submitGuiElementRenderState(new Mesh(RenderPipelines.GUI_TEXTURED,TextureSetup.singleTexture(t.getTextureView(),t.getSampler()),new Matrix3x2f(g.pose()),bounds,g.peekScissorStack(),x,y,w,h,health,time,style,pulse,false,quiet));
        if(!quiet)g.submitGuiElementRenderState(new Mesh(RenderPipelines.GUI,TextureSetup.noTexture(),new Matrix3x2f(g.pose()),bounds,g.peekScissorStack(),x,y,w,h,health,time,style,pulse,true,false));
    }
    private record Mesh(RenderPipeline pipeline,TextureSetup textureSetup,Matrix3x2f pose,ScreenRectangle bounds,ScreenRectangle scissorArea,
                        int x,int y,int w,int h,float health,float time,float style,float pulse,boolean glow,boolean quiet) implements GuiElementRenderState {
        @Override public void buildVertices(VertexConsumer out){
            if(!glow){
                for(int i=0;i<40;i++){
                    float a=i/40F,b=Math.min(health,(i+1)/40F);if(a>=health)break;
                    float u0=(87+385*a)/512F,u1=(87+385*b)/512F;
                    int c0=purple(a),c1=purple(b);
                    vertex(out,x+w*u0,y,u0,0,c0);vertex(out,x+w*u0,y+h,u0,1,c0);
                    vertex(out,x+w*u1,y+h,u1,1,c1);vertex(out,x+w*u1,y,u1,0,c1);
                }
            }else{
                float end=Math.min(health,.966F),left=x+w*87/512F,span=w*385/512F;
                for(int thread=0;thread<3;thread++)for(int i=0;i<64;i++){
                    float a=i/64F,b=Math.min(end,(i+1)/64F);if(a>=end)break;
                    float ya=y+h*(49+(float)Math.sin(a*17-time*(1.8+thread*.35)+thread*2)*4)/96F;
                    float yb=y+h*(49+(float)Math.sin(b*17-time*(1.8+thread*.35)+thread*2)*4)/96F;
                    float hot=(float)Math.pow(Math.max(0,Math.cos(a*9-time*2.3-thread)),8);
                    int color=((int)(50+hot*130+pulse*40)<<24)|(thread==0?0xA8FFF0:thread==1?0xEB98FF:0xC7CAFF);
                    float width=(.35F+hot*.7F+pulse*.3F)*h/48F;
                    plain(out,left+span*a,ya-width,color);plain(out,left+span*a,ya+width,color);plain(out,left+span*b,yb+width,color);plain(out,left+span*b,yb-width,color);
                }
                for(int i=0;i<14;i++){
                    float u=(i*.0714286F+time*(.045F+i*.001F))%1;if(u>end)continue;
                    float px=left+u*span,py=y+h*(46+(float)Math.sin(time+i*2.4)*6)/96F;
                    float radius=(i%4==0?1.1F:.55F)*h/48F;int color=0xBBD9F8FF;
                    plain(out,px-radius,py,color);plain(out,px,py+radius,color);plain(out,px+radius,py,color);plain(out,px,py-radius,color);
                }
            }
        }
        private int purple(float u){float v=Mth.clamp(.1F+(.5F+.5F*Mth.sin(u*9-time*1.35F))*.7F+style*.43F,0,1);return ((int)(255*v)<<24)|0xFFFFFF;}
        private void vertex(VertexConsumer b,float x,float y,float u,float v,int c){b.addVertexWith2DPose(pose,x,y).setUv(u,v).setColor(c);}
        private void plain(VertexConsumer b,float x,float y,int c){b.addVertexWith2DPose(pose,x,y).setColor(c);}
    }
}
