package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.entity.LaserVolleyEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Fixed danger lines with separate charge, ignition and travelling light along the firing axis. */
public final class LaserVolleyRenderer extends EntityRenderer<LaserVolleyEntity, LaserVolleyRenderer.State> {
    public LaserVolleyRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(LaserVolleyEntity e, float partial) { return e.getBoundingBox().inflate(360); }
    @Override public void extractRenderState(LaserVolleyEntity entity, State s, float partial) {
        super.extractRenderState(entity, s, partial);
        float age = entity.age() + partial;
        s.beams = new ArrayList<>();
        for (int group = 0; group < entity.groups().size(); group++) {
            boolean warning = age <= entity.warning();
            float visibility = 1;
            if (warning && entity.mode() == 1) {
                boolean early = age <= entity.warning() * .55F;
                if (group != (early ? 0 : 1)) continue;
                visibility = early ? .35F : 1;
            } else if (warning && entity.mode() == 2) visibility = Mth.clamp((age - entity.warning() * .22F * group) / 4F, 0, 1)*(group==0?1:.45F);
            boolean active = entity.firing(group, age);
            boolean fading = !warning && age > entity.fireEnd() && group == entity.groups().size() - 1;
            if (!warning && !active && !fading) continue;
            float fade = fading ? Mth.clamp(1 - (age - entity.fireEnd()) / 8F, 0, 1) : 1;
            int index = 0;
            for (var beam : entity.groups().get(group)) {
                s.beams.add(new Visual(beam.origin(), entity.direction(beam), beam.length(), .5F+beam.radius(), beam.big(), warning,
                        fade, visibility, age, age-entity.start(group), age / Math.max(1,entity.warning()), ++index));
            }
        }
    }
    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Vec3 eye = camera.pos.subtract(state.x,state.y,state.z);
        draw(state.beams,eye,pose,collector);
    }

    static void projectile(CosmicHazardRenderer.State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        boolean charging=state.age<state.warning;
        Vec3 direction=state.direction.normalize();
        Vec3 from=charging ? Vec3.ZERO : direction.scale(-CosmicHazard.LASER_LENGTH);
        Visual bolt=new Visual(from,direction,charging ? 54 : CosmicHazard.LASER_LENGTH,CosmicHazard.LASER_RADIUS,false,charging,
                1,1,state.age,state.age-state.warning,state.age/Math.max(1,state.warning),0);
        draw(List.of(bolt),camera.pos.subtract(state.x,state.y,state.z),pose,collector);
    }

    private static void draw(List<Visual> beams,Vec3 eye,PoseStack pose,SubmitNodeCollector collector) {
        boolean quiet = ClientConfig.LOW_FLASH.get();
        collector.submitCustomGeometry(pose,CosmicRenderTypes.ADDITIVE,(p,out)->{
            for (Visual beam : beams) {
                Vec3 side = beam.direction.cross(eye.subtract(beam.origin));
                if (side.lengthSqr()<1.e-6) side=dev.silent.devourer.combat.ReferenceFight.perpendicular(beam.direction);
                else side=side.normalize();
                Vec3 end=beam.origin.add(beam.direction.scale(beam.length));
                if (beam.warning) warning(p,out,beam,side,quiet);
                else firing(p,out,beam,side,end,eye,quiet);
                boolean sparse = beams.size()<=12;
                double along=Mth.clamp(eye.subtract(beam.origin).dot(beam.direction),0,beam.length);
                if (beam.heavy || sparse || (beam.index%9==0 && eye.distanceToSqr(beam.origin.add(beam.direction.scale(along)))<45*45))
                    filaments(p,out,beam,eye,quiet,sparse);
            }
        });
    }

    private static void warning(PoseStack.Pose p,VertexConsumer out,Visual beam,Vec3 side,boolean quiet) {
        boolean heavy=beam.heavy;
        int tint=heavy ? 0xF689C9 : 0x70E4DD;
        double light=(126+61*Mth.clamp(beam.progress,0,1))*beam.visibility;
        double drift=quiet ? 0 : beam.age*.46;
        if (heavy) {
            Vec3 edge=side.scale(beam.radius);
            packets(p,out,beam,side,edge,drift,12,7.5,.18,tint,light);
            packets(p,out,beam,side,edge.scale(-1),drift,12,7.5,.18,tint,light);
            for(double at=4;at<beam.length;at+=24) {
                Vec3 center=beam.origin.add(beam.direction.scale(at));
                strip(p,out,center.subtract(edge),center.add(edge),beam.direction,.14,tint,light*.72);
            }
        } else {
            packets(p,out,beam,side,Vec3.ZERO,drift,8,4.5,.15,tint,light);
        }
    }

    private static void firing(PoseStack.Pose p,VertexConsumer out,Visual beam,Vec3 side,Vec3 end,Vec3 eye,boolean quiet) {
        boolean heavy=beam.heavy;
        double radius=beam.radius;
        double along=Mth.clamp(eye.subtract(beam.origin).dot(beam.direction),0,beam.length);
        double near=RiftMesh.ease(radius,radius+7,eye.distanceTo(beam.origin.add(beam.direction.scale(along))));
        int tint=heavy ? 0xE65AAA : 0x35C8CA;
        double ignition=quiet ? 0 : 1-RiftMesh.ease(0,4,beam.fireAge);
        double alpha=beam.fade*(quiet ? .76 : 1);
        Vec3 outer=side.scale(radius);
        // Uniform colours per strip also preserve the beam's width on flat-shaded Iris BASIC triangles.
        strip(p,out,beam.origin,end,side,radius,tint,(heavy ? 24 : 34)*alpha);
        double flow=quiet ? 0 : beam.fireAge*3.5;
        if (heavy) {
            Vec3 rail=outer.scale(.63);
            strip(p,out,beam.origin.add(rail),end.add(rail),side,radius*.26,0xF66CBC,(39+17*near+12*ignition)*alpha);
            strip(p,out,beam.origin.subtract(rail),end.subtract(rail),side,radius*.26,0xAD78F3,(39+17*near+12*ignition)*alpha);
            strip(p,out,beam.origin.add(rail),end.add(rail),side,.31,0xFF97CA,218*alpha);
            strip(p,out,beam.origin.subtract(rail),end.subtract(rail),side,.31,0xD79BFF,218*alpha);
            packets(p,out,beam,side,rail,flow,32,5,.48,0xFFBEDD,183*alpha);
            packets(p,out,beam,side,rail.scale(-1),flow+16,32,5,.48,0xF2CBFF,183*alpha);
        } else {
            strip(p,out,beam.origin,end,side,radius*.56,tint,(47+19*near+13*ignition)*alpha);
            strip(p,out,beam.origin,end,side,.12,0xACF3E9,191*alpha);
            packets(p,out,beam,side,Vec3.ZERO,flow,39,6,.18,0xDCFFF7,147*alpha);
        }
    }

    private static void filaments(PoseStack.Pose pose,VertexConsumer out,Visual beam,Vec3 eye,boolean quiet,boolean sparse) {
        Vec3 across=dev.silent.devourer.combat.ReferenceFight.perpendicular(beam.direction);
        Vec3 up=beam.direction.cross(across);
        double time=quiet ? 0 : beam.warning ? beam.age : beam.fireAge;
        double light=beam.fade*beam.visibility*(quiet ? .52 : 1);
        if (beam.heavy) {
            // Three broken crescents gather around the emitter. Each stays on its own inclined orbit.
            double charge=beam.warning ? RiftMesh.ease(.12,1,beam.progress) : 1;
            for (int i=0;i<3;i++) {
                double phase=i*RiftMesh.TURN/3+time*(beam.warning ? .036 : .094);
                double radius=beam.radius*(.59+i*.12);
                Vec3 prev=null;
                for (int j=0;j<=8;j++) {
                    double u=j/8.0, a=phase+u*(.63+charge*1.05);
                    Vec3 point=onAxis(beam,across,up,.8+i*.43+Math.sin(a)*.72,radius,a);
                    if(prev!=null)strand(pose,out,prev,point,eye,.07+.12*u,i==1 ? 0xBE98F3 : 0xFF9ECA,light*(78+100*u));
                    prev=point;
                }
            }
            if(beam.warning)return;
            double spacing=sparse ? 22 : 32;
            for(double at=(time*1.72+beam.index*3.7)%spacing-spacing;at<beam.length;at+=spacing){
                // A local wave folds around the beam; the slit between successive crests stays open.
                Vec3 prev=null;
                for(int j=0;j<=11;j++){
                    double u=j/11.0, s=at+u*7.2;
                    if(s<0 || s>beam.length){prev=null;continue;}
                    double a=.39*time+beam.index+u*4.8;
                    double radius=beam.radius*(.56+.35*Math.sin(Math.PI*u));
                    Vec3 point=onAxis(beam,across,up,s,radius,a);
                    if(prev!=null)strand(pose,out,prev,point,eye,.09+.12*Math.sin(Math.PI*u),j<7 ? 0xCA8EF6 : 0xFFA3CC,
                            light*(72+104*Math.sin(Math.PI*u)));
                    if(j==6 && s+2.7<beam.length){
                        Vec3 kink=onAxis(beam,across,up,s+1.1,radius*.43,a-.54);
                        Vec3 tip=onAxis(beam,across,up,s+2.7,radius*.82,a-.81);
                        strand(pose,out,point,kink,eye,.13,0xFBB7E3,157*light);
                        strand(pose,out,kink,tip,eye,.07,0xD49BEB,121*light);
                    }
                    prev=point;
                }
            }
        } else if (!beam.warning) {
            // A cyan spindle overtakes the thin core. Offset tails converge at its nose and leave a gap behind it.
            double spacing=sparse ? 14.5 : 31;
            for(double at=(time*2.55+beam.index*5.4)%spacing;at<beam.length;at+=spacing) {
                double back=Math.max(0,at-3.6),mid=Math.max(0,at-1.4);
                Vec3 nose=beam.origin.add(beam.direction.scale(at));
                Vec3 tail=beam.origin.add(beam.direction.scale(back));
                double twist=beam.index+.8*at+.20*time;
                for(int flank=0;flank<2;flank++) {
                    Vec3 shoulder=onAxis(beam,across,up,mid,beam.radius*.93,twist+flank*Math.PI);
                    strand(pose,out,tail,shoulder,eye,.085,0x67D9D6,140*light);
                    strand(pose,out,shoulder,nose,eye,.13,0xC1FFF0,193*light);
                }
            }
        }
    }

    private static Vec3 onAxis(Visual beam,Vec3 across,Vec3 up,double distance,double radius,double angle) {
        return beam.origin.add(beam.direction.scale(distance)).add(across.scale(Math.cos(angle)*radius)).add(up.scale(Math.sin(angle)*radius));
    }
    private static void strand(PoseStack.Pose pose,VertexConsumer out,Vec3 a,Vec3 b,Vec3 eye,double width,int tint,double alpha) {
        Vec3 side=b.subtract(a).cross(eye.subtract(a)).normalize();
        strip(pose,out,a,b,side,width,tint,alpha);
    }

    private static void packets(PoseStack.Pose p,VertexConsumer out,Visual beam,Vec3 side,Vec3 offset,double travel,double spacing,
                                double length,double width,int color,double opacity) {
        double first=(travel+beam.index*11.17)%spacing-spacing;
        Vec3 base=beam.origin.add(offset);
        for(double pos=first;pos<beam.length;pos+=spacing) {
            double start=Math.max(0,pos), end=Math.min(beam.length,pos+length);
            if(end<=start)continue;
            strip(p,out,base.add(beam.direction.scale(start)),base.add(beam.direction.scale(end)),side,width,color,opacity);
        }
    }

    private static void strip(PoseStack.Pose pose,VertexConsumer out,Vec3 a,Vec3 b,Vec3 side,double halfWidth,int color,double opacity) {
        Vec3 offset=side.scale(halfWidth);
        int alpha=Mth.clamp((int)opacity,0,255);
        vertex(pose,out,a.subtract(offset),color,alpha);vertex(pose,out,a.add(offset),color,alpha);
        vertex(pose,out,b.add(offset),color,alpha);vertex(pose,out,b.subtract(offset),color,alpha);
    }

    private static void vertex(PoseStack.Pose p,VertexConsumer out,Vec3 point,int color,int opacity) {
        out.addVertex(p,(float)point.x,(float)point.y,(float)point.z).setColor(opacity<<24 | color);
    }
    private record Visual(Vec3 origin, Vec3 direction, float length, float radius, boolean heavy, boolean warning,
                          float fade, float visibility, float age, float fireAge, float progress, int index) { }
    public static final class State extends EntityRenderState { List<Visual> beams = List.of(); }
}
