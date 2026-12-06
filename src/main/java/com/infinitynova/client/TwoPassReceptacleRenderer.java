package com.infinitynova.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.List;

/**
 * Shared 2-pass GeckoLib item renderer with crisp 2D GUI icon, emissive Pass 1 opaque bones
 * ({@link AutoGlowingGeoLayer}), and Pass 2 fullbright {@code entityTranslucentCull} energy layers.
 */
public abstract class TwoPassReceptacleRenderer<T extends Item & GeoAnimatable> extends GuiIconGeoItemRenderer<T> {

    private final List<String> opaqueBones;
    private final List<String> translucentBones;
    private boolean renderingTranslucent;
    private boolean suppressPostCleanup;

    protected TwoPassReceptacleRenderer(GeoModel<T> model, ResourceLocation guiIcon,
                                        List<String> opaqueBones, List<String> translucentBones) {
        super(model, guiIcon, null);
        this.opaqueBones = opaqueBones;
        this.translucentBones = translucentBones;
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel,
                               RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                               float partialTick, int packedLight, int packedOverlay) {
                if (!renderingTranslucent) {
                    super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer,
                            partialTick, packedLight, packedOverlay);
                }
            }
        });
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture,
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
    public void defaultRender(PoseStack poseStack, T animatable, MultiBufferSource bufferSource,
                              @Nullable RenderType renderType, @Nullable VertexConsumer buffer,
                              float yaw, float partialTick, int packedLight) {
        ResourceLocation texture = getTextureLocation(animatable);
        BakedGeoModel baked = getGeoModel().getBakedModel(getGeoModel().getModelResource(animatable, this));

        try {
            // Pass 1: opaque bones + AutoGlowingGeoLayer
            suppressPostCleanup = true;
            renderingTranslucent = false;
            setBonesHidden(baked, opaqueBones, false);
            setBonesHidden(baked, translucentBones, true);

            RenderType opaqueType = RenderType.entityCutoutNoCull(texture);
            super.defaultRender(poseStack, animatable, bufferSource, opaqueType, buffer,
                    yaw, partialTick, packedLight);

            if (bufferSource instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch(opaqueType);
            }

            // Pass 2: translucent aura/rune bones over depth-locked Pass 1
            suppressPostCleanup = false;
            renderingTranslucent = true;
            setBonesHidden(baked, opaqueBones, true);
            setBonesHidden(baked, translucentBones, false);

            RenderType shellType = RenderType.entityTranslucentCull(texture);
            super.defaultRender(poseStack, animatable, bufferSource, shellType, bufferSource.getBuffer(shellType),
                    yaw, partialTick, LightTexture.FULL_BRIGHT);
        } finally {
            suppressPostCleanup = false;
            renderingTranslucent = false;
            setBonesHidden(baked, opaqueBones, false);
            setBonesHidden(baked, translucentBones, false);
            super.doPostRenderCleanup();
        }
    }

    private static void setBonesHidden(BakedGeoModel baked, List<String> names, boolean hidden) {
        for (String name : names) {
            baked.getBone(name).ifPresent(b -> b.setHidden(hidden));
        }
    }
}
