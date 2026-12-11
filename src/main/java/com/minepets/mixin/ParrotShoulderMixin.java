package com.minepets.mixin;
import com.minepets.ShoulderAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerPlayer.class)
public abstract class ParrotShoulderMixin implements ShoulderAccess {
    @Shadow public abstract void removeEntitiesOnShoulder();
    @Unique private boolean minepets$manual;
    @Inject(method="removeEntitiesOnShoulder",at=@At("HEAD"),cancellable=true)
    private void minepets$stay(CallbackInfo ci){ServerPlayer p=(ServerPlayer)(Object)this;if(!minepets$manual&&p.isAlive()&&!p.isSpectator())ci.cancel();}
    @Inject(method="handleShoulderEntities",at=@At("TAIL"))
    private void minepets$warn(CallbackInfo ci){ServerPlayer p=(ServerPlayer)(Object)this;if(p.tickCount%300==0&&p.getHealth()<=6&&(!p.getShoulderEntityLeft().isEmpty()||!p.getShoulderEntityRight().isEmpty())){p.sendOverlayMessage(com.minepets.Messages.text("Tu loro te avisa: poca vida"));p.playSound(SoundEvents.PARROT_AMBIENT,.35f,1.0f);}}
    @Override public void minepets$release(){minepets$manual=true;try{removeEntitiesOnShoulder();}finally{minepets$manual=false;}}
}
