package com.minepets.mixin;
import com.minepets.Main;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(TamableAnimal.class)
public abstract class OwnerTeleportMixin {
    @Inject(method="shouldTryTeleportToOwner",at=@At("HEAD"),cancellable=true)
    private void minepets$mode(CallbackInfoReturnable<Boolean> cir){TamableAnimal a=(TamableAnimal)(Object)this;if(Main.pet(a)&&(!Main.allowFollowTeleport(a)||!Main.vanillaFollow(a)||a.getOwner()!=null&&a.getOwner().isFallFlying()))cir.setReturnValue(false);}
}
