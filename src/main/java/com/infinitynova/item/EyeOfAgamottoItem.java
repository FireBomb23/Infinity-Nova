package com.infinitynova.item;

import com.infinitynova.client.EyeOfAgamottoRenderer;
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
 * Eye of Agamotto — Kamar-Taj relic housing the Time Stone,
 * offering temporal stasis, Time Loop rewind, Chrono Field, Age Manipulation, and extraction.
 */
public class EyeOfAgamottoItem extends AbstractReceptacleItem {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.eye_of_agamotto.idle");
    private static final RawAnimation OPEN_ANIM = RawAnimation.begin().thenPlay("animation.eye_of_agamotto.open");
    private static final RawAnimation CAST_ANIM = RawAnimation.begin().thenPlay("animation.eye_of_agamotto.cast");
    private static final RawAnimation REWIND_ANIM = RawAnimation.begin().thenPlay("animation.eye_of_agamotto.rewind");

    public EyeOfAgamottoItem(Properties props, ChatFormatting color) {
        super(props, color);
    }

    @Override
    protected String tooltipPrefix() { return "eye_of_agamotto"; }

    @Override
    protected String messagePrefix() { return "eye"; }

    @Override
    protected ChatFormatting extractionMessageColor() { return ChatFormatting.GREEN; }

    @Override
    protected Supplier<? extends Item> extractedStoneSupplier() { return ModItems.TIME_STONE; }

    @Override
    protected ParticleOptions primaryParticle() { return ModParticles.TIME_RUNE.get(); }

    @Override
    protected ParticleOptions secondaryParticle() { return ModParticles.TIME_RUNE.get(); }

    @Override
    protected SoundEvent shatterSound() { return SoundEvents.BEACON_DEACTIVATE; }

    @Override
    protected SoundEvent stoneExtractSound() { return ModSounds.TIME_CAST.get(); }

    @Override
    protected int ambientTickInterval() { return 6; }

    @Override
    public void inventoryTick(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level,
                              net.minecraft.world.entity.Entity entity, int slotId, boolean isSelected) {
        // Inactive outside the Curios necklace slot; ambient particles are spawned only when worn in necklace.
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "eye_controller", 2,
                state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("open", OPEN_ANIM)
                .triggerableAnim("cast", CAST_ANIM)
                .triggerableAnim("rewind", REWIND_ANIM));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private EyeOfAgamottoRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new EyeOfAgamottoRenderer();
                }
                return renderer;
            }
        });
    }
}
