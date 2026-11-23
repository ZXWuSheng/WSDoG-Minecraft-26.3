package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.combat.ReferenceFight;
import dev.silent.devourer.entity.CosmicHazard;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Procedural world geometry for the reference vortex, tears, warp rings and cubic fireballs. */
final class ReferenceEffects {
    private static final int[] FAN_FRONT = {0x70CACE,0x3686A9,0x7564A8,0xA582BD,0x685592};
    private static final int[] FAN_BACK = {0x684591,0x433264,0x475179,0x88559D,0x6E4B86};
    static void submit(CosmicHazardRenderer.State s,PoseStack pose,SubmitNodeCollector collector) {
        if(s.kind==CosmicHazard.DEATH_PUFF){
            var rng=RandomSource.create(s.seed);float t=s.age/s.lifetime;
            for(int i=0;i<12;i++){
                Vec3 d=new Vec3(rng.nextDouble()*2-1,rng.nextDouble()*2-1,rng.nextDouble()*2-1).normalize();float size=(.5F+rng.nextFloat())*(1-t);
                pose.pushPose();pose.translate(d.x*t*7,d.y*t*7,d.z*t*7);pose.rotateDegrees(Axis.YP,s.age*3+i*20);cubePair(pose,collector,size,size*1.7F,i%3==0?0x72DDF7:0xA057E8,(int)(200*(1-t)),(int)(80*(1-t)));pose.popPose();
            }return;
        }
        pose.pushPose();
        collector.submitCustomGeometry(pose,CosmicRenderTypes.SURFACE_TYPE,(p,b)->draw(s,p,b,false));
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,b)->draw(s,p,b,true));
        pose.popPose();
    }
    private static void draw(CosmicHazardRenderer.State s,PoseStack.Pose p,VertexConsumer b,boolean glow) {
        float age=s.age;
        if(s.kind==CosmicHazard.SHOCKWAVE||s.kind==CosmicHazard.UNLEASH) {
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
    static void fireball(CosmicHazardRenderer.State s,PoseStack pose,SubmitNodeCollector collector,double outerLight) {
        if(s.fanShot) { fanFireball(s,pose,collector,outerLight);return; }
        float t=s.age,pulse=ClientConfig.LOW_FLASH.get()?1:1+.08F*(float)Math.sin(t*.5),shimmer=.5F+.5F*(float)Math.sin(t*.35);
        pose.pushPose();pose.scale(pulse,pulse,pulse);pose.rotateDegrees(Axis.YP,t*5);pose.rotateDegrees(Axis.XP,t*3);
        cubePair(pose,collector,1.2F,1.7F,blend(0x5ADDFF,0xE1F9FF,shimmer),255,(int)(90*outerLight));pose.popPose();
        pose.pushPose();pose.scale(pulse,pulse,pulse);pose.rotateDegrees(Axis.YP,-t*3);pose.rotateDegrees(Axis.ZP,t*2);
        cubePair(pose,collector,2,2.3F,blend(0x7832C8,0xEB28C8,shimmer),(int)(150*outerLight),(int)(45*outerLight));pose.popPose();
        for(int i=0;i<7;i++) {
            float r1=hash(i,1),r2=hash(i,2),orbit=(float)Math.toRadians(t*(2+r1*2.5)+i*360F/7),radius=2.5F+.6F*(float)Math.sin(t*.2+i);
            pose.pushPose();pose.translate(radius*Math.cos(orbit),radius*.5*Math.sin(i*1.3+t*.03),radius*Math.sin(orbit));pose.rotateDegrees(Axis.YP,t*6+i*40);pose.rotateDegrees(Axis.XP,t*4);
            float size=.3F+.25F*r2;int rgb=r1<.3?0x0A0410:r2>.7?0x5ADDFF:r1>.6?0xEB28C8:0x281040;
            cubePair(pose,collector,size,size*1.4F,rgb,(int)(230*outerLight),r1<.3?0:(int)(70*outerLight));pose.popPose();
        }
        if (outerLight<.02 || s.direction.lengthSqr()<1.e-6) return;
        Vec3 heading=s.direction.normalize();
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationTo(0,1,0,(float)heading.x,(float)heading.y,(float)heading.z));
        boolean quiet=ClientConfig.LOW_FLASH.get();
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,v)->{
            double length=Math.min(9,s.age*s.direction.length());
            if(length<.3)return;
            for(int i=0;i<3;i++) {
                Vec3 previous=null;
                for(int j=0;j<=7;j++) {
                    double u=j/7.0,angle=i*2.1+(quiet ? 0 : t*.12)+u*2.5;
                    Vec3 next=polar((.4+1.2*(1-u))*Math.sin((.2+.8*u)*Math.PI),angle).add(0,-u*length,0);
                    if(previous!=null)spatialLine(p,v,previous,next,(float)(.06+.23*(1-u)),
                            i==0?0x7DDDE8:0xD488D2,(int)(177*(1-u*.85)*outerLight*(quiet?.65:1)));
                    previous=next;
                }
            }
        });
        pose.popPose();
    }

    /** Opaque facets resolve individual projectiles when the rift releases 37 shots in one tick. */
    private static void fanFireball(CosmicHazardRenderer.State state,PoseStack pose,SubmitNodeCollector collector,double outerLight) {
        Vec3 heading=state.direction.normalize();
        if(heading.lengthSqr()<.5)return;
        boolean quiet=ClientConfig.LOW_FLASH.get();
        double spread=RiftMesh.ease(2,13,state.age);
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationTo(0,1,0,(float)heading.x,(float)heading.y,(float)heading.z));
        pose.rotateDegrees(Axis.YP,(float)((state.seed&255)*1.41+(quiet ? 0 : state.age*3)));
        double radius=.78+.48*spread;
        Vec3 nose=new Vec3(0,1.55,0), tail=new Vec3(0,-1.75-1.55*spread,0);
        collector.submitCustomGeometry(pose,CosmicRenderTypes.SURFACE_TYPE,(p,v)->{
            for(int i=0;i<5;i++){
                Vec3 a=polar(radius,i*RiftMesh.TURN/5),b=polar(radius,(i+1)*RiftMesh.TURN/5);
                quad(p,v,a,b,nose,nose,FAN_FRONT[i],255);quad(p,v,b,a,tail,tail,FAN_BACK[i],255);
            }
        });
        if(spread>0 && outerLight>.02){
            collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,v)->{
                for(int i=0;i<2;i++){
                    double angle=i*Math.PI, len=(2.6+i)*spread;
                    Vec3 a=polar(radius*.84,angle), b=polar(radius*.43,angle+.7).add(0,-len,0);
                    spatialLine(p,v,a,b,.13F,i==0?0x59CDDA:0xB280BF,(int)((quiet?65:102)*outerLight*spread));
                }
            });
        }
        pose.popPose();
    }

    static void jawCharge(PoseStack pose,SubmitNodeCollector collector,float time,float charge) {
        boolean quiet=ClientConfig.LOW_FLASH.get();
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,v)->{
            for (int i=0;i<6;i++) {
                double t=RiftMesh.cycle(time/(16+i%3*3)+i*.37);
                Vec3 a=jawWisp(i,t),b=jawWisp(i,Math.min(1,t+.09));
                spatialLine(p,v,a,b,.13F,i%2==0 ? 0xA1E6F3 : 0xE9B1DE,(int)((quiet?112:190)*Math.sin(Math.PI*t)));
            }
            double reach=RiftMesh.ease(.50,.88,charge);
            for(int sign=-1;sign<=1;sign+=2){
                Vec3 last=new Vec3(sign*4.5,1,-6.7);
                for(int j=1;j<=7;j++) {
                    double u=j/7.0;
                    double reveal=Mth.clamp(reach*7-j+1,0,1);
                    if(reveal<=0)break;
                    Vec3 next=new Vec3(sign*4.5*(1-u),1-u+Math.sin(j*2.7)*.34,-6.7-1.7*u+(j%2)*.48);
                    Vec3 tip=last.lerp(next,reveal);
                    spatialLine(p,v,last,tip,.14F,sign<0?0x8ADFEF:0xECA5E0,quiet?97:167);
                    if(j==3 || j==5)spatialLine(p,v,tip,tip.add(sign*.47,.34,-.62),.065F,0xDAC5EF,quiet?73:133);
                    last=next;
                }
            }
        });
    }
    private static Vec3 jawWisp(int i,double t) {
        double side=i%2==0 ? 1 : -1;
        return new Vec3(side*(2.1+(4.1+i%3*.5)*(1-t)),.6+(i%3-1)*.65+Math.sin(t*Math.PI)*1.1,-2.8-5.1*t*t);
    }

    static void impact(CosmicHazardRenderer.State s,PoseStack pose,SubmitNodeCollector collector,double visibility) {
        boolean fire=s.kind==CosmicHazard.BURST, quiet=ClientConfig.LOW_FLASH.get();
        Vec3 heading=s.direction.lengthSqr()<1.e-6 ? new Vec3(0,1,0) : s.direction.normalize();
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationTo(0,1,0,(float)heading.x,(float)heading.y,(float)heading.z));
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,v)->{
            double t=s.age/s.lifetime;
            if(t>=1)return;
            for(int i=0;i<(fire?12:7);i++){
                double angle=i*2.39996+(s.seed&255)*.02454;
                double radius=(fire ? 2.6 : 1.5)+i%3*.48;
                double travel=t*(2-t);
                Vec3 velocity=polar(radius,angle).add(0,(i%4-1)*.65+(fire?0:1.3),0);
                Vec3 head=velocity.scale(travel).add(0,-.55*t*t,0);
                Vec3 tail=head.subtract(velocity.scale(Math.min(travel,.19*(1-t))));
                spatialLine(p,v,tail,head,(float)(.04+.13*(1-t)),fire ? (i%3==0 ? 0xFCDAAE : 0xDA9BEF) : 0xAADDEB,
                        (int)((quiet?130:225)*visibility*(1-t)));
            }
        });
        pose.popPose();
    }
    static void chargeWake(CosmicHazardRenderer.State state, PoseStack pose, SubmitNodeCollector collector, double visibility) {
        if (visibility <= 0 || state.direction.lengthSqr()<1.e-6) return;
        boolean launch = state.kind == CosmicHazard.CHARGE_BURST;
        double age = state.age;
        double fade = (1 - RiftMesh.ease(state.lifetime*.36, state.lifetime, age)) * visibility;
        if (fade <= 0) return;
        Vec3 heading = state.direction.normalize();
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationTo(0,1,0,(float)heading.x,(float)heading.y,(float)heading.z));
        boolean quiet = ClientConfig.LOW_FLASH.get();
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,v) -> {
            int count = state.phaseTwoWake ? (launch ? 9 : 5) : (launch ? 7 : 4);
            if(launch){
                double t=Math.min(1,age/14);
                for(int sign=-1;sign<=1;sign+=2) {
                    Vec3 prev=null;
                    for(int j=0;j<=9;j++) {
                        double u=j/9.0, arch=Math.sin(Math.PI*u);
                        Vec3 knot=new Vec3(sign*(2+arch*(1.4+3*t)),1.2-(3.4+2*u)*t-u*3,
                                (u-.5)*5.6+sign*arch*Math.sin(t*2.1));
                        if(prev!=null)spatialLine(p,v,prev,knot,(float)(.08+.23*arch),
                                sign<0?0xA2E2EB:0xD69CE3,(int)((quiet?95:158)*arch*fade*(1-t)));
                        prev=knot;
                    }
                }
            }
            for (int i=0; i<count; i++) {
                double angle = (state.seed & 255) * .02454 + i*2.39996;
                double t = (age - (i%3)*.65) / state.lifetime;
                if (t<=0 || t>=1) continue;
                Vec3 previous = wakePoint(i,angle,t,launch);
                for (int j=1; j<=4; j++) {
                    Vec3 next = wakePoint(i,angle,Math.max(0,t-j*.045),launch);
                    float width = (float) ((j==1 ? .21 : .14) * (1-.13*j));
                    int opacity = (int) ((quiet ? 109 : 188)*fade*(1-.14*j));
                    boolean cyan=state.phaseTwoWake ? i%3==0 : i%3!=0;
                    spatialLine(p,v,previous,next,width,cyan ? 0x8EDCEA : 0xDCA6DE,opacity);
                    previous = next;
                }
            }
        });
        pose.popPose();
    }

    private static Vec3 wakePoint(int lane, double bearing, double t, boolean launch) {
        double drift = t*(2-t);
        double radius = 1.8 + (lane%3)*.55 + (launch ? 5.1 : 1.8)*drift;
        double angle = bearing + (lane%2==0 ? .47 : -.33)*t;
        return polar(radius,angle).add(0, .9 - (launch ? 6.5 : 3.5)*t - t*t*(2+lane%3), 0);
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
    private static void softLine(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,float width,int color,int alpha){for(int layer=3;layer>=1;layer--)line(p,b,a,z,width*layer/2,color,alpha/(layer==1?2:5));}
    private static void spatialLine(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,float width,int color,int alpha){ribbon(p,b,a,z,ReferenceFight.perpendicular(z.subtract(a).normalize()).scale(width),color,alpha);}
    private static void line(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,float width,int color,int alpha){Vec3 d=z.subtract(a);ribbon(p,b,a,z,new Vec3(-d.z,0,d.x).normalize().scale(width),color,alpha);}
    private static void ribbon(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,Vec3 side,int color,int alpha){quad(p,b,a.subtract(side),a.add(side),z.add(side),z.subtract(side),color,alpha);}
    private static void ring(PoseStack.Pose p,VertexConsumer b,float radius,float width,int color,int alpha,int segments,float spin){if(radius<=0||alpha<=0)return;for(int i=0;i<segments;i++){double a=i*Math.PI*2/segments+spin,z=(i+1)*Math.PI*2/segments+spin;quad(p,b,polar(Math.max(0,radius-width),a),polar(radius+width,a),polar(radius+width,z),polar(Math.max(0,radius-width),z),color,alpha);}}
    private static void quad(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 c,Vec3 d,Vec3 e,int rgb,int alpha){vertex(p,b,a,rgb,alpha);vertex(p,b,c,rgb,alpha);vertex(p,b,d,rgb,alpha);vertex(p,b,e,rgb,alpha);}
    private static void vertex(PoseStack.Pose p,VertexConsumer b,Vec3 v,int rgb,int alpha){b.addVertex(p,(float)v.x,(float)v.y,(float)v.z).setColor((Mth.clamp(alpha,0,255)<<24)|rgb);}
}
