package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.entity.LaserVolleyEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Cyan telegraphs, chromatic fringes, dark cores and a bright firing flash. */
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
            float flash = active && !ClientConfig.LOW_FLASH.get() ? 1 + .3F * (float)Math.exp(-(age - entity.start(group)) * .55F) : 1;
            int index = 0;
            for (var beam : entity.groups().get(group)) {
                s.beams.add(new Visual(beam.origin(), entity.direction(beam), beam.length(), beam.radius(), warning,
                        fade, flash, visibility, age, age / entity.warning(), ++index));
            }
        }
    }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Vec3 cameraRelative = camera.pos.subtract(s.x, s.y, s.z);
        collector.submitCustomGeometry(pose, CosmicRenderTypes.ADDITIVE, (p, b) -> {
            for (Visual v : s.beams) {
                if (v.warning) {
                    float pulse = ClientConfig.LOW_FLASH.get() ? .8F : .6F + .4F * (float)Math.sin(v.age * (.5F + v.progress * .7F));
                    int alpha = (int)((80 + 60 * Math.min(1, v.progress)) * pulse * v.visibility);
                    if (v.radius > 0) {
                        beam(p,b,v,cameraRelative, v.radius * .35F, 0x9628FF, (int)(alpha * .8F), Vec3.ZERO);
                        beam(p,b,v,cameraRelative,.12F,0xDC8CFF,alpha,Vec3.ZERO);
                    } else beam(p,b,v,cameraRelative,.06F,0x50FFFF,alpha,Vec3.ZERO);
                    continue;
                }
                boolean big = v.radius > 0;
                float flicker = ClientConfig.LOW_FLASH.get() ? 1 : .9F + .1F * (float)Math.sin(v.age * 1.7F + v.index * 2.3999F);
                float width = v.flash * flicker * (.35F + .65F * v.fade);
                float half = big ? v.radius * 1.05F : .65F;
                Vec3 side = side(v,cameraRelative), shift = side.scale((big ? .6 : .12) + .05 * Math.sin(v.age * .9 + v.index * 2.3999));
                beam(p,b,v,cameraRelative,half * width,big ? 0xFF2828 : 0x3CD2FF,(int)(24 * v.fade),shift);
                beam(p,b,v,cameraRelative,half * width,big ? 0x28DCFF : 0x1E8CDC,(int)(24 * v.fade),shift.scale(-1));
                if (big) beam(p,b,v,cameraRelative,half * 1.25F * width,0x963CFF,(int)(70 * v.fade),Vec3.ZERO);
                beam(p,b,v,cameraRelative,(big ? v.radius : .52F) * width,big ? 0xFF3CEB : 0x46D7FF,(int)((big ? 100 : 85) * v.fade),Vec3.ZERO);
                beam(p,b,v,cameraRelative,(big ? v.radius * .08F : .045F) * width,big ? 0xFFF0FF : 0xDCFAFF,(int)(175 * v.fade),Vec3.ZERO);
            }
        });
        collector.order(2).submitCustomGeometry(pose, CosmicRenderTypes.SURFACE_TYPE, (p,b) -> {
            for (Visual v : s.beams) if (!v.warning) {
                float flicker = ClientConfig.LOW_FLASH.get() ? 1 : .9F + .1F * (float)Math.sin(v.age * 1.7F + v.index * 2.3999F);
                beam(p,b,v,cameraRelative,(v.radius > 0 ? v.radius * .45F : .38F) * v.flash * flicker * (.35F + .65F * v.fade),0x08000E,(int)(235 * v.fade * flicker),Vec3.ZERO);
            }
        });
    }
    private static Vec3 side(Visual v, Vec3 cameraRelative) {
        Vec3 direction=v.direction;
        Vec3 side=direction.cross(cameraRelative.subtract(v.origin.add(direction.scale(v.length*.5))));
        if(side.lengthSqr()<1e-6)side=direction.cross(new Vec3(0,1,0));
        return (side.lengthSqr() < 1e-6 ? direction.cross(new Vec3(1,0,0)) : side).normalize();
    }
    private static void beam(PoseStack.Pose p, VertexConsumer b, Visual v, Vec3 cameraRelative, float width, int rgb, int alpha, Vec3 shift) {
        Vec3 start = v.origin.add(shift), end = start.add(v.direction.scale(v.length));
        Vec3 side = side(v,cameraRelative);
        ribbon(p,b,start,end,side.scale(width),rgb,alpha);
    }
    private static void ribbon(PoseStack.Pose p, VertexConsumer b, Vec3 a, Vec3 z, Vec3 side, int rgb, int alpha) {
        Vec3[] points = {a.subtract(side),a.add(side),z.add(side),z.subtract(side)};
        for (Vec3 point : points) vertex(p,b,point,rgb,alpha);

    }
    private static void vertex(PoseStack.Pose p, VertexConsumer b, Vec3 v, int rgb, int alpha) {
        b.addVertex(p,(float)v.x,(float)v.y,(float)v.z).setColor((alpha << 24) | rgb);
    }
    private record Visual(Vec3 origin, Vec3 direction, float length, float radius, boolean warning,
                          float fade, float flash, float visibility, float age, float progress, int index) { }
    public static final class State extends EntityRenderState { List<Visual> beams = List.of(); }
}
