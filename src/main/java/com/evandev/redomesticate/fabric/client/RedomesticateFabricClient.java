package com.evandev.redomesticate.fabric.client;

import com.evandev.redomesticate.client.LayerManager;
import com.evandev.redomesticate.client.event.OutlineColorCallback;
import com.evandev.redomesticate.client.particle.*;
import com.evandev.redomesticate.client.registry.OreColorRegistry;
import com.evandev.redomesticate.client.render.*;
import com.evandev.redomesticate.content.entity.HighlightedBlockEntity;
import com.evandev.redomesticate.fabric.network.FabricNetworking;
import com.evandev.redomesticate.registry.ModEntities;
import com.evandev.redomesticate.registry.ModParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EntityType;


public class RedomesticateFabricClient implements ClientModInitializer {

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.CHAIN_LIGHTNING.get(), ChainLightningRender::new);
        EntityRendererRegistry.register(ModEntities.GIANT_BUBBLE.get(), GiantBubbleRender::new);
        EntityRendererRegistry.register(ModEntities.PSYCHIC_WALL.get(), PsychicWallRender::new);
        EntityRendererRegistry.register(ModEntities.HIGHLIGHTED_BLOCK.get(), HighlightedBlockRender::new);
        EntityRendererRegistry.register(ModEntities.FOLLOWING_JUKEBOX.get(), JukeboxFollowerRender::new);
        EntityRendererRegistry.register(ModEntities.RECALL_BALL.get(), RecallBallRender::new);

        ParticleProviderRegistry.getInstance().register(ModParticles.DEFLECTION_SHIELD.get(), new ParticleDeflectionShield.Factory());
        ParticleProviderRegistry.getInstance().register(ModParticles.MAGNET.get(), ParticleMagnet.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.ZZZ.get(), ParticleZZZ.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.GIANT_POP.get(), ParticleGiantPop.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.SIMPLE_BUBBLE.get(), ParticleSimpleBubble.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.VAMPIRE.get(), ParticleVampire.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.SNIFF.get(), ParticleSniff.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.PSYCHIC_WALL.get(), ParticlePsychicWall.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.INTIMIDATION.get(), new ParticleIntimidation.Factory());
        ParticleProviderRegistry.getInstance().register(ModParticles.BLIGHT.get(), ParticleBlight.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.QUESTION_MARK_PARTICLE_TYPE.get(), ParticleQuestionMark.Factory::new);


        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (LayerManager.canApply(entityType)) {
                registrationHelper.register((RenderLayer) new LayerPetOverlays(entityRenderer));
            }
        });

        OutlineColorCallback.LISTENERS.add(entity -> {
            if (entity instanceof HighlightedBlockEntity blockEntity) {
                return OreColorRegistry.getBlockColor(blockEntity.getBlockState());
            }
            return null;
        });

        FabricNetworking.initClient();
    }
}
