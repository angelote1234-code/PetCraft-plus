package com.minepets.mixin;

import com.minepets.Main;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bucketable.class)
public interface BucketPersistenceMixin {
    @Inject(method="saveDefaultDataToBucketTag", at=@At("TAIL"))
    private static void minepets$save(Mob entity, ItemStack bucket, CallbackInfo ci) {
        if(!Main.type(entity,"axolotl"))return;
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA,bucket,tag->{
            for(String key:new String[]{"owner","candidate","bond","bondNext","mode","home","dimension","uses"}) {
                String value=Main.read(entity,key,"");if(!value.isEmpty())tag.putString("mc_"+key,value);
            }
        });
    }
    @Inject(method="loadDefaultDataFromBucketTag",at=@At("TAIL"))
    private static void minepets$load(Mob entity, CompoundTag tag, CallbackInfo ci) {
        if(!Main.type(entity,"axolotl"))return;
        for(String key:new String[]{"owner","candidate","bond","bondNext","mode","home","dimension","uses"})tag.getString("mc_"+key).ifPresent(value->Main.put(entity,key,value));
    }
}
