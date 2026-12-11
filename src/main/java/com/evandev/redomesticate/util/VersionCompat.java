package com.evandev.redomesticate.util;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.gamerules.GameRules;

public class VersionCompat {

    public static void sendMessage(Player player, Component message, boolean actionBar) {
        if (actionBar) player.sendOverlayMessage(message);
        else player.sendSystemMessage(message);
    }

    public static long getDayTime(Level level) {
        return level.getOverworldClockTime();
    }

    public static InteractionResult sidedSuccess(boolean clientSide) {
        return InteractionResult.SUCCESS;
    }

    public static @Nullable MinecraftServer getServer(Entity entity) {
        return entity.level().getServer();
    }

    public static <T extends Entity> @Nullable T create(EntityType<T> type, Level level) {
        return type.create(level, EntitySpawnReason.MOB_SUMMONED);
    }

    public static void spawnAtLocation(Entity entity, ItemStack stack) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            entity.spawnAtLocation(serverLevel, stack);
        }
    }

    public static @Nullable UUID getOwnerUUID(OwnableEntity entity) {
        EntityReference<LivingEntity> owner = entity.getOwnerReference();
        return owner == null ? null : owner.getUUID();
    }

    public static void setOwnerUUID(TamableAnimal entity, @Nullable UUID uuid) {
        entity.setOwnerReference(uuid == null ? null : EntityReference.of(uuid));
    }

    public static boolean isDamageSourceBlocked(LivingEntity entity, DamageSource source) {
        return entity.getItemBlockingWith() != null;
    }

    public static boolean showDeathMessages(ServerLevel level) {
        return level.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES);
    }

    public static <T> Optional<Holder<T>> getHolder(RegistryAccess access, ResourceKey<? extends Registry<? extends T>> registry, Identifier id) {
        return access.lookup(registry).flatMap(reg -> reg.<T>get(id).map(holder -> holder));
    }

    public static ItemStack createEnchantedBook(EnchantmentInstance enchantment) {
        return EnchantmentHelper.createBook(enchantment);
    }

    public static void swing(LivingEntity entity, InteractionHand hand, boolean updateSelf) {
        entity.swing(hand, SwingAnimation.DEFAULT, updateSelf);
    }

    public static void startRiding(Entity rider, Entity vehicle) {
        rider.startRiding(vehicle, true, true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static EntityDataSerializer<Object> syncedUUIDSerializer() {
        return (EntityDataSerializer) EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE;
    }

    public static void defineSyncedUUID(SynchedEntityData.Builder builder, EntityDataAccessor<Object> accessor) {
        builder.define(accessor, Optional.empty());
    }

    @SuppressWarnings("unchecked")
    public static @Nullable UUID getSyncedUUID(SynchedEntityData data, EntityDataAccessor<Object> accessor) {
        return ((Optional<EntityReference<LivingEntity>>) data.get(accessor)).map(EntityReference::getUUID).orElse(null);
    }

    public static void setSyncedUUID(SynchedEntityData data, EntityDataAccessor<Object> accessor, @Nullable UUID uuid) {
        data.set(accessor, Optional.ofNullable(uuid).map(EntityReference::<LivingEntity>of));
    }
}
