package com.infinitynova.item;

import com.infinitynova.client.TesseractRenderer;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModParticles;
import com.infinitynova.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 3D Animated MCU Cosmic Cube / Tesseract housing raw Space Stone energy,
 * exposing 4 Hwei spatial abilities ([R] / [G]) and safe Shift + Hold RMB extraction.
 */
public class TesseractItem extends AbstractReceptacleItem {

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SURGE_ANIM = RawAnimation.begin().thenPlay("surge");
    private static final RawAnimation WARP_ANIM = RawAnimation.begin().thenPlay("warp");

    public TesseractItem(Properties props, ChatFormatting color) {
        super(props, color);
    }

    @Override
    protected String tooltipPrefix() { return "tesseract"; }

    @Override
    protected String messagePrefix() { return "tesseract"; }

    @Override
    protected ChatFormatting extractionMessageColor() { return ChatFormatting.AQUA; }

    @Override
    protected Supplier<? extends Item> extractedStoneSupplier() { return ModItems.SPACE_STONE; }

    @Override
    protected ParticleOptions primaryParticle() { return ModParticles.SPACE_WARP.get(); }

    @Override
    protected ParticleOptions secondaryParticle() { return ParticleTypes.ELECTRIC_SPARK; }

    @Override
    protected SoundEvent shatterSound() { return SoundEvents.GLASS_BREAK; }

    @Override
    protected SoundEvent stoneExtractSound() { return ModSounds.TESSERACT_PULSE.get(); }

    @Override
    protected int ambientTickInterval() { return 4; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "tesseract_controller", 0,
                state -> state.setAndContinue(IDLE_ANIMATION))
                .triggerableAnim("surge", SURGE_ANIM)
                .triggerableAnim("warp", WARP_ANIM));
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
