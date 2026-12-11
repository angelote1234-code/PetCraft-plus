package com.minepets.mixin.client;
import com.minepets.client.CompanionsClient;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractHorse.class)
public abstract class HorseRoadRotationMixin {
    // Use the analog throttle at the point where vanilla reads the rider's
    // movement. Preserve vanilla immobilization while the horse is rearing.
    @Inject(method="getRiddenInput",at=@At("RETURN"),cancellable=true)
    private void mc$throttle(Player rider,Vec3 input,CallbackInfoReturnable<Vec3> cir){
        if(CompanionsClient.keepHeadingFor((AbstractHorse)(Object)this)){
            Vec3 v=cir.getReturnValue();
            cir.setReturnValue(v==Vec3.ZERO?Vec3.ZERO:new Vec3(0,v.y,CompanionsClient.roadForward()));
        }
    }
    @Inject(method="getRiddenRotation",at=@At("RETURN"),cancellable=true)
    private void mc$heading(LivingEntity rider,CallbackInfoReturnable<Vec2> cir){
        if(CompanionsClient.keepHeadingFor((AbstractHorse)(Object)this))cir.setReturnValue(new Vec2(0,CompanionsClient.roadYaw()));
    }
}
