package com.minepets.mixin;
import com.minepets.CompanionState;
import net.minecraft.world.entity.animal.equine.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Llama.class)
public abstract class LlamaMixin {
    @Inject(method="getInventoryColumns",at=@At("RETURN"),cancellable=true)
    private void minepets$columns(CallbackInfoReturnable<Integer> cir){if(cir.getReturnValue()>0)cir.setReturnValue(CompanionState.llamaSlots(Math.max(1,Math.min(5,((Llama)(Object)this).getStrength())))/3);}
}
