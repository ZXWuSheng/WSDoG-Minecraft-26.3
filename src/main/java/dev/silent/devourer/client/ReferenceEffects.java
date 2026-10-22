package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.combat.ReferenceFight;
import dev.silent.devourer.entity.CosmicHazard;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Procedural world geometry for the reference vortex, tears, warp rings and cubic fireballs. */
final class ReferenceEffects {
    static void submit(CosmicHazardRenderer.State s,PoseStack pose,SubmitNodeCollector collector) {
        if(s.kind==CosmicHazard.FIREBALL){fireball(s,pose,collector);return;}
        if(s.kind==CosmicHazard.DEATH_PUFF){
            var rng=RandomSource.create(s.seed);float t=s.age/s.lifetime;
            for(int i=0;i<12;i++){
                Vec3 d=new Vec3(rng.nextDouble()*2-1,rng.nextDouble()*2-1,rng.nextDouble()*2-1).normalize();float size=(.5F+rng.nextFloat())*(1-t);
                pose.pushPose();pose.translate(d.x*t*7,d.y*t*7,d.z*t*7);pose.rotateDegrees(Axis.YP,s.age*3+i*20);cubePair(pose,collector,size,size*1.7F,i%3==0?0x72DDF7:0xA057E8,(int)(200*(1-t)),(int)(80*(1-t)));pose.popPose();
            }return;
        }
        pose.pushPose();
        if(s.kind==CosmicHazard.CHARGE_RING||s.kind==CosmicHazard.CHARGE_BURST) {
            Vec3 direction=s.direction.lengthSqr()<1e-6?new Vec3(0,1,0):s.direction.normalize();
            pose.rotate(new Quaternionf().rotationTo(0,1,0,(float)direction.x,(float)direction.y,(float)direction.z));
        }
        collector.submitCustomGeometry(pose,CosmicRenderTypes.SURFACE_TYPE,(p,b)->draw(s,p,b,false));
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,b)->draw(s,p,b,true));
        pose.popPose();
    }
    private static void draw(CosmicHazardRenderer.State s,PoseStack.Pose p,VertexConsumer b,boolean glow) {
        float age=s.age,remaining=s.lifetime-age,fade=Mth.clamp(remaining/10F,0,1);
        if(s.kind==CosmicHazard.VORTEX) {
            float grow=Mth.clamp(age/30,0,1);grow=grow*grow*(3-2*grow);float envelope=grow*fade*fade;
            if(!glow) {
                for(int ring=0;ring<7;ring++) {float f=(ring+.5F)/7;ring(p,b,30*envelope*f,30*envelope*.6F/7*1.6F,0x160824,(int)(235*Math.sin(Math.PI*Math.min(f*1.15,1))*envelope),64,age*.045F);}
            } else {
                for(int arm=0;arm<4;arm++) {
                    Vec3 last=Vec3.ZERO;
                    for(int step=1;step<=22;step++) {
                        float f=step/22F;double a=arm*Math.PI/2+age*.045*1.6+f*Math.PI*2.6,r=30*envelope*Math.pow(f,.75);
                        Vec3 next=new Vec3(Math.cos(a)*r,0,Math.sin(a)*r);
                        int rgb=((int)(255*(1-f*.55))<<16)|((int)(60+40*(1-f))<<8)|255;
                        softLine(p,b,last,next,.5F+2.4F*(1-f)*envelope,rgb,(int)(150*envelope*(.35+.65*(1-f))));last=next;
                    }
                }
                softDisc(p,b,30*envelope*.95F,0xC85AFF,(int)(90*envelope));softDisc(p,b,30*envelope*.55F,0xFFEBFF,(int)(230*envelope));softDisc(p,b,30*envelope*.3F,0xFFFFFF,(int)(255*envelope));
                var rng=RandomSource.create(218558477L);
                for(int i=0;i<14;i++) {
                    double base=rng.nextFloat()*Math.PI*2;float phase=rng.nextFloat(),speed=.02F+rng.nextFloat()*.02F,t=(age*speed+phase)%1;
                    double radius=30*envelope*(1.05-t),a=base+age*.09+t*2.2;
                    softLine(p,b,polar(radius,a),polar(radius-30*envelope*.09,a+.16),.35F,0xDCAAFF,(int)(170*envelope*Math.sin(Math.PI*t)));
                }
            }
        } else if(s.kind==CosmicHazard.CHARGE_RING||s.kind==CosmicHazard.CHARGE_BURST) {
            int count=s.kind==CosmicHazard.CHARGE_BURST?3:1;
            for(int i=0;i<count;i++) {
                float life=count==3?13:9,t=(age-i*2)/life;if(t<0||t>=1)continue;
                float start=count==3?2.5F+i*.8F:2.2F,end=count==3?14+i*3:7.5F,r=Mth.lerp(1-(1-t)*(1-t),start,end),width=1.1F+t*1.4F;
                int a=(int)(215*Math.pow(1-t,glow?1.5:1.3));
                if(!glow)ring(p,b,r,width,0x0C0314,a,28,0);
                else {ring(p,b,r+width*.75F,.16F,0xAA37E6,a*95/215,28,0);ring(p,b,r-width*.75F,.12F,0x2D96D2,a*70/215,28,0);}
            }
            float t=age/(s.kind==CosmicHazard.CHARGE_BURST?16:9F),envelope=Mth.clamp(t/.18F,0,1)*Mth.clamp((1-t)/.25F,0,1);
            var rng=RandomSource.create(s.seed);Vec3 last=new Vec3(0,-(count==3?11:4.5),0);
            for(int i=1;i<9;i++) {float f=i/8F;Vec3 next=new Vec3((rng.nextFloat()-.5)*1.7*Math.sin(Math.PI*f),(f*2-1)*(count==3?11:4.5),(rng.nextFloat()-.5)*1.7*Math.sin(Math.PI*f));
                spatialLine(p,b,last,next,(glow?.16F:1.15F)*envelope,glow?0xC555F1:0x0C0314,(int)((glow?125:220)*envelope));last=next;}
        } else if(s.kind==CosmicHazard.CRACK||s.kind==CosmicHazard.RIFT) {
            int stage=s.kind==CosmicHazard.CRACK?Mth.clamp((int)s.direction.x,1,3):Math.min(3,1+(int)age/6);
            float reach=s.kind==CosmicHazard.RIFT?(stage==1?3:stage==2?6:10):(stage==1?6:stage==2?12:25);
            float open=Mth.clamp(age/3,0,1),envelope=open*Mth.clamp(remaining/(s.lifetime*.25F),0,1);
            int seams=stage==1?4:stage==2?6:9;var rng=RandomSource.create(s.seed);
            for(int i=0;i<seams;i++) {
                double angle=rng.nextFloat()*Math.PI*2,length=reach*(.65+rng.nextFloat()*.35)*open;
                Vec3 direction=polar(1,angle),side=polar(1,angle+Math.PI/2),last=Vec3.ZERO;
                float flicker=ClientConfig.LOW_FLASH.get()?1:.7F+.3F*(float)Math.sin(age*1.9+i*2.3+stage);
                for(int k=1;k<4;k++) {
                    Vec3 next=direction.scale(length*k/3).add(side.scale((rng.nextFloat()-.5)*reach*.22*(k<3?1:.4)));
                    float width=(1-k/4.5F)*envelope;
                    if(glow){softLine(p,b,last,next,width*1.5F,0xAA3CEB,(int)(80*envelope*flicker));softLine(p,b,last,next,width*.65F,0xFFF0FF,(int)(220*envelope*flicker));}
                    else line(p,b,last,next,width*1.7F,0x090212,(int)(190*envelope));last=next;
                }
            }
            if(glow)softDisc(p,b,reach*.3F*envelope,0xFFF5FF,(int)(180*envelope));
        } else if(s.kind==CosmicHazard.SHOCKWAVE||s.kind==CosmicHazard.UNLEASH) {
            if(!glow)return;
            int count=s.kind==CosmicHazard.UNLEASH?3:1;
            for(int i=0;i<count;i++) {
                float t=(age-(i==0?0:i==1?5:11))/(i==2?26.4F:count==1?s.lifetime:22);
                if(t<0||t>1)continue;float r=(count==1?(float)s.direction.x:i==0?80:i==1?56:92)*(1-(1-t)*(1-t));
                ring(p,b,r,.7F+2*(1-t),0xD793FF,(int)(180*(1-t)*(ClientConfig.LOW_FLASH.get()?.35:1)),64,0);
            }
            if(count==3) {
                var rng=RandomSource.create(s.seed);
                for(int i=0;i<26;i++) {double a=rng.nextDouble()*Math.PI*2;float t=age/18;if(t>=1)break;softLine(p,b,polar(5+t*50,a),polar(12+t*70,a),.4F,0xF9DDFF,(int)(200*(1-t)));}
            }
        }
    }
    private static void fireball(CosmicHazardRenderer.State s,PoseStack pose,SubmitNodeCollector collector) {
        float t=s.age,pulse=ClientConfig.LOW_FLASH.get()?1:1+.08F*(float)Math.sin(t*.5),shimmer=.5F+.5F*(float)Math.sin(t*.35);
        pose.pushPose();pose.scale(pulse,pulse,pulse);pose.rotateDegrees(Axis.YP,t*5);pose.rotateDegrees(Axis.XP,t*3);
        cubePair(pose,collector,1.2F,1.7F,blend(0x5ADDFF,0xE1F9FF,shimmer),255,90);pose.popPose();
        pose.pushPose();pose.scale(pulse,pulse,pulse);pose.rotateDegrees(Axis.YP,-t*3);pose.rotateDegrees(Axis.ZP,t*2);
        cubePair(pose,collector,2,2.3F,blend(0x7832C8,0xEB28C8,shimmer),150,45);pose.popPose();
        for(int i=0;i<7;i++) {
            float r1=hash(i,1),r2=hash(i,2),orbit=(float)Math.toRadians(t*(2+r1*2.5)+i*360F/7),radius=2.5F+.6F*(float)Math.sin(t*.2+i);
            pose.pushPose();pose.translate(radius*Math.cos(orbit),radius*.5*Math.sin(i*1.3+t*.03),radius*Math.sin(orbit));pose.rotateDegrees(Axis.YP,t*6+i*40);pose.rotateDegrees(Axis.XP,t*4);
            float size=.3F+.25F*r2;int rgb=r1<.3?0x0A0410:r2>.7?0x5ADDFF:r1>.6?0xEB28C8:0x281040;
            cubePair(pose,collector,size,size*1.4F,rgb,230,r1<.3?0:70);pose.popPose();
        }
    }
    private static void cubePair(PoseStack pose,SubmitNodeCollector collector,float body,float glow,int color,int alpha,int glowAlpha) {
        collector.submitCustomGeometry(pose,CosmicRenderTypes.SURFACE_TYPE,(p,b)->cube(p,b,body,color,alpha));
        if(glowAlpha>0)collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,b)->cube(p,b,glow,color,glowAlpha));
    }
    private static void cube(PoseStack.Pose p,VertexConsumer b,float r,int rgb,int alpha) {
        Vec3[] v={new Vec3(-r,-r,-r),new Vec3(r,-r,-r),new Vec3(r,r,-r),new Vec3(-r,r,-r),new Vec3(-r,-r,r),new Vec3(r,-r,r),new Vec3(r,r,r),new Vec3(-r,r,r)};
        int[][] faces={{3,2,6,7},{0,4,5,1},{4,7,6,5},{1,2,3,0},{0,3,7,4},{5,6,2,1}};float[] shade={1,.45F,.8F,.8F,.68F,.68F};
        for(int i=0;i<6;i++){int color=blend(0,rgb,shade[i]);for(int index:faces[i])vertex(p,b,v[index],color,alpha);}
    }
    private static float hash(int n,int salt){int h=n*374761393+salt*668265263;h=(h^(h>>13))*1274126177;h^=h>>16;return(h&Integer.MAX_VALUE)/2147483647F;}
    private static int blend(int a,int z,float t){int result=0;for(int shift:new int[]{0,8,16})result|=((int)Mth.lerp(t,(a>>shift)&255,(z>>shift)&255))<<shift;return result;}
    private static Vec3 polar(double radius,double angle){return new Vec3(Math.cos(angle)*radius,0,Math.sin(angle)*radius);}
    private static void softDisc(PoseStack.Pose p,VertexConsumer b,float r,int color,int alpha){for(int i=0;i<12;i++){float f=(i+.5F)/12;ring(p,b,r*f,r/24,color,(int)(alpha*Math.pow(1-f,2)),40,0);}}
    private static void softLine(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,float width,int color,int alpha){for(int layer=3;layer>=1;layer--)line(p,b,a,z,width*layer/2,color,alpha/(layer==1?2:5));}
    private static void spatialLine(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,float width,int color,int alpha){ribbon(p,b,a,z,ReferenceFight.perpendicular(z.subtract(a).normalize()).scale(width),color,alpha);}
    private static void line(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,float width,int color,int alpha){Vec3 d=z.subtract(a);ribbon(p,b,a,z,new Vec3(-d.z,0,d.x).normalize().scale(width),color,alpha);}
    private static void ribbon(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,Vec3 side,int color,int alpha){quad(p,b,a.subtract(side),a.add(side),z.add(side),z.subtract(side),color,alpha);}
    private static void ring(PoseStack.Pose p,VertexConsumer b,float radius,float width,int color,int alpha,int segments,float spin){if(radius<=0||alpha<=0)return;for(int i=0;i<segments;i++){double a=i*Math.PI*2/segments+spin,z=(i+1)*Math.PI*2/segments+spin;quad(p,b,polar(Math.max(0,radius-width),a),polar(radius+width,a),polar(radius+width,z),polar(Math.max(0,radius-width),z),color,alpha);}}
    private static void quad(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 c,Vec3 d,Vec3 e,int rgb,int alpha){vertex(p,b,a,rgb,alpha);vertex(p,b,c,rgb,alpha);vertex(p,b,d,rgb,alpha);vertex(p,b,e,rgb,alpha);}
    private static void vertex(PoseStack.Pose p,VertexConsumer b,Vec3 v,int rgb,int alpha){b.addVertex(p,(float)v.x,(float)v.y,(float)v.z).setColor((Mth.clamp(alpha,0,255)<<24)|rgb);}
}
