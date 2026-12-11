package com.minepets.mixin;
import com.minepets.Main;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(targets="net.minecraft.world.entity.ai.goal.FollowOwnerGoal")
public abstract class FollowModeMixin {
    @Shadow @Final private TamableAnimal tamable;
    @Inject(method={"canUse","canContinueToUse"},at=@At("HEAD"),cancellable=true)
    private void minepets$mode(CallbackInfoReturnable<Boolean> cir){if(Main.pet(tamable)&&(!Main.vanillaFollow(tamable)||tamable.getOwner()!=null&&tamable.distanceToSqr(tamable.getOwner())<4))cir.setReturnValue(false);}
}
