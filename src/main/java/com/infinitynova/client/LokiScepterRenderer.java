package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.LokiScepterItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.Optional;

/**
 * GeckoLib renderer for Loki's Scepter with crisp 2D GUI icon, emissive golden
 * Mind Stone core, and a 2-pass translucent blue crystal outer shell.
 */
public class LokiScepterRenderer extends GuiIconGeoItemRenderer<LokiScepterItem> {

    private static final ResourceLocation GUI_ICON =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/loki_scepter.png");

    private boolean renderingGemShell;
    private boolean suppressPostCleanup;

    public LokiScepterRenderer() {
        super(new LokiScepterModel(), GUI_ICON, null);
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, LokiScepterItem animatable, BakedGeoModel bakedModel,
                               RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                               float partialTick, int packedLight, int packedOverlay) {
                if (!renderingGemShell) {
                    super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer,
                            partialTick, packedLight, packedOverlay);
                }
            }
        });
    }

    @Override
    public RenderType getRenderType(LokiScepterItem animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void doPostRenderCleanup() {
        if (!suppressPostCleanup) {
            super.doPostRenderCleanup();
        }
    }

    @Override
    public void defaultRender(PoseStack poseStack, LokiScepterItem animatable, MultiBufferSource bufferSource,
                              @Nullable RenderType renderType, @Nullable VertexConsumer buffer,
                              float yaw, float partialTick, int packedLight) {
        ResourceLocation texture = getTextureLocation(animatable);
        BakedGeoModel baked = getGeoModel().getBakedModel(getGeoModel().getModelResource(animatable, this));

        Optional<GeoBone> handle = baked.getBone("handle");
        Optional<GeoBone> ring = baked.getBone("ring");
        Optional<GeoBone> head = baked.getBone("head");
        Optional<GeoBone> gemCore = baked.getBone("gem_core");
        Optional<GeoBone> gemShell = baked.getBone("gem_shell");
        Optional<GeoBone> gemCradle = baked.getBone("gem_cradle");

        try {
            // Pass 1: Render opaque scepter + glowing golden Mind Stone core first.
            suppressPostCleanup = true;
            renderingGemShell = false;
            gemShell.ifPresent(b -> b.setHidden(true));
            handle.ifPresent(b -> b.setHidden(false));
            ring.ifPresent(b -> b.setHidden(false));
            head.ifPresent(b -> b.setHidden(false));
            gemCore.ifPresent(b -> b.setHidden(false));
            gemCradle.ifPresent(b -> b.setHidden(false));

            RenderType opaqueType = RenderType.entityCutoutNoCull(texture);
            super.defaultRender(poseStack, animatable, bufferSource, opaqueType, buffer,
                    yaw, partialTick, packedLight);

            if (bufferSource instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch(opaqueType);
            }

            // Pass 2: Render translucent blue crystal layer over depth-locked Mind Stone core.
            suppressPostCleanup = false;
            renderingGemShell = true;
            gemShell.ifPresent(b -> b.setHidden(false));
            handle.ifPresent(b -> b.setHidden(true));
            ring.ifPresent(b -> b.setHidden(true));
            head.ifPresent(b -> b.setHidden(true));
            gemCore.ifPresent(b -> b.setHidden(true));
            gemCradle.ifPresent(b -> b.setHidden(true));

            RenderType shellType = RenderType.entityTranslucentCull(texture);
            super.defaultRender(poseStack, animatable, bufferSource, shellType, bufferSource.getBuffer(shellType),
                    yaw, partialTick, LightTexture.FULL_BRIGHT);
        } finally {
            suppressPostCleanup = false;
            renderingGemShell = false;
            gemShell.ifPresent(b -> b.setHidden(false));
            handle.ifPresent(b -> b.setHidden(false));
            ring.ifPresent(b -> b.setHidden(false));
            head.ifPresent(b -> b.setHidden(false));
            gemCore.ifPresent(b -> b.setHidden(false));
            gemCradle.ifPresent(b -> b.setHidden(false));
            super.doPostRenderCleanup();
        }
    }
}
