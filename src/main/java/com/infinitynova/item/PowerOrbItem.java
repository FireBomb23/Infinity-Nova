package com.infinitynova.item;

import com.infinitynova.client.PowerOrbRenderer;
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
 * The Orb of Morag — containment sphere housing the Power Stone,
 * offering Cosmic Blast, Gravity Crush, Power Surge, Orbital Cataclysm, and extraction.
 */
public class PowerOrbItem extends AbstractReceptacleItem {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.power_orb.idle");
    private static final RawAnimation OPEN_ANIM = RawAnimation.begin().thenPlay("animation.power_orb.open");
    private static final RawAnimation BURST_ANIM = RawAnimation.begin().thenPlay("animation.power_orb.burst");
    private static final RawAnimation OVERLOAD_ANIM = RawAnimation.begin().thenPlay("animation.power_orb.overload");

    public PowerOrbItem(Properties props, ChatFormatting color) {
        super(props, color);
    }

    @Override
    protected String tooltipPrefix() { return "power_orb"; }

    @Override
    protected String messagePrefix() { return "orb"; }

    @Override
    protected ChatFormatting extractionMessageColor() { return ChatFormatting.DARK_PURPLE; }

    @Override
    protected Supplier<? extends Item> extractedStoneSupplier() { return ModItems.POWER_STONE; }

    @Override
    protected ParticleOptions primaryParticle() { return ModParticles.POWER_SPARK.get(); }

    @Override
    protected ParticleOptions secondaryParticle() { return ModParticles.POWER_SPARK.get(); }

    @Override
    protected SoundEvent shatterSound() { return SoundEvents.IRON_GOLEM_DAMAGE; }

    @Override
    protected SoundEvent stoneExtractSound() { return ModSounds.POWER_CAST.get(); }

    @Override
    protected int ambientTickInterval() { return 6; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "orb_controller", 2,
                state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("open", OPEN_ANIM)
                .triggerableAnim("burst", BURST_ANIM)
                .triggerableAnim("overload", OVERLOAD_ANIM));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private PowerOrbRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new PowerOrbRenderer();
                }
                return renderer;
            }
        });
    }
}
