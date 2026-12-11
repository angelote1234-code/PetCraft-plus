package com.evandev.redomesticate.registry;

import com.evandev.redomesticate.Constants;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;

/*
 * Custom render types. 26.1+ builds them from render pipelines; the shaders are the vanilla glint and end portal ones.
 */
public class ModRenderTypes {
    private static final RenderPipeline.Snippet GLINT_SNIPPET = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withVertexShader("core/glint")
            .withFragmentShader("core/glint")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .buildSnippet();

    /* Additive, depth tested glint used by the psychic wall and healing aura. */
    private static final RenderPipeline GLINT_ADDITIVE = RenderPipeline.builder(GLINT_SNIPPET)
            .withLocation(id("pipeline/glint_additive"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
            .build();

    /* Opaque glint-shaded geometry used by the shadow hands. */
    private static final RenderPipeline GLINT_OPAQUE = RenderPipeline.builder(GLINT_SNIPPET)
            .withLocation(id("pipeline/glint_opaque"))
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
            .build();

    public static final RenderType VOID_CLOUD = RenderType.create("void_cloud", RenderSetup.builder(RenderPipelines.END_PORTAL)
            .withTexture("Sampler0", AbstractEndPortalRenderer.END_SKY_LOCATION)
            .withTexture("Sampler1", id("textures/void_cloud.png"))
            .createRenderSetup());
    public static final RenderType PSYCHIC_WALL_BORDER = RenderType.create("psychic_wall_border", RenderSetup.builder(GLINT_ADDITIVE)
            .withTexture("Sampler0", id("textures/psychic_wall_border.png"))
            .sortOnUpload()
            .createRenderSetup());
    public static final RenderType HEALING_AURA = RenderType.create("healing_aura", RenderSetup.builder(GLINT_ADDITIVE)
            .withTexture("Sampler0", id("textures/healing_aura.png"))
            .sortOnUpload()
            .createRenderSetup());
    public static final RenderType IFRAME_GLINT = RenderType.create("iframe_glint", RenderSetup.builder(RenderPipelines.GLINT)
            .withTexture("Sampler0", id("textures/immunity_frame_overlay.png"))
            .setTextureTransform(new TextureTransform("iframe_texturing", () -> scrollingMatrix(3, 7L, (float) (Math.PI / 4F), false)))
            .createRenderSetup());
    public static final RenderType SHADOW_HAND_ENTITY = RenderType.create("shadow_hand_entity", RenderSetup.builder(GLINT_OPAQUE)
            .withTexture("Sampler0", id("textures/shadow_hand.png"))
            .setTextureTransform(new TextureTransform("shadow_hand_texturing", () -> scrollingMatrix(0.5F, 2L, 0, true)))
            .useLightmap()
            .createRenderSetup());
    public static final RenderType PSYCHIC_WALL = RenderType.create("psychic_wall", RenderSetup.builder(GLINT_ADDITIVE)
            .withTexture("Sampler0", id("textures/psychic_wall_overlay.png"))
            .setTextureTransform(new TextureTransform("psychic_wall_texturing", ModRenderTypes::psychicWallMatrix))
            .sortOnUpload()
            .createRenderSetup());

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, path);
    }

    private static Matrix4f scrollingMatrix(float scale, long speed, float rotation, boolean downwards) {
        long i = Util.getMillis() * speed;
        float offset = (float) (i % 30000L) / 30000.0F;
        Matrix4f matrix4f = new Matrix4f().translation(0, downwards ? -offset : offset, 0.0F);
        return matrix4f.rotateZ(rotation).scale(scale);
    }

    private static Matrix4f psychicWallMatrix() {
        long i = Util.getMillis() * 2;
        float f2 = (float) Math.sin(i / 20000.0F) + 1.0F;
        float f3 = (float) Math.cos(i / 20000.0F) + 1.0F;
        return new Matrix4f().translation(1 + f2, 1 + f3, 0.0F).scale(0.5F);
    }
}
