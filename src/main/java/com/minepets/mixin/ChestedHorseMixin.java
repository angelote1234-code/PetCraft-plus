package com.minepets.mixin;
import com.minepets.Main;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AbstractChestedHorse.class)
public abstract class ChestedHorseMixin {
    @Inject(method="getInventoryColumns",at=@At("RETURN"),cancellable=true)
    private void minepets$columns(CallbackInfoReturnable<Integer> cir){if(cir.getReturnValue()==0)return;AbstractChestedHorse a=(AbstractChestedHorse)(Object)this;if(Main.type(a,"donkey"))cir.setReturnValue(9);else if(Main.type(a,"mule"))cir.setReturnValue(12);}
}
