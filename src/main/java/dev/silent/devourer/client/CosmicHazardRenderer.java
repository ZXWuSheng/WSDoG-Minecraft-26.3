package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.CosmicHazard;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Full-bright layered geometry remains visible with particles disabled. */
public final class CosmicHazardRenderer extends EntityRenderer<CosmicHazard, CosmicHazardRenderer.State> {
    private static final Identifier BEAM = DevourerMod.id("textures/gui/fx_white.png");
    private static final Identifier GLOW = DevourerMod.id("textures/gui/fx_glow.png");
    public CosmicHazardRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(CosmicHazard e, float partial) {
        if(e.kind()==CosmicHazard.DASH_TRACK)return new AABB(e.position(),e.position().add(e.direction())).inflate(9);
        return e.getBoundingBox().inflate(e.kind() >= CosmicHazard.VORTEX ? 100 : e.kind() == CosmicHazard.LASER ? 56 : 9);
    }
    @Override public void extractRenderState(CosmicHazard e, State s, float partial) {
        super.extractRenderState(e, s, partial); s.kind = e.kind(); s.age = e.age() + partial; s.lifetime = e.lifetime(); s.warning = e.warningTicks(); s.direction = e.direction();
        s.seed=e.getUUID().getLeastSignificantBits();
    }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if(s.kind==CosmicHazard.DASH_TRACK){DashTrackRenderer.submit(s,pose,collector,camera);return;}
        if(s.kind==CosmicHazard.FIREBALL||s.kind>=CosmicHazard.VORTEX){ReferenceEffects.submit(s,pose,collector);return;}
        pose.pushPose();
        if (s.kind == CosmicHazard.PORTAL) {
            Vec3 d = s.direction.normalize();
            pose.rotate(new Quaternionf().rotationTo(0, 0, 1, (float)d.x, (float)d.y, (float)d.z));
            pose.scale(1.5F, 1.5F, 1.5F);
        } else if (s.kind == CosmicHazard.LASER) {
            Vec3 d = s.direction.lengthSqr() < .001 ? new Vec3(0, 0, 1) : s.direction.normalize();
            pose.rotate(new Quaternionf().rotationTo(0, 1, 0, (float)d.x, (float)d.y, (float)d.z));
            if (s.age >= s.warning) pose.translate(0, -CosmicHazard.LASER_LENGTH, 0);
        }
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(BEAM, true), (p, b) -> {
            if (s.kind == CosmicHazard.LASER) {
                boolean active = s.age >= s.warning;
                float progress = Math.min(1, s.age / s.warning);
                float length = active ? CosmicHazard.LASER_LENGTH : 54;
                beam(p, b, active ? .46F : .025F, length, active ? 0x45B35AFF : 0x707F79FF, s.age);
                beam(p, b, active ? .24F : .012F, length, active ? 0xDDC878FF : 0xBB83DEFF, s.age);
                if (active) beam(p, b, .075F, length, 0xFFFFEEFF, s.age);
                else {
                    sphere(p, b, .12F + progress * .24F, 0xCCEEA5FF);
                    ring(p, b, .35F + progress * .3F, .4F + progress * .3F, 0xCC71F7FF, s.age, true);
                }
            } else if (s.kind == CosmicHazard.PORTAL) {
                float open = Math.max(0, Math.min(1, Math.min(s.age / 15, (s.lifetime - s.age) / 12)));
                ring(p, b, 2.2F * open, 3.4F * open, 0x407C2CD7, s.age, false);
                ring(p, b, 2.35F * open, 2.65F * open, 0xEE7AEFFF, -s.age, false);
                ring(p, b, 3F * open, 3.16F * open, 0xCCEF7BFF, s.age, false);
                ring(p, b, 0, 2.3F * open, 0xB0090523, s.age, false);
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6 + s.age * .018;
                    float x = (float)Math.cos(angle) * 2.85F * open, y = (float)Math.sin(angle) * 2.85F * open;
                    float size = .09F * open;
                    vertex(p,b,x-size,y-size,.02F,0,0,0xFFE6BCFF); vertex(p,b,x+size,y-size,.02F,1,0,0xFFE6BCFF);
                    vertex(p,b,x+size,y+size,.02F,1,1,0xFFE6BCFF); vertex(p,b,x-size,y+size,.02F,0,1,0xFFE6BCFF);
                    vertex(p,b,x-size,y+size,-.02F,0,1,0xFFE6BCFF); vertex(p,b,x+size,y+size,-.02F,1,1,0xFFE6BCFF);
                    vertex(p,b,x+size,y-size,-.02F,1,0,0xFFE6BCFF); vertex(p,b,x-size,y-size,-.02F,0,0,0xFFE6BCFF);
                }
            } else if (s.kind == CosmicHazard.BURST) {
                float radius = .2F + s.age * .19F;
                int alpha = (int)((ClientConfig.LOW_FLASH.get() ? 65 : 150) * Math.max(0, 1 - s.age / s.lifetime));
                ring(p, b, radius, radius + .25F, (alpha << 24) | 0xC577FF, s.age, true);
            } else {
                float pulse = ClientConfig.LOW_FLASH.get() ? 0 : (float)Math.sin(s.age * .4) * .06F;
                sphere(p, b, .44F + pulse, 0x65B74EEB);
                sphere(p, b, .27F, 0xDDD45FEF);
                sphere(p, b, .14F, 0xFFFFE8FF);
                ring(p, b, .35F, .48F, 0xFF69EEFF, s.age, true);
            }
        });
        pose.popPose();
        // Soft radial halos are camera-facing and depth-tested, so brightness is visible without a shader pack.
        pose.pushPose(); pose.rotate(camera.orientation);
        float radius = s.kind == CosmicHazard.PORTAL ? 5.5F : s.kind == CosmicHazard.BURST ? .8F + s.age * .18F : 1.4F;
        int tint = s.kind == CosmicHazard.PORTAL ? 0x307A35D8 : s.kind == CosmicHazard.BURST ? 0x509968EA : 0x99B388FF;
        if (ClientConfig.LOW_FLASH.get()) tint = (tint & 0x00FFFFFF) | 0x30000000;
        float fade = Math.max(0, Math.min(1, (s.lifetime - s.age) / 12F));
        tint = (tint & 0x00FFFFFF) | ((int)((tint >>> 24) * fade) << 24);
        final int color = tint;
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(GLOW, true), (p,b) -> {
            vertex(p,b,-radius,-radius,0,0,1,color); vertex(p,b,radius,-radius,0,1,1,color);
            vertex(p,b,radius,radius,0,1,0,color); vertex(p,b,-radius,radius,0,0,0,color);
        });
        pose.popPose();
    }
    private static void beam(PoseStack.Pose p, VertexConsumer b, float r, float height, int color, float age) {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6, c = (i + 1) * Math.PI / 6;
            float x1 = (float)Math.cos(a)*r, z1 = (float)Math.sin(a)*r, x2 = (float)Math.cos(c)*r, z2 = (float)Math.sin(c)*r;
            vertex(p,b,x1,0,z1,0,0,color); vertex(p,b,x1,height,z1,0,1,color);
            vertex(p,b,x2,height,z2,1,1,color); vertex(p,b,x2,0,z2,1,0,color);
        }
    }
    private static void ring(PoseStack.Pose p, VertexConsumer b, float inner, float outer, int color, float age, boolean ground) {
        for (int i=0;i<48;i++) {
            double a = i*Math.PI/24 + age*.012, c = (i+1)*Math.PI/24 + age*.012;
            ringVertex(p,b,a,inner,0,0,color,ground); ringVertex(p,b,c,inner,1,0,color,ground);
            ringVertex(p,b,c,outer,1,1,color,ground); ringVertex(p,b,a,outer,0,1,color,ground);
            if (!ground) {
                ringVertex(p,b,a,outer,0,1,color,false); ringVertex(p,b,c,outer,1,1,color,false);
                ringVertex(p,b,c,inner,1,0,color,false); ringVertex(p,b,a,inner,0,0,color,false);
            }
        }
    }
    private static void ringVertex(PoseStack.Pose p, VertexConsumer b, double angle, float r, float u, float v, int color, boolean ground) {
        float x=(float)Math.cos(angle)*r, y=(float)Math.sin(angle)*r;
        vertex(p,b,x,ground?.08F:y,ground?y:0,u,v,color);
    }
    private static void vertex(PoseStack.Pose p, VertexConsumer b, float x, float y, float z, float u, float v, int color) {
        b.addVertex(p,x,y,z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(p,0,1,0);
    }
    private static void sphere(PoseStack.Pose p, VertexConsumer b, float radius, int color) {
        for (int lat=0; lat<8; lat++) for (int lon=0; lon<12; lon++) {
            double a=lat*Math.PI/8, c=(lat+1)*Math.PI/8, u=lon*Math.PI/6, v=(lon+1)*Math.PI/6;
            sphereVertex(p,b,radius,a,u,color); sphereVertex(p,b,radius,a,v,color);
            sphereVertex(p,b,radius,c,v,color); sphereVertex(p,b,radius,c,u,color);
        }
    }
    private static void sphereVertex(PoseStack.Pose p, VertexConsumer b, float r, double lat, double lon, int color) {
        vertex(p,b,(float)(r*Math.sin(lat)*Math.cos(lon)),(float)(r*Math.cos(lat)),(float)(r*Math.sin(lat)*Math.sin(lon)),.5F,.5F,color);
    }
    public static final class State extends EntityRenderState { int kind, lifetime, warning; float age; long seed; Vec3 direction = Vec3.ZERO; }
}
