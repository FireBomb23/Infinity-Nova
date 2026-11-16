package com.exemplo.meumod.item;

import com.exemplo.meumod.client.TesseractRenderer;
import com.exemplo.meumod.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

/**
 * 3D Animated MCU Cosmic Cube / Tesseract housing raw spatial energy and emitting ambient cosmic particles.
 */
public class TesseractItem extends ColoredItem implements GeoItem {

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TesseractItem(Properties props, ChatFormatting color) {
        super(props, color);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "tesseract_controller", 0,
                state -> state.setAndContinue(IDLE_ANIMATION)));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide || !(entity instanceof Player player)) return;
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held || player.tickCount % 4 != 0) return;

        double angle = player.tickCount * 0.30D;
        double px = player.getX() + Math.cos(angle) * 0.42D;
        double py = player.getY() + 1.05D + level.random.nextDouble() * 0.35D;
        double pz = player.getZ() + Math.sin(angle) * 0.42D;
        level.addParticle(ModParticles.SPACE_WARP.get(), px, py, pz,
                (level.random.nextDouble() - 0.5D) * 0.02D, 0.025D, (level.random.nextDouble() - 0.5D) * 0.02D);
        if (player.tickCount % 8 == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz,
                    (level.random.nextDouble() - 0.5D) * 0.03D, 0.02D, (level.random.nextDouble() - 0.5D) * 0.03D);
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (level.isClientSide && entity.tickCount % 4 == 0) {
            double rx = entity.getX() + (level.random.nextDouble() - 0.5D) * 0.55D;
            double ry = entity.getY() + 0.35D + level.random.nextDouble() * 0.35D;
            double rz = entity.getZ() + (level.random.nextDouble() - 0.5D) * 0.55D;
            level.addParticle(ModParticles.SPACE_WARP.get(), rx, ry, rz,
                    (level.random.nextDouble() - 0.5D) * 0.02D, 0.03D, (level.random.nextDouble() - 0.5D) * 0.02D);
            if (entity.tickCount % 8 == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, rx, ry, rz, 0.0D, 0.02D, 0.0D);
            }
        }
        return super.onEntityItemUpdate(stack, entity);
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private TesseractRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new TesseractRenderer();
                }
                return renderer;
            }
        });
    }
}
