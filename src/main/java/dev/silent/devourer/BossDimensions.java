package dev.silent.devourer;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Uniform visual scale with measured model envelopes and generous targeting margins. */
public final class BossDimensions {
    public static final float MODEL_SCALE = 6.3F;
    public static final float HEAD_WIDTH = 17.7F, BODY_WIDTH = 10.2F;
    public static final double PART_CENTER_Y = 3.54375, SPACING = 6.3, HIT_PADDING = .8;
    public static final double HEAD_CONTACT = 7.2, BODY_CONTACT = 6.1;
    /** Envelope includes cube rotations, the model offset, and jaw openings from 0 to 40 degrees. */
    public static AABB bounds(Vec3 position, float yaw, float pitch, boolean head) {
        double cy=head?-.01875:.0125,cz=head?-.442262:.1125;
        double hx=head?1.271:.679,hy=head?.28125:.3125,hz=head?.911012:.6225;
        double y=Math.toRadians(180-yaw),p=Math.toRadians(-pitch),c=Math.cos(y),s=Math.sin(y),cp=Math.cos(p),sp=Math.sin(p);
        double yy=cp*cy-sp*cz,zz=sp*cy+cp*cz;
        double wx=s*zz*MODEL_SCALE,wy=yy*MODEL_SCALE,wz=c*zz*MODEL_SCALE;
        double ex=(Math.abs(c)*hx+Math.abs(s*sp)*hy+Math.abs(s*cp)*hz)*MODEL_SCALE+HIT_PADDING;
        double ey=(Math.abs(cp)*hy+Math.abs(sp)*hz)*MODEL_SCALE+HIT_PADDING;
        double ez=(Math.abs(s)*hx+Math.abs(c*sp)*hy+Math.abs(c*cp)*hz)*MODEL_SCALE+HIT_PADDING;
        return new AABB(position.x+wx-ex,position.y+PART_CENTER_Y+wy-ey,position.z+wz-ez,
                position.x+wx+ex,position.y+PART_CENTER_Y+wy+ey,position.z+wz+ez);
    }
    private BossDimensions() { }
}
