package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.combat.ReferenceFight;
import dev.silent.devourer.entity.CosmicHazard;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A single readable corridor, not particles: works at MINIMAL and in low-flash mode. */
final class DashTrackRenderer {
    static void submit(CosmicHazardRenderer.State s,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        double length=s.direction.length();
        if(length<.01)return;
        Vec3 direction=s.direction.scale(1/length),origin=new Vec3(0,BossDimensions.HEAD_CONTACT/2,0);
        Vec3 view=camera.pos.subtract(s.x,s.y,s.z);
        Vec3 cross=direction.cross(view.subtract(origin));
        Vec3 side=cross.lengthSqr()<1e-6?ReferenceFight.perpendicular(direction):cross.normalize();
        Vec3 up=side.cross(direction).normalize();
        float progress=Mth.clamp(s.age/Math.max(1,s.warning),0,1);
        float fade=s.age<s.warning?1:Mth.clamp((s.lifetime-s.age)/CosmicHazard.DASH_FADE_TICKS,0,1);
        float opacity=(.55F+.45F*progress)*fade;
        boolean lowFlash=ClientConfig.LOW_FLASH.get();
        collector.submitCustomGeometry(pose,CosmicRenderTypes.SURFACE_TYPE,(p,b)->{
            Vec3 end=origin.add(s.direction);
            // Leave the corridor transparent: no filled strip, bloom, flash or centre line.
            for(int sign:new int[]{-1,1}) {
                Vec3 offset=side.scale(sign*4.4);
                line(p,b,origin.add(offset),end.add(offset),side,.14,sign<0?0x63F8EC:0xCA7DFF,(int)(205*opacity),view);
            }
            // Arrows always travel from the source towards the committed end point.
            double scroll=lowFlash?0:(s.age*.24)%14;
            for(double distance=5+scroll;distance<length-2;distance+=14) {
                Vec3 tip=origin.add(direction.scale(distance));
                Vec3 back=tip.subtract(direction.scale(2.6));
                line(p,b,back.add(side.scale(2.5)),tip,side,.10,0xABFDF2,(int)(180*opacity),view);
                line(p,b,back.subtract(side.scale(2.5)),tip,side,.10,0xD9A7FF,(int)(180*opacity),view);
            }
            // A thin start ring also reads when the viewer looks directly along the corridor.
            for(int i=0;i<24;i++) {
                double a=i*Math.PI/12,z=(i+1)*Math.PI/12;
                Vec3 radial=side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                Vec3 next=side.scale(Math.cos(z)).add(up.scale(Math.sin(z)));
                line(p,b,origin.add(radial.scale(4.4)),origin.add(next.scale(4.4)),radial,.10,0xAF95FF,(int)(190*opacity),view);
            }
        });
    }
    private static void line(PoseStack.Pose p,VertexConsumer b,Vec3 a,Vec3 z,Vec3 side,double width,int color,int alpha,Vec3 view) {
        // Short pieces fade near the eye and cannot produce a giant near-plane triangle.
        int count=Math.max(1,(int)Math.ceil(a.distanceTo(z)/4));
        for(int i=0;i<count;i++) {
            Vec3 start=a.lerp(z,i/(double)count),end=a.lerp(z,(i+1)/(double)count);
            double d1=start.distanceTo(view),d2=end.distanceTo(view);
            if(d1<3||d2<3)continue;
            Vec3 w1=side.scale(Math.min(width,d1*.0025)),w2=side.scale(Math.min(width,d2*.0025));
            int a1=(int)(alpha*Mth.clamp((d1-3)/9,0,1)),a2=(int)(alpha*Mth.clamp((d2-3)/9,0,1));
            vertex(p,b,start.subtract(w1),color,a1);vertex(p,b,start.add(w1),color,a1);
            vertex(p,b,end.add(w2),color,a2);vertex(p,b,end.subtract(w2),color,a2);
        }
    }
    private static void vertex(PoseStack.Pose p,VertexConsumer b,Vec3 v,int color,int alpha) {
        b.addVertex(p,(float)v.x,(float)v.y,(float)v.z).setColor((Mth.clamp(alpha,0,255)<<24)|color);
    }
    private DashTrackRenderer() {}
}
