package com.infinitynova.item;

import com.infinitynova.client.LokiScepterRenderer;
import com.infinitynova.event.ScepterEventHandler;
import com.infinitynova.event.StoneEventHandler;
import com.infinitynova.registry.ModItems;
import com.infinitynova.registry.ModParticles;
import com.infinitynova.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

/**
 * Loki's Scepter — animated 3D Chitauri weapon housing the Mind Stone inside a translucent blue crystal shell.
 * <ul>
 *   <li>Press [R] to arm the Gauntlet-style 3-slot HUD: [LMB] Psychic Beam, [RMB] Mind Control, [F] Psychic Slam</li>
 *   <li>Press [G] anytime while held for Loki's Illusion (backdash + invisibility + aggro wipe)</li>
 *   <li>Melee hit while disarmed deals Chitauri spear damage (+50% crit against Psychically Marked targets)</li>
 *   <li>Hold Shift + Right-click (1.5s) while disarmed to safely shatter the blue shell and extract the Mind Stone</li>
 * </ul>
 */
public class LokiScepterItem extends ColoredItem implements GeoItem {

    private static final int EXTRACT_HOLD_TICKS = 30;

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation EQUIP_ANIM = RawAnimation.begin().thenPlay("equip");
    private static final RawAnimation CAST_ANIM = RawAnimation.begin().thenPlay("cast");
    private static final RawAnimation SWING_ANIM = RawAnimation.begin().thenPlay("attack_swing");
    private static final RawAnimation SLAM_ANIM = RawAnimation.begin().thenPlay("attack_slam");
    private static final RawAnimation MIND_CONTROL_ANIM = RawAnimation.begin().thenPlay("mind_control");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public LokiScepterItem(Properties props, ChatFormatting color) {
        super(props, color);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public static ItemAttributeModifiers createAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 8.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.2, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "scepter_controller", 2, state -> state.setAndContinue(IDLE_ANIM))
                .triggerableAnim("equip", EQUIP_ANIM)
                .triggerableAnim("cast", CAST_ANIM)
                .triggerableAnim("attack_swing", SWING_ANIM)
                .triggerableAnim("attack_slam", SLAM_ANIM)
                .triggerableAnim("mind_control", MIND_CONTROL_ANIM));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private LokiScepterRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new LokiScepterRenderer();
                }
                return this.renderer;
            }
        });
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
        // Safe Mind Stone extraction: must hold Shift + Right-click for 1.5s while disarmed
        if (player.isShiftKeyDown()) {
            player.startUsingItem(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.infinitynova.scepter_extracting")
                        .withStyle(ChatFormatting.AQUA), true);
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
            level.addParticle(elapsed % 4 == 0 ? ModParticles.MIND_MOTE.get() : ModParticles.SPACE_WARP.get(),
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
                serverLevel.sendParticles(ModParticles.SPACE_WARP.get(),
                        player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        32, 0.45, 0.45, 0.45, 0.09);
                serverLevel.sendParticles(ModParticles.MIND_MOTE.get(),
                        player.getX(), player.getEyeY() - 0.2, player.getZ(),
                        36, 0.5, 0.5, 0.5, 0.07);
                serverLevel.playSound(null, player.blockPosition(),
                        SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 0.85f);
                serverLevel.playSound(null, player.blockPosition(),
                        ModSounds.MIND_CAST.get(), SoundSource.PLAYERS, 1.0f, 1.15f);
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.infinitynova.scepter_extracted")
                            .withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return new ItemStack(ModItems.MIND_STONE.get());
        }
        return stack;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel serverLevel && attacker instanceof Player player) {
            long animId = GeoItem.getOrAssignId(stack, serverLevel);
            triggerAnim(player, animId, "scepter_controller", "attack_swing");
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));

            if (ScepterEventHandler.consumePsychicMark(target, serverLevel.getGameTime())) {
                StoneEventHandler.hurtEntity(target, serverLevel.damageSources().indirectMagic(player, player), 6.0f, serverLevel);
                serverLevel.playSound(null, target.blockPosition(),
                        ModSounds.MIND_CAST.get(), SoundSource.PLAYERS, 0.9f, 1.4f);
                serverLevel.sendParticles(ModParticles.MIND_MOTE.get(),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        20, 0.45, 0.45, 0.45, 0.07);
            } else {
                serverLevel.sendParticles(ModParticles.SPACE_WARP.get(),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        10, 0.3, 0.3, 0.3, 0.05);
                serverLevel.sendParticles(ModParticles.MIND_MOTE.get(),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        8, 0.3, 0.3, 0.3, 0.04);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide) return;
        if (entity instanceof Player player && (isSelected || player.getOffhandItem() == stack)) {
            if (level.getGameTime() % 6 == 0) {
                double ox = (level.random.nextDouble() - 0.5) * 0.55;
                double oy = 1.0 + level.random.nextDouble() * 0.5;
                double oz = (level.random.nextDouble() - 0.5) * 0.55;
                level.addParticle(level.random.nextBoolean() ? ModParticles.SPACE_WARP.get() : ModParticles.MIND_MOTE.get(),
                        player.getX() + ox, player.getY() + oy, player.getZ() + oz,
                        0.0, 0.015, 0.0);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.infinitynova.loki_scepter.arm").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.infinitynova.loki_scepter.illusion").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.infinitynova.loki_scepter.extract").withStyle(ChatFormatting.GRAY));
    }
}
