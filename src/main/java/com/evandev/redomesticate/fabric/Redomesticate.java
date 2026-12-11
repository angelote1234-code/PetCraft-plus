package com.evandev.redomesticate.fabric;

import com.evandev.redomesticate.CommonClass;
import com.evandev.redomesticate.Constants;
import com.evandev.redomesticate.api.taming.TamingDefinition;
import com.evandev.redomesticate.api.taming.TransformationDefinition;
import com.evandev.redomesticate.event.EventProxy;
import com.evandev.redomesticate.event.InteractionHandler;
import com.evandev.redomesticate.mixin.accessor.PoiTypesAccessor;
import com.evandev.redomesticate.fabric.network.FabricNetworking;
import com.evandev.redomesticate.fabric.registry.FabricModLoot;
import com.evandev.redomesticate.registry.ModPOIs;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.village.poi.PoiType;


public class Redomesticate implements ModInitializer {

    @Override
    public void onInitialize() {
        CommonClass.init();
        com.evandev.redomesticate.fabric.platform.FabricAttachments.init();
        FabricNetworking.initMain();
        // Upstream enchanted loot is deliberately not registered in this fork.

        ServerLifecycleEvents.SERVER_STARTING.register(EventProxy::serverStart);
        ServerLifecycleEvents.SERVER_STOPPED.register(EventProxy::serverStopped);
        ServerTickEvents.END_LEVEL_TICK.register(EventProxy::onServerTick);
        ServerEntityEvents.ENTITY_LOAD.register(EventProxy::onEntityJoinWorldEvent);
        ServerEntityEvents.ENTITY_UNLOAD.register(EventProxy::onEntityLeaveWorld);
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> EventProxy.onPlayerStartTracking(player, entity));
        ServerEntityLevelChangeEvents.AFTER_ENTITY_CHANGE_LEVEL.register((originalEntity, newEntity, origin, destination) -> {
            EventProxy.onEntityTravelToDimension(newEntity, destination);
        });

        DynamicRegistries.registerSynced(TamingDefinition.REGISTRY_KEY, TamingDefinition.CODEC);
        DynamicRegistries.registerSynced(TransformationDefinition.REGISTRY_KEY, TransformationDefinition.CODEC);


        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            return InteractionHandler.handleEntityInteraction(player, hand, entity);
        });


        ResourceKey<PoiType> petBedKey = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pet_bed"));
        BuiltInRegistries.POINT_OF_INTEREST_TYPE.get(petBedKey).ifPresent(petBedHolder -> PoiTypesAccessor.registerBlockStates(petBedHolder, ModPOIs.getBeds()));
    }
}
