package com.minepets.mixin;
import com.minepets.Main;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(LivingEntity.class)
public abstract class CaravanDamageMixin {
    @ModifyVariable(method="actuallyHurt",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private float minepets$reduce(float damage){return (Object)this instanceof Llama a?(float)(damage*(1-Main.caravanReduction(a))):damage;}
}
