package com.minepets.mixin.client;

import com.minepets.client.SlotLayoutAccess;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only the client's mount cargo slots opt into layout changes; server slots keep vanilla behavior. */
@Mixin(Slot.class)
public abstract class SlotLayoutMixin implements SlotLayoutAccess {
    @Shadow @Final @Mutable public int x;
    @Shadow @Final @Mutable public int y;
    @Unique private boolean mc$hidden;
    @Override public void minepets$layout(int x,int y,boolean visible){
        this.x=x;this.y=y;mc$hidden=!visible;
    }
    @Inject(method="isActive",at=@At("HEAD"),cancellable=true)
    private void mc$active(CallbackInfoReturnable<Boolean> cir){if(mc$hidden)cir.setReturnValue(false);}
}
