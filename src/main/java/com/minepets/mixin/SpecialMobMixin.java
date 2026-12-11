package com.minepets.mixin;
import com.minepets.SpecialPets;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Mob.class)
public abstract class SpecialMobMixin {
    @Inject(method="checkDespawn",at=@At("HEAD"),cancellable=true)
    private void mc$despawn(CallbackInfo ci){if(SpecialPets.passive((Mob)(Object)this))ci.cancel();}
}
