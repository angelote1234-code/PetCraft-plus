package com.evandev.redomesticate.content.entity.ai.goal;

import com.evandev.redomesticate.api.ICommandableMob;
import com.evandev.redomesticate.api.ITameableEntity;
import com.evandev.redomesticate.config.ModConfig;
import com.evandev.redomesticate.registry.ModEnchantments;
import com.evandev.redomesticate.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import java.util.EnumSet;

public class FollowOwner2Goal extends Goal {

    private final Mob tamable;
    private final LevelReader level;
    private final double speedModifier;
    private final PathNavigation navigation;
    private final float stopDistance;
    private final float startDistance;
    private final boolean canFly;
    private LivingEntity owner;
    private int timeToRecalcPath;
    private float oldWaterCost;
    private long nextAttempt;
    private final com.minepets.FootCompanion heel = new com.minepets.FootCompanion();
    private boolean wasClose;
    @Override public boolean requiresUpdateEveryTick(){return close();}

    public FollowOwner2Goal(Mob animal, double speedModifier, float startDistance, float stopDistance, boolean flies) {
        this.tamable = animal;
        this.level = animal.level();
        this.speedModifier = speedModifier;
        this.navigation = animal.getNavigation();
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        this.canFly = flies;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean close(){return com.minepets.Main.closeFollow(tamable);}
    private float startRange(){return com.minepets.CompanionState.followStart(close(),startDistance);}
    private float stopRange(){return com.minepets.CompanionState.followStop(close(),stopDistance);}
    public boolean canUse() {
        if(tamable.level().getGameTime()<nextAttempt)return false;
        if(com.minepets.Main.supported(tamable) && !com.minepets.BaseIntegration.allowBaseFollow(tamable))return false;
        LivingEntity livingentity = com.minepets.Main.supported(tamable)?com.minepets.BaseIntegration.owner(tamable):((ITameableEntity) this.tamable).redomesticate$getTameOwner();
        if (livingentity == null) {
            return false;
        } else if (livingentity.isSpectator()) {
            return false;
        } else if (((ICommandableMob) this.tamable).redomesticate$isStayingStill()) {
            return false;
        } else if (!((ICommandableMob) this.tamable).redomesticate$isFollowingOwner()) {
            return false;
        } else if (!close() && this.tamable.distanceToSqr(livingentity) < (double) (startRange() * startRange())) {
            return false;
        } else {
            this.owner = livingentity;
            return true;
        }
    }

    public boolean canContinueToUse() {
        if(owner==null || !owner.isAlive() || owner.level()!=tamable.level() || (com.minepets.Main.supported(tamable)&&!com.minepets.BaseIntegration.allowBaseFollow(tamable)))return false;
        if(close()) return !((ICommandableMob) tamable).redomesticate$isStayingStill() && ((ICommandableMob) tamable).redomesticate$isFollowingOwner();
        if (this.navigation.isDone()) {
            return false;
        } else if (((ICommandableMob) this.tamable).redomesticate$isStayingStill()) {
            return false;
        } else if (!((ICommandableMob) this.tamable).redomesticate$isFollowingOwner()) {
            return false;
        } else {
            return !(this.tamable.distanceToSqr(this.owner) <= (double) (stopRange() * stopRange()));
        }
    }

    public void start() {
        this.timeToRecalcPath = 0;
        heel.reset(); wasClose=close();
        this.oldWaterCost = this.tamable.getPathfindingMalus(PathType.WATER);
        this.tamable.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public void stop() {
        this.owner = null;
        heel.reset();
        nextAttempt=tamable.level().getGameTime()+(close()?5:10);
        this.navigation.stop();
        this.tamable.setPathfindingMalus(PathType.WATER, this.oldWaterCost);
    }

    public void tick() {
        boolean nearMode=close();
        if(wasClose!=nearMode){heel.reset();timeToRecalcPath=0;wasClose=nearMode;}
        if(nearMode){
            var target=heel.target(tamable,owner);
            if(heel.step(tamable,owner,target)){timeToRecalcPath=0;return;}
            // Water, unsafe terrain, walls and long distances use normal navigation.
            if(--timeToRecalcPath<=0){
                timeToRecalcPath=tamable.distanceToSqr(owner)<=16?3:6;
                if(tamable.distanceToSqr(owner)>=144 && com.minepets.Main.allowFollowTeleport(tamable) && !ModConfig.get().disablePetTeleportation)teleportToOwner();
                else if(!navigation.moveTo(target.x,target.y,target.z,1.40))navigation.moveTo(owner,1.35);
            }
            return;
        }
        if (TameableUtils.hasEnchant(tamable, ModEnchantments.AMPHIBIOUS) && tamable.isInWater() && this.tamable.distanceToSqr(this.owner) < 144.0D) {
            tamable.getNavigation().moveTo(owner, speedModifier);
        }
        this.tamable.getLookControl().setLookAt(this.owner, 10.0F, (float) this.tamable.getMaxHeadXRot());
        if (--this.timeToRecalcPath <= 0) {
            this.timeToRecalcPath = this.adjustedTickDelay(close()?6:10);
            if (!this.tamable.isLeashed() && !this.tamable.isPassenger() && !this.tamable.isVehicle() && !owner.isFallFlying()) {
                if (this.tamable.distanceToSqr(this.owner) >= 144.0D && com.minepets.Main.allowFollowTeleport(tamable) && !ModConfig.get().disablePetTeleportation) {
                    this.teleportToOwner();
                } else {
                    this.navigation.moveTo(this.owner, close()?1.25:this.speedModifier);
                }
            }
        }
    }

    private void teleportToOwner() {
        BlockPos blockpos = this.owner.blockPosition();

        for (int i = 0; i < 10; ++i) {
            int j = this.randomIntInclusive(-3, 3);
            int k = this.randomIntInclusive(-1, 1);
            int l = this.randomIntInclusive(-3, 3);
            boolean flag = this.maybeTeleportTo(blockpos.getX() + j, blockpos.getY() + k, blockpos.getZ() + l);
            if (flag) {
                return;
            }
        }

    }

    private boolean maybeTeleportTo(int p_25304_, int p_25305_, int p_25306_) {
        if (Math.abs((double) p_25304_ - this.owner.getX()) < 2.0D && Math.abs((double) p_25306_ - this.owner.getZ()) < 2.0D) {
            return false;
        } else if (!this.canTeleportTo(new BlockPos(p_25304_, p_25305_, p_25306_))) {
            return false;
        } else {
            this.tamable.snapTo((double) p_25304_ + 0.5D, p_25305_, (double) p_25306_ + 0.5D, this.tamable.getYRot(), this.tamable.getXRot());
            this.navigation.stop();
            return true;
        }
    }

    private boolean canTeleportTo(BlockPos pos) {
        if(tamable.level() instanceof net.minecraft.server.level.ServerLevel l && (!l.hasChunkAt(pos)||!l.hasChunkAt(pos.below())||!l.hasChunkAt(pos.above())))return false;
        PathType pathType = WalkNodeEvaluator.getPathTypeStatic(this.tamable, pos.mutable());
        if (TameableUtils.hasEnchant(tamable, ModEnchantments.AMPHIBIOUS) && level.isWaterAt(pos)) {
            return true;
        }
        if (pathType != PathType.WALKABLE) {
            return false;
        } else {
            BlockState blockstate = this.level.getBlockState(pos.below());
            if (!this.canFly && blockstate.getBlock() instanceof LeavesBlock) {
                return false;
            } else {
                BlockPos blockpos = pos.subtract(this.tamable.blockPosition());
                return this.level.noCollision(this.tamable, this.tamable.getBoundingBox().move(pos.getX()+.5-tamable.getX(),pos.getY()-tamable.getY(),pos.getZ()+.5-tamable.getZ()));
            }
        }
    }

    private int randomIntInclusive(int p_25301_, int p_25302_) {
        return this.tamable.getRandom().nextInt(p_25302_ - p_25301_ + 1) + p_25301_;
    }
}