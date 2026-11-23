package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.SummoningRitual;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RitualRenderer extends EntityRenderer<SummoningRitual,RitualRenderer.State> {
    private final ItemModelResolver resolver;
    public RitualRenderer(EntityRendererProvider.Context context){super(context);resolver=context.getItemModelResolver();}
    @Override public State createRenderState(){return new State();}
    @Override protected AABB getBoundingBoxForCulling(SummoningRitual entity, float partial) {
        return new AABB(entity.position(), SummoningRitual.arrivalPosition(entity.level(), entity.position())).inflate(42);
    }
    @Override public void extractRenderState(SummoningRitual entity,State s,float partial){
        super.extractRenderState(entity,s,partial);s.age=entity.age()+partial;
        s.mouth = SummoningRitual.arrivalPosition(entity.level(), entity.position()).subtract(entity.position());
        resolver.updateForNonLiving(s.item,DevourerMod.COSMIC_WORM.toStack(),ItemDisplayContext.GROUND,entity);
    }
    @Override public void submit(State s,PoseStack p,SubmitNodeCollector c,CameraRenderState camera){
        if (s.age < 132) {
            RiftMesh.submit(p, c, s.age, mesh -> wake(mesh, s.age, s.mouth));
            if (s.age < 120) {
                p.pushPose();
                p.translate(flight(s.age, s.mouth));
                p.rotateDegrees(Axis.YP, s.age * 3.5F);
                p.rotateDegrees(Axis.ZP, (float) (18 * Math.sin(s.age * .07) + 57 * RiftMesh.ease(58,86,s.age)));
                p.scale(1.25F,1.25F,1.25F);
                s.item.submit(p,c,0xF000F0,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,0);
                p.popPose();
            }
        }
        p.pushPose();
        p.translate(s.mouth);
        SkyRift.submit(p,c,s.age,0);
        p.popPose();
    }

    private static Vec3 flight(double age, Vec3 mouth) {
        double lift = RiftMesh.ease(0, 64, age);
        double angle = age * .085;
        double turn = lift * (1 - RiftMesh.ease(62, 78, age));
        Vec3 start = new Vec3(Math.cos(angle)*1.7*turn, 1 + 5.8*lift, Math.sin(angle)*1.7*turn);
        double t = RiftMesh.ease(76,120,age);
        Vec3 bend = new Vec3(10, mouth.y*.68, -3);
        return start.lerp(bend,t).lerp(bend.lerp(mouth,t),t);
    }

    private static void wake(RiftMesh mesh, double age, Vec3 mouth) {
        if (!mesh.glow || age < 8) return;
        for (int strand = 0; strand < 2; strand++) {
            for (int j = 0; j < 10; j++) {
                double t = age - j*1.2;
                if (t < 2 || t > 120) continue;
                Vec3 a = filament(t, strand, mouth), b = filament(t-1.2, strand, mouth);
                double fade = 1 - j/10.0;
                mesh.stroke(a,b,.035+.10*fade,.035+.085*fade,strand==0 ? 0x8AE6ED : 0xC49AFF,195*fade);
            }
        }
    }

    private static Vec3 filament(double time, int strand, Vec3 mouth) {
        double angle = time*.22 + strand*Math.PI;
        double radius = .32 + .72*RiftMesh.ease(6,52,time)*(1-RiftMesh.ease(77,116,time));
        return flight(time,mouth).add(Math.cos(angle)*radius, Math.sin(angle*.77)*radius*.38, Math.sin(angle)*radius);
    }
    public static final class State extends EntityRenderState {
        float age;
        Vec3 mouth = Vec3.ZERO;
        final ItemStackRenderState item = new ItemStackRenderState();
    }
}
