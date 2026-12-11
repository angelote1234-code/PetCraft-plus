package com.minepets.mixin.client;
import com.minepets.client.CompanionsClient;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Pig.class,priority=900)
public abstract class PigRoadInputMixin {
    @Inject(method="getRiddenInput",at=@At("RETURN"),cancellable=true)
    private void mc$roadInput(Player controller,Vec3 input,CallbackInfoReturnable<Vec3> cir){if(CompanionsClient.keepHeadingFor((Pig)(Object)this)){Vec3 original=cir.getReturnValue();cir.setReturnValue(new Vec3(original.x,original.y,original.z*CompanionsClient.roadForward()));}}
    @Inject(method="tickRidden",at=@At("RETURN"))
    private void mc$heading(Player controller,Vec3 input,CallbackInfo ci){Pig pig=(Pig)(Object)this;if(CompanionsClient.keepHeadingFor(pig)){pig.setYRot(CompanionsClient.roadYaw());pig.setXRot(0);pig.yRotO=pig.getYRot();pig.yBodyRot=pig.getYRot();pig.yHeadRot=pig.getYRot();}}
}
