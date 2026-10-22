package dev.silent.devourer.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Stable player selection without a player-list allocation/sort every tick. */
public final class BossTargeting {
    private ServerPlayer current;
    private int nextScan,lastSwitch=-100;
    public ServerPlayer select(ServerLevel level,Vec3 origin,int now,boolean routeLocked) {
        if(current!=null&&!valid(level,current)){current=null;nextScan=now;}
        if(current!=null&&routeLocked)return current;
        if(now<nextScan)return current;
        nextScan=now+20;
        ServerPlayer nearest=null;double nearestDistance=Double.MAX_VALUE;
        for(var p:level.players()) {
            if(!valid(level,p))continue;
            double distance=p.distanceToSqr(origin);
            // Real combatants take priority; creative-only scenes remain usable for testing.
            if(nearest==null||(nearest.isCreative()&&!p.isCreative())
                    ||nearest.isCreative()==p.isCreative()&&distance<nearestDistance){nearest=p;nearestDistance=distance;}
        }
        if(nearest==null||nearest==current)return current;
        if(current==null||(current.isCreative()&&!nearest.isCreative())
                ||now-lastSwitch>=100&&nearest.isCreative()==current.isCreative()&&nearestDistance<current.distanceToSqr(origin)*.4225) {
            current=nearest;lastSwitch=now;
        }
        return current;
    }
    private static boolean valid(ServerLevel level,ServerPlayer p) {
        return p.level()==level&&!p.isRemoved()&&p.isAlive()&&!p.isSpectator()
                &&level.getServer().getPlayerList().getPlayer(p.getUUID())==p;
    }
}
