package dev.silent.devourer.client;

import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.entity.DevourerEntity;
import dev.silent.devourer.entity.LaserVolleyEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Camera offsets for one impact. Coincident rift, dash and bite events never add their peaks. */
record FirstPersonImpact(float fov, float yaw, float pitch, float roll) {
    static final FirstPersonImpact STILL = new FirstPersonImpact(0,0,0,0);

    private enum Pulse {
        FIRST_CRACK(1.5F,.17F,.32F,2,9,150), SECOND_CRACK(2.6F,.29F,.54F,2,11,150),
        THIRD_CRACK(3.8F,.43F,.81F,2,13,150), BREAKTHROUGH(5.2F,.60F,1.15F,2,15,150),
        DASH(3.1F,.32F,.83F,2,12,80), BITE(3.8F,.54F,1.06F,1,10,33), VOLLEY(.85F,.19F,.34F,1,7,90);

        final float fov, tilt, shake;
        final int rise, end, range;
        Pulse(float fov, float tilt, float shake, int rise, int end, int range) {
            this.fov=fov; this.tilt=tilt; this.shake=shake; this.rise=rise; this.end=end; this.range=range;
        }
    }

    static boolean isPlayerView(Minecraft mc) {
        return mc.player!=null && mc.player.isAlive() && !mc.player.isSpectator()
                && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity()==mc.player;
    }

    static FirstPersonImpact sample(Minecraft mc, DevourerEntity boss, float strength) {
        if (strength<=0 || !isPlayerView(mc)) return STILL;
        Vec3 eye=mc.player.getEyePosition();
        double yaw=Math.toRadians(mc.player.getYRot());
        Vec3 right=new Vec3(-Math.cos(yaw),0,-Math.sin(yaw));
        FirstPersonImpact strongest=STILL;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof CosmicHazard fx) {
                Pulse pulse=switch(fx.kind()) {
                    case CosmicHazard.CRACK -> switch ((int)fx.direction().x) {
                        case 1 -> Pulse.FIRST_CRACK; case 2 -> Pulse.SECOND_CRACK; default -> Pulse.THIRD_CRACK;
                    };
                    case CosmicHazard.PHASE_BREAK -> Pulse.BREAKTHROUGH;
                    case CosmicHazard.CHARGE_BURST -> Pulse.DASH;
                    case CosmicHazard.DASH_BITE -> Pulse.BITE;
                    default -> null;
                };
                if (pulse!=null) {
                    boolean ordinaryDash=(pulse==Pulse.DASH || pulse==Pulse.BITE) && !fx.phaseTwoWake();
                    strongest=peak(strongest,pulse,fx.age(),fx.position(),eye,right,ordinaryDash ? strength*.72F : strength);
                }
            } else if (boss!=null && entity instanceof LaserVolleyEntity volley) {
                for(int group=0;group<volley.groups().size();group++)
                    strongest=peak(strongest,Pulse.VOLLEY,volley.age()-volley.start(group),volley.position(),eye,right,strength);
            }
        }
        return strongest;
    }

    private static FirstPersonImpact peak(FirstPersonImpact current, Pulse pulse, int age, Vec3 source, Vec3 eye, Vec3 right, float strength) {
        if (age<=0 || age>=pulse.end || source.distanceToSqr(eye)>=pulse.range*pulse.range) return current;
        Vec3 offset=source.subtract(eye);
        double envelope=RiftMesh.ease(0,pulse.rise,age)*(1-RiftMesh.ease(pulse.rise,pulse.end,age));
        float gain=(float)(strength*envelope*(1-RiftMesh.ease(pulse.range*.22,pulse.range,offset.length())));
        float fov=pulse.fov*gain;
        if (fov<=current.fov) return current;
        // Slow recoil and a faster damped vibration share the impact's clock, independent of frame rate.
        float tilt=pulse.tilt*gain*(float)(1-1.55*RiftMesh.ease(pulse.rise,pulse.end*.73,age));
        float side=(float)Mth.clamp(offset.dot(right)/Math.max(3,offset.horizontalDistance()),-1,1);
        float shake=pulse.shake*gain*(float)(1-RiftMesh.ease(3,Math.min(12,pulse.end),age));
        double wave=age*(Math.PI*2/3.65)+side*.75;
        float yawShake=shake*.82F*(float)Math.sin(wave);
        float pitchShake=shake*.72F*(float)Math.cos(wave*.88+.25);
        float rollShake=shake*.61F*(float)Math.sin(wave*1.07+.95);
        return new FirstPersonImpact(fov,yawShake,-tilt+pitchShake,side*tilt*.8F+rollShake);
    }
}
