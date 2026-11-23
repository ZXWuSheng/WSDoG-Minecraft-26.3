package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Portal-local geometry. The inner material is sampled in space as the aperture opens. */
final class RiftMesh {
    static final double TURN = Math.PI * 2;
    private static final Identifier INTERIOR = DevourerMod.id("textures/effect/rift_interior.png");
    private enum Layer { BACKING, MATERIAL, LIGHT }
    final boolean glow, quiet;
    final int motes;
    private final PoseStack.Pose pose;
    private final VertexConsumer vertices;
    private final Layer layer;
    private final double driftU, driftV;

    private RiftMesh(PoseStack.Pose pose, VertexConsumer vertices, Layer layer, boolean quiet, int motes, double time) {
        this.pose = pose;
        this.vertices = vertices;
        this.layer = layer;
        this.glow = layer == Layer.LIGHT;
        this.quiet = quiet;
        this.motes = motes;
        driftU = .042 * Math.sin(time * .012);
        driftV = .034 * Math.sin(time * .017 + .8);
    }

    interface Drawing { void draw(RiftMesh mesh); }

    static void submit(PoseStack pose, SubmitNodeCollector collector, double time, Drawing drawing) {
        boolean quiet = ClientConfig.LOW_FLASH.get();
        int motes = switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> 18;
            case DECREASED -> 9;
            case MINIMAL -> 0;
        };
        // Separate extinction from emitted light. Neither surface writes depth over the bright rim.
        boolean perPixelTransparency = Minecraft.getInstance().gameRenderer.useImprovedTransparency();
        if (!perPixelTransparency) {
            collector.order(-1).submitCustomGeometry(pose, CosmicRenderTypes.SURFACE_TYPE,
                    (p, v) -> drawing.draw(new RiftMesh(p, v, Layer.BACKING, quiet, motes, time)));
        }
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(INTERIOR),
                (p, v) -> drawing.draw(new RiftMesh(p, v, Layer.MATERIAL, quiet, motes, time)));
        collector.order(1).submitCustomGeometry(pose, perPixelTransparency ? CosmicRenderTypes.RIFT_EDGE : CosmicRenderTypes.ADDITIVE,
                (p, v) -> drawing.draw(new RiftMesh(p, v, Layer.LIGHT, quiet, motes, time)));
    }

    static void faceOut(PoseStack pose, Vec3 normal) {
        pose.rotateDegrees(Axis.YP, (float) Math.toDegrees(Math.atan2(normal.x, normal.z)));
        pose.rotateDegrees(Axis.XP, (float) -Math.toDegrees(Math.asin(Mth.clamp(normal.y, -1, 1))));
    }

    static double ease(double start, double end, double time) {
        double t = Mth.clamp((time - start) / (end - start), 0, 1);
        return t * t * (3 - 2 * t);
    }

    static double cycle(double turns) { return turns - Math.floor(turns); }

    static Vec3 polar(double radius, double angle, double depth) {
        return new Vec3(radius * Math.cos(angle), radius * Math.sin(angle), depth);
    }

    void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int near, int far, double alpha) {
        if (alpha < 1) return;
        int opacity = (int) Math.min(255, glow && quiet ? alpha * .58 : alpha) << 24;
        vertex(a, opacity | near);
        vertex(b, opacity | near);
        vertex(c, opacity | far);
        vertex(d, opacity | far);
    }

    void triangle(Vec3 a, Vec3 b, Vec3 c, int base, int tip, double alpha) {
        quad(a, b, c, c, base, tip, alpha);
    }

    void stroke(Vec3 a, Vec3 b, double widthA, double widthB, int color, double alpha) {
        Vec3 d = b.subtract(a);
        Vec3 side = new Vec3(-d.y, d.x, 0).normalize();
        if (side.lengthSqr() < .5) side = new Vec3(1, 0, 0);
        Vec3 start = side.scale(widthA), end = side.scale(widthB);
        quad(a.subtract(start), a.add(start), b.add(end), b.subtract(end), color, color, alpha);
    }

    private void vertex(Vec3 point, int color) {
        int tint = layer == Layer.BACKING ? (color & 0xff000000) | 0x040614 : color;
        var v = vertices.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(tint);
        if (layer == Layer.MATERIAL) {
            float u = (float) (.5 + (point.x + point.z*.24) / 65 + driftU);
            float t = (float) (.5 - (point.y - point.z*.28) / 58 + driftV);
            v.setUv(u,t).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose,0,0,1);
        }
    }
}
