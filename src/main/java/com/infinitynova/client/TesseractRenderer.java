package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.item.TesseractItem;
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

public class TesseractRenderer extends GuiIconGeoItemRenderer<TesseractItem> {

    private static final ResourceLocation GUI_ICON =
            ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "textures/item/tesseract.png");

    private boolean renderingOuterGlass;
    private boolean suppressPostCleanup;

    public TesseractRenderer() {
        super(new TesseractModel(), GUI_ICON, null);
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, TesseractItem animatable, BakedGeoModel bakedModel,
                               RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                               float partialTick, int packedLight, int packedOverlay) {
                // Only illuminate inner singularity core and energy rings; never wash out the outer glass shell.
                if (!renderingOuterGlass) {
                    super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer,
                            partialTick, packedLight, packedOverlay);
                }
            }
        });
    }

    @Override
    public RenderType getRenderType(TesseractItem animatable, ResourceLocation texture,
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
    public void defaultRender(PoseStack poseStack, TesseractItem animatable, MultiBufferSource bufferSource,
                              @Nullable RenderType renderType, @Nullable VertexConsumer buffer,
                              float yaw, float partialTick, int packedLight) {
        ResourceLocation texture = getTextureLocation(animatable);
        BakedGeoModel baked = getGeoModel().getBakedModel(getGeoModel().getModelResource(animatable, this));

        Optional<GeoBone> outerGlass = baked.getBone("outer_glass");
        Optional<GeoBone> innerCore = baked.getBone("inner_core");
        Optional<GeoBone> midEnergy = baked.getBone("mid_energy");
        Optional<GeoBone> midRing = baked.getBone("mid_ring");

        try {
            // Pass 1: Keep GeoItemRenderer state alive across both passes; render opaque core + cutout rings first.
            suppressPostCleanup = true;
            renderingOuterGlass = false;
            outerGlass.ifPresent(b -> b.setHidden(true));
            innerCore.ifPresent(b -> b.setHidden(false));
            midEnergy.ifPresent(b -> b.setHidden(false));
            midRing.ifPresent(b -> b.setHidden(false));

            RenderType coreType = RenderType.entityCutoutNoCull(texture);
            super.defaultRender(poseStack, animatable, bufferSource, coreType, buffer,
                    yaw, partialTick, LightTexture.FULL_BRIGHT);

            if (bufferSource instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch(coreType);
            }

            // Pass 2: Draw culled translucent sapphire cube over depth-locked inner core; run cleanup afterward.
            suppressPostCleanup = false;
            renderingOuterGlass = true;
            outerGlass.ifPresent(b -> b.setHidden(false));
            innerCore.ifPresent(b -> b.setHidden(true));
            midEnergy.ifPresent(b -> b.setHidden(true));
            midRing.ifPresent(b -> b.setHidden(true));

            RenderType glassType = RenderType.entityTranslucentCull(texture);
            super.defaultRender(poseStack, animatable, bufferSource, glassType, bufferSource.getBuffer(glassType),
                    yaw, partialTick, LightTexture.FULL_BRIGHT);
        } finally {
            suppressPostCleanup = false;
            renderingOuterGlass = false;
            outerGlass.ifPresent(b -> b.setHidden(false));
            innerCore.ifPresent(b -> b.setHidden(false));
            midEnergy.ifPresent(b -> b.setHidden(false));
            midRing.ifPresent(b -> b.setHidden(false));
            super.doPostRenderCleanup();
        }
    }
}
