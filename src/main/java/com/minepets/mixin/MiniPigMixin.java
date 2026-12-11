package com.minepets.mixin;
import com.minepets.SpecialPets;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import com.minepets.Main;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Pig.class)
public abstract class MiniPigMixin {
    @Inject(method="canUseSlot",at=@At("HEAD"),cancellable=true)
    private void mc$saddle(EquipmentSlot slot,CallbackInfoReturnable<Boolean> cir){if(slot==EquipmentSlot.SADDLE&&SpecialPets.miniature((Pig)(Object)this))cir.setReturnValue(true);}
    @Inject(method="getControllingPassenger",at=@At("HEAD"),cancellable=true)
    private void mc$control(CallbackInfoReturnable<LivingEntity> cir){
        Pig pig=(Pig)(Object)this;
        // The saddle and baby flag are synchronized; persistent owner tags are server-only.
        if(!pig.isBaby()||pig.getItemBySlot(EquipmentSlot.SADDLE).isEmpty())return;
        if(!(pig.getFirstPassenger() instanceof Player rider))return;
        if(pig.level() instanceof ServerLevel&&(!SpecialPets.miniature(pig)||!Main.owned(pig,rider)))return;
        if(rider.getMainHandItem().is(Items.CARROT_ON_A_STICK)||rider.getOffhandItem().is(Items.CARROT_ON_A_STICK))cir.setReturnValue(rider);
    }
    @Inject(method="getRiddenInput",at=@At("RETURN"),cancellable=true)
    private void mc$babyInput(Player rider,Vec3 input,CallbackInfoReturnable<Vec3> cir){
        Pig pig=(Pig)(Object)this;
        if(pig.isBaby()&&pig.getControllingPassenger()==rider&&(rider.getMainHandItem().is(Items.CARROT_ON_A_STICK)||rider.getOffhandItem().is(Items.CARROT_ON_A_STICK))&&cir.getReturnValue().lengthSqr()<.001)cir.setReturnValue(new Vec3(0,0,1));
    }
}
