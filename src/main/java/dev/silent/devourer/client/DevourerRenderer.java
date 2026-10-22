package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.entity.DevourerEntity;
import dev.silent.devourer.entity.DevourerSegment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** Licensed original geometry; one uniform scale for all parts. */
public final class DevourerRenderer<T extends Entity> extends EntityRenderer<T, DevourerRenderer.State> {
    private final ItemModelResolver resolver;
    private ItemStack head, body, tail, leftJaw, rightJaw;

    public DevourerRenderer(EntityRendererProvider.Context context) {
        super(context);
        resolver = context.getItemModelResolver();
    }
    @Override public State createRenderState() { return new State(); }
    @Override protected int getBlockLightLevel(T entity, net.minecraft.core.BlockPos pos) { return Math.max(10, super.getBlockLightLevel(entity, pos)); }
    @Override protected AABB getBoundingBoxForCulling(T entity, float partialTick) {
        return super.getBoundingBoxForCulling(entity, partialTick).inflate(5);
    }
    @Override public void extractRenderState(T entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        // 26.3 binds item components after the initial renderer resource reload.
        if (head == null) {
            head = DevourerMod.HEAD_MODEL.toStack();
            body = DevourerMod.BODY_MODEL.toStack();
            tail = DevourerMod.TAIL_MODEL.toStack();
            leftJaw = DevourerMod.JAW_LEFT.toStack(); rightJaw = DevourerMod.JAW_RIGHT.toStack();
        }
        state.yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        state.pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        DevourerEntity owner = entity instanceof DevourerEntity boss ? boss : ((DevourerSegment)entity).owner();
        state.head = entity instanceof DevourerEntity;
        state.charging = state.head && owner != null && owner.chargeTell() == 2;
        state.direction = entity.getLookAngle();
        state.deathScale = owner == null || !state.head || owner.deathTime < 182 ? 1 : 1 - Mth.clamp((owner.deathTime + partialTick - 182) / 6F, 0, 1);
        if (owner != null && owner.phase() == DevourerEntity.Phase.TRANSITION && owner.transitionStep() >= 2
                && entity.position().distanceToSqr(owner.transitionCenter()) < 49) state.deathScale = 0;
        state.hurt = entity instanceof DevourerEntity head ? head.hitFlash() : ((DevourerSegment)entity).hitFlash();
        state.jawAngle = owner == null ? 0 : owner.jawOpening(partialTick);
        state.jawAngle *= (float)Math.min(1, entity.tickCount / 10.0);
        ItemStack stack = entity instanceof DevourerSegment part ? (part.isTail() ? tail : body) : head;
        resolver.updateForNonLiving(state.model, stack, ItemDisplayContext.NONE, entity);
        if (state.head) {
            if(state.leftJaw==null){state.leftJaw=new ItemStackRenderState();state.rightJaw=new ItemStackRenderState();}
            resolver.updateForNonLiving(state.leftJaw, leftJaw, ItemDisplayContext.NONE, entity);
            resolver.updateForNonLiving(state.rightJaw, rightJaw, ItemDisplayContext.NONE, entity);
        }
    }
    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.deathScale <= 0) return;
        pose.pushPose();
        pose.translate(0, BossDimensions.PART_CENTER_Y, 0);
        // Models face -Z; Minecraft yaw zero faces +Z.
        pose.rotateDegrees(Axis.YP, 180 - state.yaw);
        pose.rotateDegrees(Axis.XP, -state.pitch);
        pose.scale(BossDimensions.MODEL_SCALE, BossDimensions.MODEL_SCALE, BossDimensions.MODEL_SCALE);
        pose.scale(state.deathScale, state.deathScale, state.deathScale);
        pose.translate(0, 0.2, 0);
        int light = state.lightCoords;
        state.model.submit(pose, collector, light, OverlayTexture.pack(0, state.hurt), state.outlineColor);
        if (state.head) {
            jaw(state.leftJaw, pose, collector, light, state, (2.75F / 16) - .5F, state.jawAngle);
            jaw(state.rightJaw, pose, collector, light, state, (13.25F / 16) - .5F, -state.jawAngle);
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
    private static void jaw(ItemStackRenderState model, PoseStack pose, SubmitNodeCollector collector, int light, State state, float x, float angle) {
        float y = (4.5F / 16) - .5F, z = (4F / 16) - .5F;
        pose.pushPose(); pose.translate(x, y, z); pose.rotateDegrees(Axis.YP, angle); pose.translate(-x, -y, -z);
        model.submit(pose, collector, light, OverlayTexture.pack(0, state.hurt), state.outlineColor); pose.popPose();
    }
    public static final class State extends EntityRenderState {
        final ItemStackRenderState model = new ItemStackRenderState();
        ItemStackRenderState leftJaw, rightJaw;
        float yaw, pitch;
        boolean hurt, head;
        boolean charging;
        net.minecraft.world.phys.Vec3 direction = net.minecraft.world.phys.Vec3.ZERO;
        float jawAngle, deathScale = 1;
    }
}
