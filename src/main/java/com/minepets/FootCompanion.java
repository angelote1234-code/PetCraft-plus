package com.minepets;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** A local, collision-aware heel position for a real cat, not an attached render or a passenger. */
public final class FootCompanion {
    private Vec3 previousOwner;
    private double headingX, headingZ;
    private long nextJump, jumpUntil;

    public void reset() { previousOwner=null; nextJump=0; jumpUntil=0; }

    public Vec3 target(Mob cat, LivingEntity owner) {
        Vec3 position=owner.position();
        if(previousOwner==null) {
            double angle=Math.toRadians(owner.getYRot());
            headingX=-Math.sin(angle); headingZ=Math.cos(angle);
        } else {
            Vec3 change=position.subtract(previousOwner);
            var heading=CompanionState.heelHeading(headingX,headingZ,change.x,change.z);
            headingX=heading.x(); headingZ=heading.z();
        }
        previousOwner=position;
        int side=(cat.getUUID().hashCode()&1)==0?1:-1;
        var offset=CompanionState.heelOffset(headingX,headingZ,side);
        return position.add(offset.x(),0,offset.z());
    }

    /** Follow the local surface, rather than the owner's exact Y. Jumps use the
     * native jump controller and drops use gravity. No vertical snap or teleport. */
    public boolean step(Mob cat, LivingEntity owner, Vec3 target) {
        if(!(cat.level() instanceof ServerLevel level)||owner.isPassenger()||cat.isInWater()||owner.isInWater()
                ||cat.distanceToSqr(owner)>16||!CompanionState.heelLocalRange(target.x-cat.getX(),target.y-cat.getY(),target.z-cat.getZ())) return false;
        double ex=target.x-cat.getX(), ez=target.z-cat.getZ();
        var correction=CompanionState.heelCorrection(ex,ez);
        double dx=correction.x(), dz=correction.z();
        long now=level.getGameTime();
        // Preserve the established inexpensive flat-ground behavior.
        if(cat.onGround()&&supported(level,cat,ex,0,ez)&&supported(level,cat,dx*.5,0,dz*.5)&&supported(level,cat,dx,0,dz)) {
            moveLocal(cat,dx,dz); return true;
        }
        // Search just the next half-step and endpoint. The cat can be on a
        // different level from its owner while crossing the same ledge.
        double middle=floorOffset(level,cat,dx*.5,dz*.5);
        double end=floorOffset(level,cat,dx,dz);
        if(!Double.isFinite(middle)||!Double.isFinite(end))return false;
        if(clear(level,cat,dx*.5,0,dz*.5)&&clear(level,cat,dx,0,dz)) {
            // A supported landing within a short drop is enough; gravity
            // determines when the cat actually descends.
            moveLocal(cat,dx,dz);return true;
        }
        double rise=Math.max(middle,end);
        if(cat.onGround()&&CompanionState.heelJumpHeight(rise)&&now>=nextJump
                &&clear(level,cat,0,.5,0)&&clear(level,cat,0,1.05,0)
                &&clear(level,cat,dx*.5,1.05,dz*.5)&&clear(level,cat,dx,1.05,dz)) {
            moveLocal(cat,0,0);
            cat.getJumpControl().jump();
            nextJump=now+12; jumpUntil=now+10;
            return true;
        }
        // While ascending, the next horizontal move may still intersect the
        // ledge. Let the native jump gain height before advancing over it.
        if(!cat.onGround()&&now<=jumpUntil&&cat.getDeltaMovement().y>0&&rise>0) {
            moveLocal(cat,0,0);return true;
        }
        return false;
    }

    private static void moveLocal(Mob cat,double dx,double dz) {
        cat.getNavigation().stop();
        cat.getMoveControl().setWait();
        cat.setSpeed(0);
        cat.setDeltaMovement(0,cat.getDeltaMovement().y,0);
        if(dx*dx+dz*dz>0) {
            float desired=(float)Math.toDegrees(Math.atan2(-dx,dz));
            float turn=InterfaceRules.angleDelta(desired,cat.getYRot());
            cat.setYRot(cat.getYRot()+Math.max(-35,Math.min(35,turn)));
            cat.move(MoverType.SELF,new Vec3(dx,0,dz));
        }
    }

    // Probe the next local surface with a bounded vertical scan. Quarter-block
    // samples cover full blocks, slabs and stair collision shapes. The offset
    // is only used to decide whether to move/jump, never to move vertically.
    private static double floorOffset(ServerLevel l,Mob cat,double dx,double dz) {
        return CompanionState.heelFloorOffset(h->supported(l,cat,dx,h,dz));
    }

    private static boolean clear(ServerLevel l,Mob cat,double dx,double dy,double dz) {
        BlockPos at=BlockPos.containing(cat.getX()+dx,cat.getY()+dy+.05,cat.getZ()+dz);
        if(!Main.safe(l,at)||!l.hasChunkAt(at.above())||!l.getFluidState(at).isEmpty())return false;
        var box=cat.getBoundingBox().move(dx,dy,dz);
        return l.noCollision(cat,box);
    }

    private static boolean supported(ServerLevel l,Mob cat,double dx,double dy,double dz) {
        if(!clear(l,cat,dx,dy,dz))return false;
        var box=cat.getBoundingBox().move(dx,dy,dz);
        return l.getBlockCollisions(cat,box.move(0,-.26,0)).iterator().hasNext();
    }
}
