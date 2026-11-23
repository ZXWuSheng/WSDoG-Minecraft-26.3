package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.ClientConfig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** The rift dash's two jaw silhouettes share the mandible pivots with the solid model. */
final class DashEffects {
    private static final int CYAN = 0x55EBFF, FUCHSIA = 0xE646D8, ICE = 0xDAFAFF;
    // Outline of the left mandible, expressed in the model's original 16-unit coordinates.
    // The opposite mandible mirrors around x=8. The arc turns inwards around the hooked fang.
    private static final double[][] HOOK = {
            {1.6,6,7,.18}, {-.65,7,1,.75}, {-2.1,7,-4.7,1}, {-3.4,6.2,-9.5,1.25},
            {-2.9,5.9,-13.4,1.3}, {-.6,5.7,-15.3,1.12}, {2,5.6,-14.7,.65}, {4.4,5.4,-12.4,0}
    };

    static void jaw(PoseStack pose, SubmitNodeCollector collector, boolean left, boolean phaseTwo, double light) {
        if (light <= .02) return;
        double strength = light * (ClientConfig.LOW_FLASH.get() ? .58 : 1);
        collector.order(1).submitCustomGeometry(pose, CosmicRenderTypes.ADDITIVE, (p, v) -> {
            for (int layer=0; layer<3; layer++) {
                // The two visible blades have separate silhouettes, including from head on.
                double spread = layer==0 ? (phaseTwo ? 1.42 : 1.25) : 1.12;
                int color = layer==0 ? FUCHSIA : layer==1 ? CYAN : ICE;
                double width = layer==0 ? 1.38 : layer==1 ? .95 : .28;
                for (int i=1; i<HOOK.length; i++) {
                    double[] a=HOOK[i-1], b=HOOK[i];
                    Vec3 from=hookPoint(a,spread,left), to=hookPoint(b,spread,left);
                    beam(p,v,from,to,a[3]*width/16,b[3]*width/16,color,
                            strength*(layer==0 && !phaseTwo ? 135 : layer==2 ? 170 : 222));
                }
            }
        });
    }

    private static Vec3 hookPoint(double[] point, double spread, boolean left) {
        double x=(point[0]-2.75)*spread+2.75;
        return new Vec3((left ? x-8 : 8-x)/16,
                (point[1]-8+(1-spread)*5)/16,
                ((point[2]-4)*spread-4)/16);
    }

    /** Sweep the light behind the moving head. Keep both ribbons outside the opaque neck. */
    static void slipstream(PoseStack pose, SubmitNodeCollector collector, boolean phaseTwo, double light, double speed) {
        if (light <= .03) return;
        boolean quiet=ClientConfig.LOW_FLASH.get();
        double length=light*(7+Math.min(24,speed*1.8))*(phaseTwo ? 1 : .8);
        double intensity=light*(quiet ? .52 : 1);
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,v)->{
            for (int side=-1; side<=1; side+=2) {
                for (int lane=0; lane<(phaseTwo && !quiet ? 3 : 2); lane++) {
                    Vec3 last=wakePoint(side,lane,0,length);
                    for (int i=1; i<=8; i++) {
                        double t=i/8.0, before=(i-1)/8.0;
                        Vec3 next=wakePoint(side,lane,t,length);
                        double girth=lane==0 ? .52 : lane==1 ? .32 : .19;
                        int color=lane==0 ? (phaseTwo ? FUCHSIA : CYAN) : lane==1 ? (phaseTwo ? CYAN : FUCHSIA) : ICE;
                        beam(p,v,last,next,wakeWidth(before)*girth,wakeWidth(t)*girth,color,intensity*(200-108*t));
                        last=next;
                    }
                }
            }
        });
    }

    private static Vec3 wakePoint(int side,int lane,double t,double length) {
        double bow=Math.sin(Math.PI*t);
        return new Vec3(side*(5.65+lane*.58+2.7*bow+(1.1+lane*.42)*t),
                .45-lane*.57+bow*(1.65-lane*.63)+t*t*(lane==1 ? 1.4 : -.8), -3.25+length*t);
    }

    private static double wakeWidth(double t) { return Math.min(1,.32+3*t)*(1-t*t); }

    static void bite(CosmicHazardRenderer.State state, PoseStack pose, SubmitNodeCollector collector, double distance) {
        if (state.direction.lengthSqr()<1.e-6) return;
        Vec3 heading=state.direction.normalize();
        pose.pushPose();
        pose.rotate(new Quaternionf().rotationTo(0,0,1,(float)heading.x,(float)heading.y,(float)heading.z));
        boolean quiet=ClientConfig.LOW_FLASH.get();
        double strength=(quiet ? .56 : 1)*(.40+.60*RiftMesh.ease(3,14,distance));
        collector.order(1).submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,v)->{
            int count=quiet ? 9 : state.phaseTwoWake ? 20 : 14;
            for (int i=0; i<count; i++) {
                double t=(state.age-(i%3)*.6)/(state.lifetime-2.0-i%4);
                if (t<=0 || t>=1) continue;
                double angle=(state.seed&255)*.02454+i*2.39996;
                double aperture=.12+(i%5)*.054;
                Vec3 velocity=new Vec3(Math.cos(angle)*aperture,Math.sin(angle)*aperture,1).normalize();
                double travel=(15+(i%7)*1.55)*t*(2-t);
                Vec3 root=new Vec3(Math.cos(angle)*1.25,Math.sin(angle)*.7,0);
                Vec3 tip=root.add(velocity.scale(travel)).add(0,-1.9*t*t,0);
                double streak=Math.min(travel,(3.1+(i%4)*.88)*(1-.52*t));
                Vec3 tail=tip.subtract(velocity.scale(streak)), shoulder=tail.lerp(tip,.73);
                double radius=(.11+(i%4)*.065)*(1-.62*t);
                int color=i%4==0 ? ICE : state.phaseTwoWake && i%3!=0 ? FUCHSIA : CYAN;
                double brightness=strength*(228-154*t);
                beam(p,v,tail,shoulder,0,radius,color,brightness);
                beam(p,v,shoulder,tip,radius,0,color,brightness);
            }
        });
        pose.popPose();
    }

    /** A diamond cross-section keeps a stroke visible from above, the side and along the dash axis. */
    private static void beam(PoseStack.Pose p, VertexConsumer v, Vec3 a, Vec3 b, double ra, double rb, int rgb, double alpha) {
        Vec3 d=b.subtract(a).normalize();
        Vec3 u=Math.abs(d.y)<.9 ? new Vec3(-d.z,0,d.x).normalize() : new Vec3(d.y,-d.x,0).normalize();
        Vec3 n=d.cross(u);
        Vec3 ua=u.scale(ra), na=n.scale(ra), ub=u.scale(rb), nb=n.scale(rb);
        Vec3 a0=a.add(ua), a1=a.add(na), a2=a.subtract(ua), a3=a.subtract(na);
        Vec3 b0=b.add(ub), b1=b.add(nb), b2=b.subtract(ub), b3=b.subtract(nb);
        int argb=((int)alpha<<24)|rgb;
        face(p,v,a0,a1,b1,b0,argb); face(p,v,a1,a2,b2,b1,argb);
        face(p,v,a2,a3,b3,b2,argb); face(p,v,a3,a0,b0,b3,argb);
    }

    private static void face(PoseStack.Pose p, VertexConsumer v, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int argb) {
        vertex(p,v,a,argb);vertex(p,v,b,argb);vertex(p,v,c,argb);vertex(p,v,d,argb);
    }

    private static void vertex(PoseStack.Pose p,VertexConsumer v,Vec3 point,int argb) {
        v.addVertex(p,(float)point.x,(float)point.y,(float)point.z).setColor(argb);
    }

    private DashEffects() { }
}
