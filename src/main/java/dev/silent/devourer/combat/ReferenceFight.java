package dev.silent.devourer.combat;

import dev.silent.devourer.BossSounds;
import dev.silent.devourer.BossConfig;
import dev.silent.devourer.BossDimensions;
import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.entity.DevourerEntity;
import dev.silent.devourer.entity.LaserVolleyEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import static dev.silent.devourer.entity.DevourerEntity.Phase.*;

/** Server choreography matching the supplied DoG 1.2.0 attack timings and geometry. */
public final class ReferenceFight {
    public static final int DASH_WINDUP_TICKS=35;
    private final DevourerEntity boss;
    private int elapsed, charge, chargeTicks, weaveTicks, transitionStep, stepTicks, volleys, nextVolley, approachTicks, lunges;
    private double angle, precession;
    private Vec3 committed = new Vec3(0,0,1), weave = Vec3.ZERO, center, rift;
    private boolean orbitReady, lastMaelstrom, diving;
    private LaserPatterns.Pattern lastPattern;
    private CosmicHazard vortex;
    private DashRoute dash;
    private double biteTravel = -1;
    private int windupTicks, dashTicks, nextEvadeTick;
    public ReferenceFight(DevourerEntity boss) { this.boss = boss; }
    public DashRoute committedDash() { return dash; }
    private float health() { return boss.getHealth() / boss.getMaxHealth(); }
    private double tempo() { return (health() <= .30 ? .75 : 1) * (boss.phaseTwo() ? .8 : 1) * boss.stats().tempo(); }
    public double speed(double base) {
        double multiplier = 1;
        for (double threshold : new double[]{.92,.84,.76,.68}) if (health() <= threshold) multiplier += .15;
        return base * multiplier * (boss.phaseTwo() ? boss.difficulty().phaseTwoSpeedMultiplier() : 1);
    }
    public void tick(Player target) {
        if (!boss.phaseTwo() && health() <= .65 && boss.phase() != TRANSITION) {
            change(TRANSITION); center = boss.clampBattlePosition(target.position().add(0,45,0)); boss.transitionCenter(center);
            vortex = boss.effect(CosmicHazard.VORTEX, center, new Vec3(0,1,0), 700);
            boss.playSound(BossSounds.RIFT_OPEN.get(), 2, 1); return;
        }
        elapsed++; boss.combatTicks(elapsed);
        switch (boss.phase()) {
            case ARRIVING -> intro(target);
            case ORBIT -> {
                pursueContact(target);
                if (health() <= .75 && elapsed % Math.max(1,(int)(45 * tempo())) == 0) fireballs(target);
                if (elapsed >= (int)(300 * tempo()) || boss.distanceToSqr(target) > 22500) change(AGGRESSIVE);
            }
            case AGGRESSIVE -> {
                aggressivePursuit(target);
                if (elapsed >= (int)(300 * tempo()) && charge == 0) {
                    if (boss.phaseTwo() && health() <= .25 && !lastMaelstrom) { lastMaelstrom = true; change(MAELSTROM); }
                    else if (health() <= .9) { lastMaelstrom = false; change(LASERS); }
                    else change(ORBIT);
                }
            }
            case LASERS -> lasers(target);
            case TRANSITION -> transition(target);
            case MAELSTROM -> maelstrom(target);
            default -> change(ORBIT);
        }
    }
    private void intro(Player target) {
        if (!orbitReady) {
            if (boss.getY() > target.getY() + 23) {
                double a = Math.atan2(boss.getZ()-target.getZ(),boss.getX()-target.getX());
                steer(target.position().add(Math.cos(a)*26,16,Math.sin(a)*26),.65,6,false); return;
            }
            orbitReady = true; elapsed = 0; angle = Math.atan2(boss.getZ()-target.getZ(),boss.getX()-target.getX());
        }
        angle += .1;
        Vec3 motion = target.position().add(Math.cos(angle)*26,16,Math.sin(angle)*26).subtract(boss.position());
        boss.motion(motion.length() > 3.9 ? motion.normalize().scale(3.9) : motion);
        if (elapsed >= 110) {change(ORBIT);boss.announce(2);}
    }
    private Vec3 aim(Player target, double velocity) {
        Vec3 displacement = new Vec3(target.getX()-target.xo,target.getY()-target.yo,target.getZ()-target.zo);
        return target.getEyePosition().add(displacement.scale(Math.min(30,boss.position().distanceTo(target.getEyePosition())/Math.max(.1,velocity))));
    }
    private void aggressivePursuit(Player target) {
        double velocity = speed(3.6), turn = 10;
        Vec3 aim = aim(target, velocity);
        double radius = velocity / Math.toRadians(turn), distance = aim.distanceTo(boss.position());
        if (charge == 0 && distance < radius * 2) {
            double burstSpeed = velocity * 2.25;
            prepareDash(boss.position(), aim, burstSpeed, Math.min(burstSpeed * 32, distance + radius * 3));
            charge = 1; boss.chargeTell(1); boss.motion(Vec3.ZERO); return;
        }
        if (charge == 1) {
            boss.motion(Vec3.ZERO);
            if (++windupTicks < DASH_WINDUP_TICKS) return;
            startDash();
        }
        if (charge == 2 && dash != null) {
            moveDash();
            if (dashTicks >= dash.duration()) { charge = 0; boss.chargeTell(0); dash = null; }
            return;
        }
        steer(aim, velocity, turn, true);
    }
    public void evadeAfterHit(Player attacker) {
        if (boss.phase() != ORBIT || boss.isNoAi() || !boss.isAlive() || boss.tickCount < nextEvadeTick) return;
        Vec3 fromAttacker = boss.position().subtract(attacker.position());
        Vec3 side = perpendicular(fromAttacker.lengthSqr() < .001 ? new Vec3(0, 0, 1) : fromAttacker.normalize());
        double lateralSpeed = boss.motion().dot(side);
        boolean turnLeft = Math.abs(lateralSpeed) < .05 ? boss.getRandom().nextBoolean() : lateralSpeed > 0;
        weave = turnLeft ? side : side.scale(-1);
        weaveTicks = boss.phaseTwo() ? 14 : 10;
        nextEvadeTick = boss.tickCount + 60;
        charge = 0;
        chargeTicks = 0;
    }
    private void pursueContact(Player target) {
        double velocity = speed(1.4), turn = boss.phaseTwo() ? 12.8 : 8;
        double radius = velocity / Math.toRadians(turn);
        // Entity positions are at the base of the contact volume. Aim the middle of the head at the torso.
        Vec3 aim = target.getBoundingBox().getCenter().subtract(0, BossDimensions.HEAD_CONTACT / 2, 0);
        double distance = boss.position().distanceTo(aim);
        if (charge == 0 && weaveTicks == 0 && distance < BossDimensions.HEAD_CONTACT / 2 && boss.motion().lengthSqr() > .001) {
            charge = 2; chargeTicks = 0; committed = boss.motion().normalize();
        } else if (charge == 2 && (distance > radius*3 || chargeTicks >= 32)) {
            charge = 0; chargeTicks = 0;
            if (boss.phaseTwo()) { weaveTicks = 18; weave = perpendicular(boss.motion()).scale(boss.getRandom().nextBoolean()?1:-1); }
        }
        if (charge == 0) {
            if (weaveTicks > 0) {
                weaveTicks--;
                Vec3 forward = aim.subtract(boss.position()).normalize();
                aim = boss.position().add(forward.scale(12)).add(weave.scale(24));
            }
            double approachSpeed = Mth.clamp(distance * Math.toRadians(turn), velocity * .5, velocity);
            steer(aim, approachSpeed, turn, distance > 48);
        } else {
            chargeTicks++;
            boss.motion(committed.scale(velocity));
        }
    }
    private void prepareDash(Vec3 origin,Vec3 target,double speed,double reach) {
        dash=DashRoute.plan(boss,origin,target,speed,reach);committed=dash.direction();
        // The jaw tips arrive before the head origin. Bite at the committed aim point, even if the player dodged.
        biteTravel = Math.max(0, target.subtract(origin).dot(committed) - BossDimensions.JAW_REACH);
        windupTicks=0;dashTicks=0;
    }
    private void startDash() {
        charge=2;boss.chargeTell(2);dashTicks=0;committed=dash.direction();
        chargeBurst();
    }
    private void moveDash() {
        Vec3 next = dash.position(++dashTicks);
        boss.motion(next.subtract(boss.position()));
        if (biteTravel >= 0 && next.subtract(dash.origin()).dot(committed) + .001 >= biteTravel) {
            Vec3 mouth = dash.origin().add(committed.scale(biteTravel + BossDimensions.JAW_REACH)).add(0, BossDimensions.PART_CENTER_Y, 0);
            boss.dashBite(mouth, committed);
            biteTravel = -1;
        }
        if(boss.tickCount%3==0)chargeTrail();
    }
    public void cancelDash() {
        dash=null;windupTicks=0;dashTicks=0;charge=0;chargeTicks=0;weaveTicks=0;boss.chargeTell(0);
        if(diving||rift!=null){diving=false;rift=null;}
    }
    public void resetForRetarget() { change(ORBIT); }
    private void chargeBurst() {
        boss.playSound(BossSounds.CHARGE.get(),2,1);
        boss.effect(CosmicHazard.CHARGE_BURST,boss.position(),committed,17);
    }
    private void chargeTrail() { boss.effect(CosmicHazard.CHARGE_RING,boss.position(),boss.motion().normalize(),9); }
    private void fireballs(Player target) {
        Vec3 heading = boss.motion().lengthSqr() > .001 ? boss.motion().normalize() : target.getEyePosition().subtract(boss.position()).normalize();
        Vec3 mouth = boss.position().add(heading.scale(4)), aim = aim(target,2.5).subtract(mouth).normalize(), side=perpendicular(aim);
        for (int i=boss.phaseTwo()?-1:0; i<=(boss.phaseTwo()?1:0); i++) {
            double a=Math.toRadians(i*10); Vec3 direction=aim.scale(Math.cos(a)).add(side.scale(Math.sin(a))).normalize();
            boss.fireball(mouth.add(direction.scale(1.5)),direction.scale(2.5));
        }
        boss.playSound(BossSounds.FIREBALL.get(),1.5F,1);
    }
    private void lasers(Player target) {
        if (center == null) { center=liftCenter(target.position()); precession=boss.getRandom().nextDouble()*Math.PI*2; }
        Vec3 u=new Vec3(Math.cos(precession),0,Math.sin(precession));
        if (!orbitReady) {
            Vec3 offset=boss.position().subtract(center), planar=u.scale(offset.dot(u)).add(0,offset.y,0);
            if (planar.lengthSqr()<.001) planar=u;
            Vec3 destination=center.add(planar.normalize().scale(20));
            steer(destination,2.8,25,true);
            if (boss.position().distanceToSqr(destination)<16 || ++approachTicks>=60) {
                angle=Math.atan2(offset.y,offset.dot(u)); orbitReady=true; elapsed=0; nextVolley=(int)(20*tempo());
            }
            return;
        }
        center=liftCenter(center.lerp(target.position(),.05)); precession+=Math.toRadians(2); angle+=.14;
        u=new Vec3(Math.cos(precession),0,Math.sin(precession));
        boss.motion(center.add(u.scale(Math.cos(angle)*20)).add(0,Math.sin(angle)*20,0).subtract(boss.position()));
        contain(target);
        if (volleys<8 && elapsed>=nextVolley) {
            boolean desperate=boss.phaseTwo()&&health()<=.25;
            int mode=desperate?2:boss.getRandom().nextFloat()<.35?1:0;
            int warning=(int)(BossConfig.LASER_WARNING_TICKS.get()*(mode==2?1.9:mode==1?1.5:1)*tempo());
            LaserVolleyEntity volley=volley(target,warning,mode);
            nextVolley=elapsed+volley.start(volley.groups().size()-1)+(int)(10*tempo())+(mode==1?(int)(20*tempo()):0); volleys++;
        }
        if ((volleys>=8 && elapsed>=nextVolley+25) || elapsed>=(int)(500*tempo())) change(ORBIT);
    }
    private LaserPatterns.Pattern pick(LaserPatterns.Pattern excludeA, LaserPatterns.Pattern excludeB, boolean targetOnly) {
        var choices=new ArrayList<LaserPatterns.Pattern>();
        for(var p:LaserPatterns.Pattern.values()) if(p!=excludeA&&p!=excludeB&&(!targetOnly||p!=LaserPatterns.Pattern.FAN)) choices.add(p);
        return choices.get(boss.getRandom().nextInt(choices.size()));
    }
    public LaserVolleyEntity volley(Player target,int warning,int mode) {
        var pattern=pick(lastPattern,null,false); lastPattern=pattern;
        Vec3 spawn=pattern==LaserPatterns.Pattern.FAN?boss.position():target.position();
        var groups=new ArrayList<List<LaserPatterns.Beam>>();
        groups.add(new ArrayList<>(LaserPatterns.combat(pattern,boss.getRandom(),target.getEyePosition().subtract(spawn))));
        LaserPatterns.Pattern second=null;
        for(int i=1;i<=(mode==2?2:mode==1?1:0);i++) {
            var chosen=pick(pattern,second,true); second=chosen;
            var beams=LaserPatterns.combat(chosen,boss.getRandom(),target.getEyePosition().subtract(target.position()));
            groups.add(new ArrayList<>(beams.stream().map(b->b.offset(target.position().subtract(spawn))).toList()));
        }
        Vec3 muzzle=boss.position().subtract(spawn), direction=target.getEyePosition().subtract(boss.position()).normalize();
        if(boss.phaseTwo()) groups.getLast().add(new LaserPatterns.Beam(muzzle,direction,140,4));
        int lock=mode==2?(int)(warning*.44):mode==1?(int)(warning*.55):1;
        var result=LaserVolleyEntity.spawn(boss,spawn,groups,warning,mode,target.getId(),Math.max(1,lock),muzzle,direction);
        boss.trackVolley(result); return result;
    }
    private void contain(Player target) {
        if(target.isCreative()||target.isSpectator()) return;
        Vec3 offset=target.position().subtract(center); double distance=offset.horizontalDistance(); boolean changed=false;
        if(distance>14) {
            Vec3 outward=new Vec3(offset.x/distance,0,offset.z/distance), motion=target.getDeltaMovement();
            if(distance>20) { double speed=motion.dot(outward); if(speed>0) motion=motion.subtract(outward.scale(speed)); target.setDeltaMovement(motion.subtract(outward.scale(.5))); }
            else target.push(-outward.x*(distance-14)/6*.8,0,-outward.z*(distance-14)/6*.8);
            changed=true;
        }
        if(offset.y>20) { Vec3 v=target.getDeltaMovement(); target.setDeltaMovement(v.x,Math.min(0,v.y)-.5,v.z); changed=true; }
        if(changed) { target.needsSync=true; target.syncVelocity=true; }
    }
    private void transition(Player target) {
        stepTicks++; boss.transitionStep(transitionStep);
        switch(transitionStep) {
            case 0 -> {
                Vec3 staging=center.add(0,-30,0); steer(staging,3.25,20,false);
                if((stepTicks>=30 && boss.position().distanceToSqr(staging)<49)||stepTicks>=110) { transitionStep=1; stepTicks=0; }
            }
            case 1 -> {
                steer(center,2.6,20,false);
                if (boss.position().distanceToSqr(center)<16 || stepTicks>140) {
                    transitionStep=2; stepTicks=0;
                    angle=Math.atan2(boss.getZ()-center.z,boss.getX()-center.x);
                    if (vortex!=null) vortex.startIntake();
                    boss.effect(CosmicHazard.SHOCKWAVE,center,new Vec3(8,0,0),10);
                    boss.playSound(BossSounds.RIFT_OPEN.get(),2,1);
                }
            }
            case 2 -> {
                consume(center,3.5,2);
                boolean tailIn=boss.segments().isEmpty()||boss.segments().getLast().position().distanceToSqr(center)<49;
                if (tailIn || stepTicks>=300) {
                    transitionStep=3; stepTicks=0;
                    if (vortex!=null) vortex.sealVortex();
                    boss.collapseMusic();
                }
            }
            case 3 -> {
                consume(center,3.5,2);
                if(stepTicks>=188-DASH_WINDUP_TICKS) {
                    if(dash==null)prepareDash(center,target.getEyePosition(),speed(3.6)*boss.difficulty().phaseTwoSpeedMultiplier()*2.25,
                            center.distanceTo(target.getEyePosition())+70);
                    else windupTicks++;
                }
                if(stepTicks==110||stepTicks==130||stepTicks==170) {
                    int stage=stepTicks==110?1:stepTicks==130?2:3;
                    boss.effect(CosmicHazard.CRACK,center,new Vec3(stage,0,0),stage==3?40:60);
                    boss.playSound(stage==3?BossSounds.RIFT_BREAK.get():BossSounds.RIFT_CRACK.get(),2,1);
                    if(stage==3&&vortex!=null) vortex.closeIn(18);
                }
                if(stepTicks>=188 && windupTicks>=DASH_WINDUP_TICKS) {
                    Vec3 origin=dash.origin(), direction=dash.direction();
                    var route=dash;
                    boss.enterPhaseTwo();boss.announce(3);change(AGGRESSIVE);dash=route;
                    boss.setPos(origin);startDash();moveDash();
                    boss.effect(CosmicHazard.PHASE_BREAK,origin,direction,50); boss.playSound(BossSounds.RIFT_BREAK.get(),2,.9F); boss.playSound(BossSounds.SPAWN.get(),2,1);
                    Vec3 side=perpendicular(direction), up=side.cross(direction).normalize();
                    for(int row=0;row<3;row++)for(int col=0;col<6;col++) {
                        double pitch=Math.toRadians(-15+row*15),yaw=Math.toRadians(-35+70*(col+(row%2==1?.5:0))/5);
                        Vec3 shot=direction.scale(Math.cos(yaw)*Math.cos(pitch)).add(side.scale(Math.sin(yaw)*Math.cos(pitch))).add(up.scale(Math.sin(pitch))).normalize();
                        boss.fireball(origin.add(shot.scale(4)),shot.scale(2.75),true);
                    }
                }
            }
        }
    }
    private void maelstrom(Player target) {
        stepTicks++;
        if(rift==null) {rift=boss.position();angle=0;stepTicks=0;boss.effect(CosmicHazard.RIFT,rift,boss.motion().normalize(),55);boss.playSound(BossSounds.RIFT_OPEN.get(),2,.9F);}
        if(!diving) {
            consume(rift,13,5);
            if(dash==null) {
                boolean tailIn=boss.segments().isEmpty()||boss.segments().getLast().position().distanceToSqr(rift)<49;
                if(!tailIn&&stepTicks<55)return;
                double a=boss.getRandom().nextDouble()*Math.PI*2;
                Vec3 exit=boss.clampBattlePosition(target.getEyePosition().add(Math.cos(a)*30,10,Math.sin(a)*30));
                prepareDash(exit,target.getEyePosition(),speed(3.6)*2.25*1.4,72);
                boss.chargeTell(1);boss.effect(CosmicHazard.RIFT,exit,committed,55);return;
            }
            if(++windupTicks<DASH_WINDUP_TICKS)return;
            Vec3 exit=dash.origin();boss.emerge(exit,committed);rift=exit;
            boss.playSound(BossSounds.RIFT_BREAK.get(),2,1.05F);startDash();
            Vec3 side=perpendicular(committed),up=side.cross(committed).normalize();
            for(int ring=0;ring<2;ring++)for(int i=0;i<(ring==0?18:12);i++) {
                double theta=i*Math.PI*2/(ring==0?18:12)+(ring==0?0:Math.PI/12),mix=ring==0?.62:.42;
                Vec3 radial=side.scale(Math.cos(theta)).add(up.scale(Math.sin(theta)));
                boss.fireball(exit.add(radial.scale(3)),committed.scale(1-mix).add(radial.scale(mix)).normalize().scale(2.5),true);
            }
            Vec3 aim=aim(target,2.5).subtract(exit).normalize();
            for(int i=0;i<7;i++) {double theta=Math.toRadians(-24+i*8);Vec3 shot=aim.scale(Math.cos(theta)).add(side.scale(Math.sin(theta))).normalize();boss.fireball(exit.add(shot.scale(3)),shot.scale(2.75),true);}
            diving=true; stepTicks=0; boss.chargeTell(2);
        }
        moveDash();
        if(dashTicks>=dash.duration()) {diving=false;rift=null;dash=null;charge=0;boss.chargeTell(0);if(++lunges>=5)change(ORBIT);}
    }
    private void consume(Vec3 point,double speed,double radius) {angle+=speed/radius;boss.motion(point.add(Math.cos(angle)*radius,0,Math.sin(angle)*radius).subtract(boss.position()));}
    private void steer(Vec3 target,double speed,double degrees,boolean ground) {Vec3 d=target.subtract(boss.position()).normalize();Vec3 current=boss.motion().lengthSqr()<.001?d:boss.motion().normalize();d=turn(current,d,degrees);boss.motion((ground?lift(d):d).scale(speed));}
    private Vec3 lift(Vec3 direction) {double floor=floor(boss.getX(),boss.getZ())+8,depth=floor-boss.getY();return depth<=0?direction:direction.add(0,Mth.clamp(depth/8,0,1),0).normalize();}
    private Vec3 liftCenter(Vec3 pos) {return boss.clampBattlePosition(new Vec3(pos.x,Math.max(pos.y,floor(pos.x,pos.z)+28),pos.z));}
    private int floor(double x,double z) {return boss.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Mth.floor(x),Mth.floor(z));}
    public static Vec3 perpendicular(Vec3 direction) {Vec3 side=direction.cross(new Vec3(0,1,0));return (side.lengthSqr()<1e-6?direction.cross(new Vec3(1,0,0)):side).normalize();}
    public static Vec3 turn(Vec3 from,Vec3 to,double degrees) {
        double dot=Mth.clamp(from.dot(to),-1,1), angle=Math.acos(dot),limit=Math.toRadians(degrees);
        if(angle<=limit||from.lengthSqr()<.001)return to;
        if(Math.abs(Math.sin(angle))<1e-5) return from.scale(Math.cos(limit)).add(perpendicular(from).scale(Math.sin(limit))).normalize();
        return from.scale(Math.sin(angle-limit)/Math.sin(angle)).add(to.scale(Math.sin(limit)/Math.sin(angle))).normalize();
    }
    private void change(DevourerEntity.Phase phase) {
        boss.combatPhase(phase); elapsed=0;charge=0;chargeTicks=0;weaveTicks=0;transitionStep=0;stepTicks=0;volleys=0;nextVolley=0;approachTicks=0;lunges=0;orbitReady=false;diving=false;center=null;rift=null;
        boss.chargeTell(0);boss.transitionStep(0);
    }
}
