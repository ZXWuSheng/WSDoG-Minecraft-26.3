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
        return e.getBoundingBox().inflate(e.kind() >= CosmicHazard.VORTEX ? 100 : e.kind() == CosmicHazard.LASER ? 56 : 9);
    }
    @Override public void extractRenderState(CosmicHazard e, State s, float partial) {
        super.extractRenderState(e, s, partial); s.kind = e.kind(); s.age = e.age() + partial; s.lifetime = e.lifetime(); s.warning = e.warningTicks(); s.direction = e.direction();
        s.seed=e.getUUID().getLeastSignificantBits();
        s.intakeAt = e.intakeAt(); s.sealedAt = e.sealedAt();
        s.phaseTwoWake = e.phaseTwoWake();
        s.fanShot = e.fanShot();
    }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (s.kind==CosmicHazard.CHARGE_RING || s.kind==CosmicHazard.CHARGE_BURST) {
            double distance = Math.sqrt(camera.pos.distanceToSqr(s.x, s.y, s.z));
            ReferenceEffects.chargeWake(s, pose, collector, .35 + .65 * RiftMesh.ease(3, 15, distance));
            return;
        }
        switch (s.kind) {
            case CosmicHazard.DASH_BITE -> {
                DashEffects.bite(s,pose,collector,Math.sqrt(camera.pos.distanceToSqr(s.x,s.y,s.z)));
                return;
            }
            case CosmicHazard.BURST, CosmicHazard.CONTACT_SPARK -> {
                double distance=Math.sqrt(camera.pos.distanceToSqr(s.x,s.y,s.z));
                ReferenceEffects.impact(s,pose,collector,.28+.72*RiftMesh.ease(2,8,distance));return;
            }
            case CosmicHazard.LASER -> { LaserVolleyRenderer.projectile(s,pose,collector,camera); return; }
            case CosmicHazard.ARRIVAL_RIFT -> {
                float closing = 1 - net.minecraft.util.Mth.clamp((s.lifetime - s.age) / CosmicHazard.ARRIVAL_CLOSE_TICKS, 0F, 1F);
                SkyRift.submit(pose, collector, dev.silent.devourer.entity.SummoningRitual.ARRIVAL + s.age, closing);
                return;
            }
            case CosmicHazard.VORTEX -> { PhaseVortex.submit(s, pose, collector); return; }
            case CosmicHazard.CRACK -> { PhaseFracture.beat(pose, collector, s.age, (int) s.direction.x); return; }
            case CosmicHazard.PHASE_BREAK -> { PhaseFracture.phase(pose, collector, PhaseFracture.LAUNCH + s.age); return; }
            case CosmicHazard.RIFT -> { PhaseFracture.combatRift(s, pose, collector); return; }
        }
        if(s.kind==CosmicHazard.FIREBALL) {
            double distance=Math.sqrt(camera.pos.distanceToSqr(s.x,s.y,s.z));
            ReferenceEffects.fireball(s,pose,collector,camera.isFirstPerson ? RiftMesh.ease(2.5,15,distance) : 1);
            return;
        }
        if(s.kind>=CosmicHazard.VORTEX){ReferenceEffects.submit(s,pose,collector);return;}
        pose.pushPose();
        if (s.kind == CosmicHazard.PORTAL) {
            Vec3 d = s.direction.normalize();
            pose.rotate(new Quaternionf().rotationTo(0, 0, 1, (float)d.x, (float)d.y, (float)d.z));
            pose.scale(1.5F, 1.5F, 1.5F);
        }
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(BEAM, true), (p, b) -> {
            if (s.kind == CosmicHazard.PORTAL) {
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
        float radius = s.kind == CosmicHazard.PORTAL ? 5.5F : 1.4F;
        int tint = s.kind == CosmicHazard.PORTAL ? 0x307A35D8 : 0x99B388FF;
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
    public static final class State extends EntityRenderState {
        int kind, lifetime, warning, intakeAt, sealedAt;
        float age;
        long seed;
        boolean phaseTwoWake, fanShot;
        Vec3 direction = Vec3.ZERO;
    }
}
