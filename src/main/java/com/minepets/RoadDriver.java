package com.minepets;

import net.minecraft.world.entity.Entity;
import static com.minepets.RoadCorridor.*;

/** One client-owned journey. Only supplies steering and throttle to ridden travel. */
public final class RoadDriver {
    private enum Phase { FOLLOW, APPROACH, TURN, EXIT }
    private Phase phase=Phase.FOLLOW;
    private Lane lane;
    private Plan goal;
    private int queued, stationary, refresh;
    private double unlock=Double.NEGATIVE_INFINITY, lastX,lastZ;
    private float yaw, forward;

    public RoadDriver(Entity mount,Lane lane){
        this.lane=lane;
        lastX=mount.getX();
        lastZ=mount.getZ();
        yaw=mount.getYRot();
    }
    public float yaw(){return yaw;}
    public float forward(){return forward;}
    public int queued(){return queued;}

    public boolean step(Entity mount,int choice){
        double x=mount.getX(),z=mount.getZ();
        double vx=x-lastX,vz=z-lastZ;
        lastX=x;lastZ=z;
        double speed=Math.hypot(vx,vz);
        if(speed>1.5||!mount.isAlive()||mount.isInWater()||mount.isInLava())return false;
        if(choice!=0){queued=choice;refresh=0;}
        if(phase==Phase.TURN){
            yaw=InterfaceRules.steer(yaw,lane.axis()*90f);
            forward=0;
            if(Math.abs(InterfaceRules.angleDelta(lane.axis()*90f,yaw))<6){
                phase=Phase.EXIT;
                refresh=0;
            }
            return true;
        }
        double f=along(lane.axis(),x,z);
        if(phase==Phase.EXIT&&f>=unlock)phase=Phase.FOLLOW;
        if(phase!=Phase.APPROACH&&refresh--<=0){
            Grid grid=Roads.grid(mount.level(),mount);
            lane=adapt(grid,lane,x,z);
            goal=plan(grid,lane,x,z,phase==Phase.EXIT?0:queued,unlock);
            if(goal==null)return false;
            if(goal.turn()!=null){
                phase=Phase.APPROACH;
                if(goal.selected())queued=0;
            }
            refresh=goal.end()?0:2;
        }
        double remaining=along(lane.axis(),goal.x(),goal.z())-f;
        double lateral=lane.center()-side(lane.axis(),x,z);
        double coast=Math.max(0,along(lane.axis(),vx,vz))*1.18;
        boolean braking=goal.end()||phase==Phase.APPROACH;
        if(braking&&remaining<=coast+.085){
            if(goal.end()||remaining<-.45||Math.abs(lateral)>.42)return false;
            lane=goal.turn();
            unlock=along(lane.axis(),goal.x(),goal.z())+.85;
            phase=Phase.TURN;
            stationary=0;
            forward=0;
            return true;
        }
        double offset=lateral-1.6*side(lane.axis(),vx,vz);
        if(Math.abs(offset)<.028)offset=0;
        double target=Math.toDegrees(Math.atan2(offset,Math.max(.85,Math.min(1.9,remaining))));
        float desired=lane.axis()*90f+(float)Math.clamp(target,-32,32);
        yaw=InterfaceRules.steer(yaw,desired);
        float error=Math.abs(InterfaceRules.angleDelta(desired,yaw));
        if(error>21){forward=0;stationary=0;return true;}
        if(speed<.003){if(++stationary>24)return false;}else stationary=0;

        double horizon=Math.max(1.35,2.7*speed+.42);
        if(braking)horizon=Math.min(horizon,Math.max(.12,remaining));
        double safe=Roads.clearance(mount,yaw,horizon,lane.material());
        if(safe<horizon&&safe<=coast+.26)return false;
        float limit=InterfaceRules.targetSpeed(error);
        if(braking)limit=Math.min(limit,(float)Math.max(.10,(remaining-coast)*.46));
        if(safe<horizon)limit=Math.min(limit,(float)(safe*.33));
        if(!mount.onGround())limit=Math.min(limit,.22f);
        forward=Math.min(limit,forward+.085f);
        return true;
    }
}
