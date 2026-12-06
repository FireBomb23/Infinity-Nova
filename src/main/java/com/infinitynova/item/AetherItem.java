package com.infinitynova.item;

import com.infinitynova.client.AetherRenderer;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModParticles;
import com.infinitynova.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The Aether — fluid dark-matter form of the Reality Stone,
 * offering Crimson Tendrils, Reality Distortion, Aether Phase, Dark Matter Convergence, and extraction.
 */
public class AetherItem extends AbstractReceptacleItem {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation VEIL_ANIM = RawAnimation.begin().thenPlay("veil");
    private static final RawAnimation SURGE_ANIM = RawAnimation.begin().thenPlay("surge");

    public AetherItem(Properties props, ChatFormatting color) {
        super(props, color);
    }

    @Override
    protected String tooltipPrefix() { return "aether"; }

    @Override
    protected String messagePrefix() { return "aether"; }

    @Override
    protected ChatFormatting extractionMessageColor() { return ChatFormatting.RED; }

    @Override
    protected Supplier<? extends Item> extractedStoneSupplier() { return ModItems.REALITY_STONE; }

    @Override
    protected ParticleOptions primaryParticle() { return ModParticles.REALITY_SHARD.get(); }

    @Override
    protected ParticleOptions secondaryParticle() { return ModParticles.REALITY_SHARD.get(); }

    @Override
    protected SoundEvent shatterSound() { return SoundEvents.AMETHYST_CLUSTER_BREAK; }

    @Override
    protected SoundEvent stoneExtractSound() { return ModSounds.REALITY_CAST.get(); }

    @Override
    protected int ambientTickInterval() { return 5; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "aether_controller", 2,
                state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("veil", VEIL_ANIM)
                .triggerableAnim("surge", SURGE_ANIM));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private AetherRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new AetherRenderer();
                }
                return renderer;
            }
        });
    }
}
