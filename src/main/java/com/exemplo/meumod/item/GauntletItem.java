package com.exemplo.meumod.item;

import com.exemplo.meumod.client.GauntletRenderer;
import com.exemplo.meumod.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The Infinity Gauntlet item with 3D GeckoLib model, Snap animation,
 * and 18 distinct Stone ability cast animations (3 per Infinity Stone).
 */
public class GauntletItem extends ColoredItem implements GeoItem {

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SNAP_ANIMATION = RawAnimation.begin().thenPlay("snap");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GauntletItem(Properties props, ChatFormatting color) {
        super(props, color);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<GauntletItem> controller = new AnimationController<>(
                this, "gauntlet_controller", 2, state -> state.setAndContinue(IDLE_ANIMATION));
        controller.triggerableAnim("snap", SNAP_ANIMATION);

        // Register all 18 Hwei ability cast animations cleanly from InfinityStoneType
        for (InfinityStoneType stone : InfinityStoneType.values()) {
            for (InfinityStoneType.AbilityDef ability : stone.abilities()) {
                controller.triggerableAnim(ability.animationName(),
                        RawAnimation.begin().thenPlay(ability.animationName()));
            }
        }

        // Keep legacy stone triggers in case anything references them
        controller.triggerableAnim("use_power",   RawAnimation.begin().thenPlay("use_power"));
        controller.triggerableAnim("use_space",   RawAnimation.begin().thenPlay("use_space"));
        controller.triggerableAnim("use_reality", RawAnimation.begin().thenPlay("use_reality"));
        controller.triggerableAnim("use_soul",    RawAnimation.begin().thenPlay("use_soul"));
        controller.triggerableAnim("use_time",    RawAnimation.begin().thenPlay("use_time"));
        controller.triggerableAnim("use_mind",    RawAnimation.begin().thenPlay("use_mind"));

        controllers.add(controller);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide || !(entity instanceof Player player)) return;
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held || player.tickCount % 7 != 0) return;

        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents == null) return;

        List<ParticleOptions> activeParticles = new ArrayList<>(6);
        for (int i = 0; i < contents.getSlots(); i++) {
            ItemStack inner = contents.getStackInSlot(i);
            if (!inner.isEmpty() && inner.getItem() instanceof StoneItem stone) {
                activeParticles.add(particleForStone(stone.getStoneType()));
            }
        }
        if (activeParticles.isEmpty()) return;

        ParticleOptions chosen = activeParticles.get(Math.floorMod(player.tickCount / 7, activeParticles.size()));
        double angle = player.tickCount * 0.28D;
        double px = player.getX() + Math.cos(angle) * 0.42D;
        double py = player.getY() + 1.05D + level.random.nextDouble() * 0.35D;
        double pz = player.getZ() + Math.sin(angle) * 0.42D;
        level.addParticle(chosen, px, py, pz, 0.0D, 0.025D, 0.0D);
    }

    private static ParticleOptions particleForStone(InfinityStoneType type) {
        return switch (type) {
            case POWER   -> ModParticles.POWER_SPARK.get();
            case SPACE   -> ModParticles.SPACE_WARP.get();
            case REALITY -> ModParticles.REALITY_SHARD.get();
            case SOUL    -> ModParticles.SOUL_WISP.get();
            case TIME    -> ModParticles.TIME_RUNE.get();
            case MIND    -> ModParticles.MIND_MOTE.get();
        };
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GauntletRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (renderer == null) {
                    renderer = new GauntletRenderer();
                }
                return renderer;
            }
        });
    }
}
