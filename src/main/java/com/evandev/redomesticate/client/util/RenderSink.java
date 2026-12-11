package com.evandev.redomesticate.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public interface RenderSink {

    void draw(PoseStack poseStack, RenderType renderType, Drawer drawer);

    void item(ItemStack stack, Entity holder, PoseStack poseStack, int light);

    @FunctionalInterface
    interface Drawer {
        void draw(PoseStack poseStack, VertexConsumer consumer);
    }

    static RenderSink of(SubmitNodeCollector collector) {
        return new RenderSink() {
            @Override
            public void draw(PoseStack poseStack, RenderType renderType, Drawer drawer) {
                collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
                    PoseStack local = new PoseStack();
                    local.last().set(pose);
                    drawer.draw(local, consumer);
                });
            }

            @Override
            public void item(ItemStack stack, Entity holder, PoseStack poseStack, int light) {
                ItemStackRenderState state = new ItemStackRenderState();
                Minecraft.getInstance().getItemModelResolver().updateForNonLiving(state, stack, ItemDisplayContext.GROUND, holder);
                state.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
            }
        };
    }
}
