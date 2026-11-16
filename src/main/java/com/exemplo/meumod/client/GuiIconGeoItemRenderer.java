package com.exemplo.meumod.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/**
 * Base GeoItemRenderer that displays a crisp fullbright 2D icon in GUI slots
 * with an optional pulsing aura/glint overlay, while keeping the full 3D GeckoLib model in world/hand.
 */
public abstract class GuiIconGeoItemRenderer<T extends Item & GeoAnimatable> extends GeoItemRenderer<T> {

    private final ResourceLocation defaultGuiIcon;
    @Nullable
    private final ResourceLocation auraOverlay;

    protected GuiIconGeoItemRenderer(GeoModel<T> model, ResourceLocation defaultGuiIcon, @Nullable ResourceLocation auraOverlay) {
        super(model);
        this.defaultGuiIcon = defaultGuiIcon;
        this.auraOverlay = auraOverlay;
    }

    protected ResourceLocation getGuiIcon() {
        return defaultGuiIcon;
    }

    @Nullable
    protected ResourceLocation getAuraOverlay() {
        return auraOverlay;
    }

    @Override
    protected void renderInGui(ItemDisplayContext transformType, PoseStack poseStack,
                               MultiBufferSource bufferSource, int packedLight, int packedOverlay, float partialTick) {
        Lighting.setupForFlatItems();
        MultiBufferSource.BufferSource buf = (bufferSource instanceof MultiBufferSource.BufferSource bs)
                ? bs
                : Minecraft.getInstance().renderBuffers().bufferSource();

        poseStack.pushPose();
        PoseStack.Pose pose = poseStack.last();

        // Crisp 2D fullbright sprite
        drawFullBrightQuad(buf.getBuffer(RenderType.entityCutoutNoCull(getGuiIcon())), pose, 255, 0.50F);
        buf.endBatch();

        // Optional pulsing aura/sparkle shimmer overlay
        ResourceLocation aura = getAuraOverlay();
        if (aura != null) {
            float wave = 0.5F + 0.5F * Mth.sin((float) (Util.getMillis() * 0.0045D));
            int alpha = (int) ((0.42F + 0.45F * wave) * 255.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            drawFullBrightQuad(buf.getBuffer(RenderType.entityTranslucent(aura)), pose, alpha, 0.51F);
            buf.endBatch();
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        } else {
            RenderSystem.enableDepthTest();
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        Lighting.setupFor3DItems();
        poseStack.popPose();
    }

    private static void drawFullBrightQuad(VertexConsumer vc, PoseStack.Pose pose, int alpha, float z) {
        vc.addVertex(pose, 0.0F, 0.0F, z).setColor(255, 255, 255, alpha)
                .setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, 1.0F);
        vc.addVertex(pose, 1.0F, 0.0F, z).setColor(255, 255, 255, alpha)
                .setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, 1.0F);
        vc.addVertex(pose, 1.0F, 1.0F, z).setColor(255, 255, 255, alpha)
                .setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, 1.0F);
        vc.addVertex(pose, 0.0F, 1.0F, z).setColor(255, 255, 255, alpha)
                .setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, 1.0F);
    }
}
