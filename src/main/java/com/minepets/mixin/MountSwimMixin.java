package com.minepets.mixin;
import com.minepets.Main;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Entity.class)
public abstract class MountSwimMixin {
    @Inject(method="dismountsUnderwater",at=@At("HEAD"),cancellable=true)
    private void minepets$swim(CallbackInfoReturnable<Boolean> cir){if(Main.mount((Entity)(Object)this))cir.setReturnValue(false);}
}
