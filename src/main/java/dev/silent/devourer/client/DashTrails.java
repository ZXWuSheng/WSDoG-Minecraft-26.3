package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

final class DashTrails {
    static void submit(Vec3 direction, PoseStack pose, SubmitNodeCollector collector) {
        Vec3 d = direction.normalize().scale(-1);
        pose.pushPose(); pose.translate(0, 2.36, 0);
        pose.rotate(new Quaternionf().rotationTo(0, 1, 0, (float)d.x, (float)d.y, (float)d.z));
        int opacity = ClientConfig.LOW_FLASH.get() ? 45 : 110;
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(DevourerMod.id("textures/gui/fx_white.png"), true), (p,b) -> {
            for (int arm=0; arm<6; arm++) for (int step=0; step<12; step++) {
                double angle=arm*Math.PI/3;
                float y=step*2, y2=y+2, r=1.3F + step*.06F, r2=r+.06F;
                float x=(float)Math.cos(angle)*r, z=(float)Math.sin(angle)*r;
                float x2=(float)Math.cos(angle)*r2, z2=(float)Math.sin(angle)*r2;
                float w=.28F*(1-step/13F), dx=(float)Math.cos(angle+Math.PI/2)*w, dz=(float)Math.sin(angle+Math.PI/2)*w;
                int color=((int)(opacity*(1-step/12F))<<24)|(arm%2==0?0x7FFBFF:0xCA77FF);
                v(p,b,x-dx,y,z-dz,color); v(p,b,x+dx,y,z+dz,color); v(p,b,x2+dx,y2,z2+dz,color); v(p,b,x2-dx,y2,z2-dz,color);
                v(p,b,x2-dx,y2,z2-dz,color); v(p,b,x2+dx,y2,z2+dz,color); v(p,b,x+dx,y,z+dz,color); v(p,b,x-dx,y,z-dz,color);
            }
        });
        pose.popPose();
    }
    private static void v(PoseStack.Pose p, VertexConsumer b, float x, float y, float z, int color) {
        b.addVertex(p,x,y,z).setColor(color).setUv(.5F,.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(p,0,1,0);
    }
}
