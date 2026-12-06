package com.infinitynova.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Supplier;

/**
 * Shared base class for cosmic Stone receptacles supporting safe Shift + Hold RMB extraction,
 * 3-line Hwei tooltips, ambient held particles, and GeckoLib animation caching.
 */
public abstract class AbstractReceptacleItem extends ColoredItem implements GeoItem {

    protected static final int EXTRACT_HOLD_TICKS = 30;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected AbstractReceptacleItem(Properties props, ChatFormatting color) {
        super(props, color);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    protected abstract String tooltipPrefix();
    protected abstract String messagePrefix();
    protected abstract ChatFormatting extractionMessageColor();
    protected abstract Supplier<? extends Item> extractedStoneSupplier();
    protected abstract ParticleOptions primaryParticle();
    protected abstract ParticleOptions secondaryParticle();
    protected abstract SoundEvent shatterSound();
    protected abstract SoundEvent stoneExtractSound();
    protected abstract int ambientTickInterval();

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return EXTRACT_HOLD_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            player.startUsingItem(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                sp.displayClientMessage(
                        Component.translatable("message.infinitynova." + messagePrefix() + "_extracting")
                                .withStyle(extractionMessageColor()), true);
            }
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!(entity instanceof Player player) || !player.isShiftKeyDown()) {
            entity.stopUsingItem();
            return;
        }
        int elapsed = EXTRACT_HOLD_TICKS - remainingUseDuration;
        if (level.isClientSide && elapsed % 2 == 0) {
            double angle = elapsed * 0.6;
            ParticleOptions p = (elapsed % 4 == 0) ? primaryParticle() : secondaryParticle();
            level.addParticle(p,
                    player.getX() + Math.cos(angle) * 0.55,
                    player.getY() + 1.15,
                    player.getZ() + Math.sin(angle) * 0.55,
                    0.0, 0.04, 0.0);
        } else if (!level.isClientSide && elapsed % 10 == 0) {
            level.playSound(null, player.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 0.9f + elapsed * 0.02f);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player && player.isShiftKeyDown()) {
            if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(primaryParticle(),
                        player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        32, 0.45, 0.45, 0.45, 0.09);
                serverLevel.sendParticles(secondaryParticle(),
                        player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        28, 0.45, 0.45, 0.45, 0.07);
                serverLevel.playSound(null, player.blockPosition(),
                        shatterSound(), SoundSource.PLAYERS, 1.15f, 0.9f);
                serverLevel.playSound(null, player.blockPosition(),
                        stoneExtractSound(), SoundSource.PLAYERS, 1.0f, 1.15f);
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(
                            Component.translatable("message.infinitynova." + messagePrefix() + "_extracted")
                                    .withStyle(extractionMessageColor()), true);
                }
            }
            return new ItemStack(extractedStoneSupplier().get());
        }
        return stack;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide || !(entity instanceof Player player)) return;
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held || player.tickCount % ambientTickInterval() != 0) return;

        double angle = player.tickCount * 0.25D;
        double px = player.getX() + Math.cos(angle) * 0.44D;
        double py = player.getY() + 1.05D + level.random.nextDouble() * 0.35D;
        double pz = player.getZ() + Math.sin(angle) * 0.44D;
        level.addParticle(primaryParticle(), px, py, pz, 0.0D, 0.02D, 0.0D);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        String prefix = "tooltip.infinitynova." + tooltipPrefix();
        tooltip.add(Component.translatable(prefix + ".arm").withStyle(extractionMessageColor()));
        tooltip.add(Component.translatable(prefix + ".special").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(prefix + ".extract").withStyle(ChatFormatting.GRAY));
    }
}
