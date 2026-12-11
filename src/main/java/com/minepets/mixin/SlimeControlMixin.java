package com.minepets.mixin;
import com.minepets.SlimeControl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
@Mixin(targets="net.minecraft.world.entity.monster.cubemob.AbstractCubeMob$CubeMobMoveControl")
public abstract class SlimeControlMixin implements SlimeControl {
    @Shadow public abstract void setDirection(float yaw,boolean aggressive);
    @Shadow public abstract void setWantedMovement(double speed);
    public void minepets$direction(float yaw,boolean aggressive){setDirection(yaw,aggressive);}
    public void minepets$movement(double speed){setWantedMovement(speed);}
}
