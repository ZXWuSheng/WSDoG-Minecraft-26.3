package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.*;
import dev.silent.devourer.entity.SummoningRitual;
import net.minecraft.util.*;
import net.minecraft.world.phys.Vec3;

/** A sky-anchored fracture, progressively revealed during the summon ritual. */
final class SkyRift {
    static void draw(PoseStack.Pose pose,VertexConsumer out,float stage,float opening,float alpha,float time,boolean glow){
        Vec3 n=SummoningRitual.SKY_DIRECTION,c=n.scale(210),right=n.cross(new Vec3(0,1,0)).normalize(),up=right.cross(n).normalize();
        var rng=RandomSource.create(5498128);
        for(int arm=0;arm<9;arm++) {
            Vec3 previous=c;double angle=arm*Math.PI*2/9;float length=(22+rng.nextFloat()*23)*stage/5;
            for(int step=1;step<=8;step++){
                double jitter=(rng.nextFloat()-.5)*.5;
                Vec3 next=c.add(right.scale(Math.cos(angle+jitter)*length*step/8)).add(up.scale(Math.sin(angle+jitter)*length*step/8));
                Vec3 side=n.cross(next.subtract(previous)).normalize().scale(glow?.22:.85);
                face(pose,out,previous.subtract(side),previous.add(side),next.add(side),next.subtract(side),glow?0xB386F5:0x07020E,(int)(alpha*(glow?140:235)));
                previous=next;
            }
        }
        if(opening<=0)return;
        float grow=opening*opening*(3-2*opening);
        for(int i=0;i<48;i++){
            double a=i*Math.PI*2/48,b=(i+1)*Math.PI*2/48;
            float ripple=1+.035F*(float)Math.sin(i*.72+time*.07);
            Vec3 p1=ellipse(c,right,up,a,15*grow*ripple,26*grow*ripple),p2=ellipse(c,right,up,b,15*grow*ripple,26*grow*ripple);
            if(!glow)face(pose,out,c,p1,p2,c,0x020108,(int)(alpha*255));
            else {
                Vec3 q1=ellipse(c,right,up,a,(15*grow+1.2F)*ripple,(26*grow+1.2F)*ripple),q2=ellipse(c,right,up,b,(15*grow+1.2F)*ripple,(26*grow+1.2F)*ripple);
                face(pose,out,p1,q1,q2,p2,i%3==0?0x65DBF5:0xAE50EE,(int)(alpha*180));
            }
        }
    }
    private static Vec3 ellipse(Vec3 c,Vec3 r,Vec3 u,double a,double w,double h){return c.add(r.scale(Math.cos(a)*w)).add(u.scale(Math.sin(a)*h));}
    private static void face(PoseStack.Pose p,VertexConsumer out,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,int alpha){int color=(alpha<<24)|rgb;out.addVertex(p,(float)a.x,(float)a.y,(float)a.z).setColor(color);out.addVertex(p,(float)b.x,(float)b.y,(float)b.z).setColor(color);out.addVertex(p,(float)c.x,(float)c.y,(float)c.z).setColor(color);out.addVertex(p,(float)d.x,(float)d.y,(float)d.z).setColor(color);}
}
