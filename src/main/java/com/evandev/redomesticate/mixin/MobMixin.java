package com.evandev.redomesticate.mixin;

import com.evandev.redomesticate.util.VersionCompat;
import com.evandev.redomesticate.util.NbtCompat;
import com.evandev.redomesticate.api.ICommandableMob;
import com.evandev.redomesticate.compat.alexsmobs.AlexsMobsCompat;
import com.evandev.redomesticate.platform.Services;
import com.evandev.redomesticate.api.ITameableEntity;
import com.evandev.redomesticate.api.PetCommand;
import com.evandev.redomesticate.config.ModConfig;
import com.evandev.redomesticate.registry.ModEnchantments;
import com.evandev.redomesticate.registry.ModTags;
import com.evandev.redomesticate.util.TameableUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import com.mojang.serialization.Codec;
import net.minecraft.world.phys.Vec3;

@Mixin(Mob.class)
public abstract class MobMixin extends LivingEntity implements ICommandableMob, ITameableEntity {


    protected MobMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
    private void redomesticate$preventDespawn(CallbackInfo ci) {
        if (this.redomesticate$isTame()) {
            this.noActionTime = 0;
            ci.cancel();
        }
    }


    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void redomesticate$readLegacyData(ValueInput input, CallbackInfo ci) {
        if (!AlexsMobsCompat.hasNativeCommands((Mob) (Object) this)) {
            input.getInt("RedomesticateCommand").ifPresent(this::redomesticate$setCommand);
        }
        input.read("RedomesticateTamed", Codec.BOOL).ifPresent(this::redomesticate$setTame);
        input.read("RedomesticateOwner", UUIDUtil.CODEC).ifPresent(this::redomesticate$setTameOwnerUUID);
    }

    @Override
    public int redomesticate$getCommand() {
        if (AlexsMobsCompat.hasNativeCommands((Mob) (Object) this)) {
            return AlexsMobsCompat.getCommand((Mob) (Object) this).getId();
        }
        return Services.PLATFORM.getPetState((Mob) (Object) this).command();
    }

    @Override
    public void redomesticate$setCommand(int command) {
        if (AlexsMobsCompat.hasNativeCommands((Mob) (Object) this)) {
            AlexsMobsCompat.setCommand((Mob) (Object) this, PetCommand.fromId(command));
            return;
        }
        Mob mob = (Mob) (Object) this;
        Services.PLATFORM.setPetState(mob, Services.PLATFORM.getPetState(mob).withCommand(command));
    }

    @Override
    public boolean redomesticate$isTame() {
        return Services.PLATFORM.getPetState((Mob) (Object) this).tamed();
    }

    @Override
    public void redomesticate$setTame(boolean value) {
        Mob mob = (Mob) (Object) this;
        Services.PLATFORM.setPetState(mob, Services.PLATFORM.getPetState(mob).withTamed(value));
    }

    @Nullable
    @Override
    public UUID redomesticate$getTameOwnerUUID() {
        return Services.PLATFORM.getPetState((Mob) (Object) this).owner().orElse(null);
    }

    @Override
    public void redomesticate$setTameOwnerUUID(@Nullable UUID uuid) {
        Mob mob = (Mob) (Object) this;
        Services.PLATFORM.setPetState(mob, Services.PLATFORM.getPetState(mob).withOwner(uuid));
    }

    @Nullable
    @Override
    public LivingEntity redomesticate$getTameOwner() {
        UUID uuid = this.redomesticate$getTameOwnerUUID();
        return uuid == null ? null : this.level().getPlayerByUUID(uuid);
    }

    @Inject(
            method = "pickUpItem(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/item/ItemEntity;)V",
            at = @At(value = "HEAD"),
            cancellable = true
    )
    private void pickUpItem(ServerLevel level, ItemEntity itemEntity, CallbackInfo ci) {
        if (TameableUtils.isTamed(this) && TameableUtils.hasEnchant(this, ModEnchantments.LINKED_INVENTORY)) {
            Entity owner = TameableUtils.getOwnerOf(this);
            if (owner instanceof Player player) {
                ci.cancel();
                if (player.addItem(itemEntity.getItem())) {
                    itemEntity.discard();
                } else {
                    itemEntity.copyPosition(player);
                }
            }

        }
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void globalInteract(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack itemInHand = player.getItemInHand(hand);
        Mob mob = (Mob) (Object) this;

        if (TameableUtils.isTamed(mob) && TameableUtils.isPetOf(player, mob)) {
            if (ModConfig.get().trinaryCommandSystem && !player.isShiftKeyDown() && mob.getType().builtInRegistryHolder().is(ModTags.COMMAND_WHITELIST) && !(mob instanceof AbstractHorse) && itemInHand.isEmpty()) {
                if (!player.level().isClientSide()) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();

                    if (mob instanceof TamableAnimal tamable) {
                        tamable.setOrderedToSit(false);
                    }

                    this.playerSetCommand(player, mob);
                }

                VersionCompat.swing(player, hand, true);
                cir.setReturnValue(VersionCompat.sidedSuccess(player.level().isClientSide()));
            }
        }
    }

    @Override
    public boolean redomesticate$isStayingStill() {
        return this.redomesticate$getPetCommand() == PetCommand.SIT;
    }

    @Override
    public boolean redomesticate$isFollowingOwner() {
        return this.redomesticate$getPetCommand() == PetCommand.FOLLOW;
    }

    @Override
    public boolean redomesticate$isValidAttackTarget(LivingEntity target) {
        return true;
    }
}