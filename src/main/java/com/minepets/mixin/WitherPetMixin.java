package com.minepets.mixin;
import com.minepets.SpecialPets;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(WitherBoss.class)
public abstract class WitherPetMixin {
    @Shadow @Final private ServerBossEvent bossEvent;
    @Inject(method="aiStep",at=@At("HEAD"))
    private void mc$hide(CallbackInfo ci){if(SpecialPets.passive((WitherBoss)(Object)this))bossEvent.setVisible(false);}
    @Inject(method="customServerAiStep",at=@At("HEAD"),cancellable=true)
    private void mc$peace(ServerLevel level,CallbackInfo ci){if(SpecialPets.passive((WitherBoss)(Object)this))ci.cancel();}
    @Inject(method="performRangedAttack(ILnet/minecraft/world/entity/LivingEntity;)V",at=@At("HEAD"),cancellable=true)
    private void mc$attack(int head,LivingEntity target,CallbackInfo ci){if(SpecialPets.passive((WitherBoss)(Object)this))ci.cancel();}
    @Inject(method="dropCustomDeathLoot",at=@At("HEAD"),cancellable=true)
    private void mc$loot(ServerLevel level,DamageSource source,boolean killedByPlayer,CallbackInfo ci){if(SpecialPets.passive((WitherBoss)(Object)this))ci.cancel();}
    @Inject(method="checkDespawn",at=@At("HEAD"),cancellable=true)
    private void mc$despawn(CallbackInfo ci){if(SpecialPets.passive((WitherBoss)(Object)this))ci.cancel();}
    @Redirect(method="aiStep",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),require=0)
    private void mc$particles(Level level,ParticleOptions particle,double x,double y,double z,double vx,double vy,double vz){
        WitherBoss w=(WitherBoss)(Object)this;
        // Use synced NoAI + scale client-side; owner tags are not sent to clients.
        if(!SpecialPets.passive(w)&&!(w.isNoAi()&&w.getScale()<.5f))level.addParticle(particle,x,y,z,vx,vy,vz);
    }
}
