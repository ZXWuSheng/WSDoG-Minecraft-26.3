package dev.silent.devourer.client;

import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Cosmetic particles only; persistent geometry carries all danger information. */
@EventBusSubscriber(modid = DevourerMod.ID, value = Dist.CLIENT)
public final class CosmicParticles {
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        boolean low = ClientConfig.LOW_FLASH.get();
        if (low && mc.level.getGameTime() % 3 != 0) return;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity.distanceToSqr(mc.player) > 120 * 120) continue;
            if (entity instanceof CosmicHazard fx) {
                Vec3 pos = fx.position(), d = fx.direction().normalize();
                if (fx.kind() == CosmicHazard.PORTAL) {
                    Vec3 u = d.cross(Math.abs(d.y) > .9 ? new Vec3(1,0,0) : new Vec3(0,1,0)).normalize();
                    Vec3 v = d.cross(u);
                    for (int i=0; i<5; i++) {
                        double angle = fx.age() * .18 + i * Math.PI * .4;
                        Vec3 radial = u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
                        Vec3 point = pos.add(radial.scale(4.3 + .4 * Math.sin(angle * 3)));
                        mc.level.addParticle(i == 0 ? ParticleTypes.END_ROD : ParticleTypes.REVERSE_PORTAL,
                                point.x, point.y, point.z, -radial.x * .08, -radial.y * .08, -radial.z * .08);
                    }
                } else if (fx.kind() == CosmicHazard.FIREBALL || fx.activeLaser()) {
                    int count = fx.activeLaser() ? 2 : 4;
                    for (int i=0; i<count; i++) {
                        Vec3 point = pos.subtract(d.scale(i * .5));
                        mc.level.addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.WITCH,
                                point.x, point.y, point.z, -d.x * .05, -d.y * .05, -d.z * .05);
                    }
                }
            } else if (entity instanceof DevourerEntity boss && boss.isAlive()) {
                if (boss.phase() == DevourerEntity.Phase.CHARGE) {
                    // Client parts are tracked independently; head wake is enough to avoid unbounded work.
                    Vec3 p = boss.position().add(0, 2, 0), v = boss.getLookAngle().scale(-.15);
                    for (int i=0; i<6; i++) {
                        double a = boss.tickCount * .3 + i * Math.PI / 3;
                        mc.level.addParticle(ParticleTypes.END_ROD, p.x + Math.cos(a)*1.5, p.y + Math.sin(a)*1.5, p.z, v.x, v.y, v.z);
                    }
                } else if (boss.phase() == DevourerEntity.Phase.WINDUP || boss.phase() == DevourerEntity.Phase.TRANSITION) {
                    Vec3 p = boss.position().add(0, 2, 0);
                    double a = boss.tickCount * .35;
                    mc.level.addParticle(ParticleTypes.REVERSE_PORTAL, p.x+Math.cos(a)*4, p.y, p.z+Math.sin(a)*4, -Math.cos(a)*.2, 0, -Math.sin(a)*.2);
                }
            }
        }
    }
    private CosmicParticles() {}
}
