package com.minepets.mixin;
import com.minepets.AgeLockAccess;
import net.minecraft.world.entity.AgeableMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
@Mixin(AgeableMob.class)
public abstract class AgeLockMixin implements AgeLockAccess {
    @Shadow protected abstract void setAgeLocked(boolean locked);
    public void minepets$setAgeLocked(boolean locked){setAgeLocked(locked);}
}
