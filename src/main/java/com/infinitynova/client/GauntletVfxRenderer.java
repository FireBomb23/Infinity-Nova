package com.infinitynova.client;

import com.infinitynova.InfinityNova;
import com.infinitynova.config.ClientConfig;
import com.infinitynova.network.StoneVfxPacket;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Renders 3D additive world geometry (shockwave rings, portals, Doctor Strange time mandalas,
 * soul drain beams, Aether cubes, psychic waves, Snap horizon wave) plus camera shake & screen flashes.
 */
@EventBusSubscriber(modid = InfinityNova.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class GauntletVfxRenderer {

    private static final class ActiveVfx {
        final int type;
        final double x1, y1, z1;
        final double x2, y2, z2;
        final float intensity;
        final int maxAge;
        int age = 0;

        ActiveVfx(StoneVfxPacket p, int maxAge) {
            this.type = p.vfxType();
            this.x1 = p.x1(); this.y1 = p.y1(); this.z1 = p.z1();
            this.x2 = p.x2(); this.y2 = p.y2(); this.z2 = p.z2();
            this.intensity = p.intensity();
            this.maxAge = maxAge;
        }
    }

    private static final List<ActiveVfx> EFFECTS = new ArrayList<>();

    // Screen flash & camera shake state
    private static int flashColor = 0;
    private static float flashAlpha = 0.0f;
    private static float shakeStrength = 0.0f;

    public static void clearAll() {
        synchronized (EFFECTS) {
            EFFECTS.clear();
        }
        flashAlpha = 0.0f;
        shakeStrength = 0.0f;
    }

    public static void spawnEffect(StoneVfxPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        int duration = switch (packet.vfxType()) {
            case StoneVfxPacket.TYPE_POWER_SHOCKWAVE -> 16;
            case StoneVfxPacket.TYPE_SPACE_PORTAL    -> 22;
            case StoneVfxPacket.TYPE_REALITY_SHATTER -> 18;
            case StoneVfxPacket.TYPE_REALITY_DODGE   -> 12;
            case StoneVfxPacket.TYPE_SOUL_DRAIN_BEAM -> 6;
            case StoneVfxPacket.TYPE_TIME_MANDALA    -> 30;
            case StoneVfxPacket.TYPE_TIME_LOCK_RING  -> 14;
            case StoneVfxPacket.TYPE_MIND_DOME        -> 24;
            case StoneVfxPacket.TYPE_SNAP_WAVE        -> 45;
            case StoneVfxPacket.TYPE_POWER_SEISMIC    -> 16;
            case StoneVfxPacket.TYPE_POWER_OVERDRIVE  -> 18;
            case StoneVfxPacket.TYPE_SPACE_SINGULARITY-> 14;
            case StoneVfxPacket.TYPE_SPACE_PHASE      -> 14;
            case StoneVfxPacket.TYPE_REALITY_MATTER   -> 18;
            case StoneVfxPacket.TYPE_REALITY_MIRAGE   -> 22;
            case StoneVfxPacket.TYPE_SOUL_ASTRAL      -> 14;
            case StoneVfxPacket.TYPE_SOUL_AWAKEN      -> 22;
            case StoneVfxPacket.TYPE_TIME_REWIND      -> 22;
            case StoneVfxPacket.TYPE_TIME_ACCEL       -> 20;
            case StoneVfxPacket.TYPE_MIND_BEAM        -> 12;
            case StoneVfxPacket.TYPE_MIND_TELEKINESIS -> 8;
            default -> 20;
        };

        synchronized (EFFECTS) {
            EFFECTS.add(new ActiveVfx(packet, duration));
        }

        if (mc.player == null) return;
        double d1 = Math.sqrt(mc.player.distanceToSqr(packet.x1(), packet.y1(), packet.z1()));
        double dist = d1;
        if (packet.x2() != 0.0 || packet.y2() != 0.0 || packet.z2() != 0.0) {
            double d2 = Math.sqrt(mc.player.distanceToSqr(packet.x2(), packet.y2(), packet.z2()));
            dist = Math.min(d1, d2);
        }

        float factor;
        if (packet.vfxType() == StoneVfxPacket.TYPE_SNAP_WAVE) {
            if (dist > 160.0) return;
            factor = Math.max(0.25f, 1.0f - (float) (dist / 160.0));
        } else {
            if (dist > 32.0) return;
            factor = (float) (1.0 - dist / 32.0);
        }

        // Trigger distance-attenuated screen flash / camera shake
        switch (packet.vfxType()) {
            case StoneVfxPacket.TYPE_POWER_SHOCKWAVE -> {
                shakeStrength = Math.max(shakeStrength, 2.2f * factor);
                triggerFlash(0xAA33FF, 0.22f * factor);
            }
            case StoneVfxPacket.TYPE_POWER_SEISMIC -> {
                shakeStrength = Math.max(shakeStrength, 2.8f * factor);
                triggerFlash(0xB833FF, 0.26f * factor);
            }
            case StoneVfxPacket.TYPE_POWER_OVERDRIVE -> {
                shakeStrength = Math.max(shakeStrength, 1.4f * factor);
                triggerFlash(0xB833FF, 0.18f * factor);
            }
            case StoneVfxPacket.TYPE_SPACE_PORTAL, StoneVfxPacket.TYPE_SPACE_PHASE ->
                    triggerFlash(0x00CCFF, 0.24f * factor);
            case StoneVfxPacket.TYPE_REALITY_DODGE, StoneVfxPacket.TYPE_REALITY_MIRAGE ->
                    triggerFlash(0xFF1A2A, 0.26f * factor);
            case StoneVfxPacket.TYPE_SOUL_ASTRAL -> {
                shakeStrength = Math.max(shakeStrength, 1.5f * factor);
                triggerFlash(0xFF9922, 0.18f * factor);
            }
            case StoneVfxPacket.TYPE_SOUL_AWAKEN -> triggerFlash(0xFFCC44, 0.20f * factor);
            case StoneVfxPacket.TYPE_TIME_MANDALA, StoneVfxPacket.TYPE_TIME_REWIND, StoneVfxPacket.TYPE_TIME_ACCEL ->
                    triggerFlash(0x10EE66, 0.18f * factor);
            case StoneVfxPacket.TYPE_MIND_DOME, StoneVfxPacket.TYPE_MIND_BEAM ->
                    triggerFlash(0xFFDD22, 0.18f * factor);
            case StoneVfxPacket.TYPE_SNAP_WAVE -> {
                shakeStrength = Math.max(shakeStrength, 5.5f * factor);
                triggerFlash(0xFFF6C2, 0.85f * factor);
            }
            default -> {}
        }
    }

    private static void triggerFlash(int rgb, float alpha) {
        flashColor = rgb;
        flashAlpha = Math.max(flashAlpha, alpha);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (flashAlpha > 0.0f) {
            flashAlpha = Math.max(0.0f, flashAlpha - 0.045f);
        }
        if (shakeStrength > 0.0f) {
            shakeStrength = Math.max(0.0f, shakeStrength * 0.82f - 0.05f);
        }

        synchronized (EFFECTS) {
            Iterator<ActiveVfx> it = EFFECTS.iterator();
            while (it.hasNext()) {
                ActiveVfx fx = it.next();
                fx.age++;
                if (fx.age >= fx.maxAge) {
                    it.remove();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!ClientConfig.INSTANCE.enableCameraShake.get() || shakeStrength <= 0.01f) return;
        float mult = ClientConfig.INSTANCE.cameraShakeIntensity.get().floatValue();
        if (mult <= 0.0f) return;
        float t = (float) (System.nanoTime() * 1e-9 * 55.0);
        float s = shakeStrength * mult;
        event.setYaw(event.getYaw() + (float) Math.sin(t * 1.7) * s * 0.45f);
        event.setPitch(event.getPitch() + (float) Math.cos(t * 2.3) * s * 0.45f);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 3.1) * s * 0.35f);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (!ClientConfig.INSTANCE.enableScreenFlash.get() || flashAlpha <= 0.01f) return;
        GuiGraphics graphics = event.getGuiGraphics();
        int alphaInt = Math.min(255, Math.max(0, (int) (flashAlpha * 255.0f)));
        int argb = (alphaInt << 24) | (flashColor & 0xFFFFFF);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), argb);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!ClientConfig.INSTANCE.enableWorldVfx.get()) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        List<ActiveVfx> snapshot;
        synchronized (EFFECTS) {
            if (EFFECTS.isEmpty()) return;
            snapshot = new ArrayList<>(EFFECTS);
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bb = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        boolean hasVerts = false;
        for (ActiveVfx fx : snapshot) {
            float progress = Math.min(1.0f, (fx.age + partial) / Math.max(1, fx.maxAge));
            float fade = 1.0f - progress;

            // Camera-relative double precision prevents float vertex jitter at high world coordinates
            double x1 = fx.x1 - cam.x;
            double y1 = fx.y1 - cam.y;
            double z1 = fx.z1 - cam.z;
            double x2 = fx.x2 - cam.x;
            double y2 = fx.y2 - cam.y;
            double z2 = fx.z2 - cam.z;

            switch (fx.type) {
                case StoneVfxPacket.TYPE_POWER_SHOCKWAVE -> {
                    float radius = 1.5f + progress * Math.max(14.0f, fx.intensity);
                    int alpha = (int) (220 * fade);
                    drawFlatRing(bb, poseStack, x1, y1 + 0.15, z1, radius, radius + 1.2f, 32, 180, 40, 255, alpha);
                    drawCylinderWall(bb, poseStack, x1, y1, z1, radius, 1.8f * fade, 24, 215, 110, 255, (int) (alpha * 0.65f));
                }
                case StoneVfxPacket.TYPE_SPACE_PORTAL -> {
                    float open = (float) Math.sin(progress * Math.PI);
                    float r = 1.1f * open * Math.max(1.0f, fx.intensity);
                    float spin = progress * 6.28318f * 1.5f;
                    int alpha = (int) (235 * Math.min(1.0f, open * 1.5f));
                    drawVerticalRing(bb, poseStack, x1, y1 + 1.1, z1, r, r + 0.25f, spin, 20, 220, 255, alpha);
                    drawVerticalRing(bb, poseStack, x1, y1 + 1.1, z1, r * 0.65f, r * 0.78f, -spin * 1.4f, 120, 245, 255, alpha);
                    drawVerticalRing(bb, poseStack, x2, y2 + 1.1, z2, r, r + 0.25f, -spin, 20, 220, 255, alpha);
                }
                case StoneVfxPacket.TYPE_REALITY_SHATTER -> {
                    float spread = (1.0f - progress) * 1.6f;
                    int alpha = (int) (220 * fade);
                    for (int k = 0; k < 6; k++) {
                        double ang = progress * 5.0 + k * (Math.PI * 2.0 / 6.0);
                        double ox = x1 + Math.cos(ang) * spread;
                        double oy = y1 + 0.6 + Math.sin(ang * 2.0) * 0.45;
                        double oz = z1 + Math.sin(ang) * spread;
                        drawSpinningCube(bb, poseStack, ox, oy, oz, 0.22f * fade + 0.08f, (float) ang * 2.0f, 255, 45, 55, alpha);
                    }
                }
                case StoneVfxPacket.TYPE_REALITY_DODGE -> {
                    float r = 0.8f + progress * 2.0f;
                    int alpha = (int) (210 * fade);
                    drawFlatRing(bb, poseStack, x1, y1 + 1.0, z1, r, r + 0.35f, 20, 255, 30, 50, alpha);
                }
                case StoneVfxPacket.TYPE_SOUL_DRAIN_BEAM -> {
                    float thickness = 0.06f + Math.min(0.28f, fx.intensity * 0.004f);
                    int alpha = (int) (230 * (0.4f + 0.6f * fade));
                    drawEnergyBeam(bb, poseStack, x1, y1, z1, x2, y2, z2, thickness, 255, 145, 20, alpha);
                    drawEnergyBeam(bb, poseStack, x1, y1, z1, x2, y2, z2, thickness * 0.45f, 255, 235, 170, alpha);
                }
                case StoneVfxPacket.TYPE_TIME_MANDALA -> {
                    float open = (float) Math.sin(Math.min(1.0f, progress * 1.15f) * Math.PI);
                    float r = 2.8f + open * 1.4f;
                    float spin = progress * 4.5f;
                    int alpha = (int) (225 * fade);
                    // Nested Doctor Strange geometric rings + squares!
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.12, z1, r, 0.16f, 24, spin, 30, 255, 110, alpha);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.14, z1, r * 0.86f, 0.12f, 4, -spin * 1.3f, 140, 255, 180, alpha);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.14, z1, r * 0.86f, 0.12f, 4, -spin * 1.3f + 0.7854f, 140, 255, 180, alpha);
                }
                case StoneVfxPacket.TYPE_TIME_LOCK_RING -> {
                    float r = Math.max(0.75f, fx.intensity);
                    float spin = progress * 3.14f;
                    int alpha = (int) (200 * fade);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.1, z1, r, 0.12f, 4, spin, 25, 245, 110, alpha);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.1, z1, r, 0.12f, 4, spin + 0.7854f, 25, 245, 110, alpha);
                }
                case StoneVfxPacket.TYPE_MIND_DOME -> {
                    float r = 1.5f + progress * 22.0f;
                    int alpha = (int) (190 * fade);
                    drawFlatRing(bb, poseStack, x1, y1 + 0.25, z1, r, r + 0.9f, 32, 255, 225, 30, alpha);
                    drawFlatRing(bb, poseStack, x1, y1 + 1.4, z1, r * 0.75f, r * 0.75f + 0.5f, 28, 255, 245, 140, (int) (alpha * 0.7f));
                }
                case StoneVfxPacket.TYPE_SNAP_WAVE -> {
                    float radius = 2.0f + progress * Math.max(65.0f, fx.intensity);
                    int alpha = (int) (245 * fade);
                    drawFlatRing(bb, poseStack, x1, y1 + 0.25, z1, radius, radius + 3.2f, 48, 255, 220, 80, alpha);
                    drawCylinderWall(bb, poseStack, x1, y1, z1, radius, 4.5f * fade, 40, 255, 245, 190, (int) (alpha * 0.75f));
                }
                case StoneVfxPacket.TYPE_POWER_SEISMIC -> {
                    int alpha = (int) (235 * fade);
                    drawEnergyBeam(bb, poseStack, x1, y1, z1, x2, y2, z2, 0.24f * fade + 0.06f, 185, 45, 255, alpha);
                    drawEnergyBeam(bb, poseStack, x1, y1, z1, x2, y2, z2, 0.10f * fade + 0.03f, 240, 175, 255, alpha);
                    float r = 1.0f + progress * Math.max(4.5f, fx.intensity);
                    drawFlatRing(bb, poseStack, x2, y2 + 0.1, z2, r, r + 0.8f, 24, 195, 65, 255, alpha);
                }
                case StoneVfxPacket.TYPE_POWER_OVERDRIVE -> {
                    float r = 1.0f + progress * 3.5f;
                    int alpha = (int) (215 * fade);
                    drawFlatRing(bb, poseStack, x1, y1 + 0.2, z1, r, r + 0.45f, 24, 185, 45, 255, alpha);
                    drawCylinderWall(bb, poseStack, x1, y1, z1, r * 0.85f, 2.2f * fade, 20, 220, 120, 255, (int) (alpha * 0.7f));
                }
                case StoneVfxPacket.TYPE_SPACE_SINGULARITY -> {
                    float shrink = (1.0f - progress) * Math.max(4.5f, fx.intensity);
                    float spin = progress * 8.0f;
                    int alpha = (int) (220 * (0.4f + 0.6f * fade));
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.15, z1, Math.max(0.4f, shrink), 0.35f, 18, spin, 20, 195, 255, alpha);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.35, z1, Math.max(0.25f, shrink * 0.6f), 0.28f, 6, -spin * 1.6f, 120, 80, 255, alpha);
                    drawSpinningCube(bb, poseStack, x1, y1 + 0.8, z1, 0.45f, spin, 90, 220, 255, alpha);
                }
                case StoneVfxPacket.TYPE_SPACE_PHASE -> {
                    int alpha = (int) (225 * fade);
                    drawEnergyBeam(bb, poseStack, x1, y1 + 0.9, z1, x2, y2 + 0.9, z2, 0.28f * fade, 30, 210, 255, alpha);
                    drawVerticalRing(bb, poseStack, x2, y2 + 1.0, z2, 0.7f * fade + 0.3f, 1.1f * fade + 0.4f, progress * 6.0f, 100, 240, 255, alpha);
                }
                case StoneVfxPacket.TYPE_REALITY_MATTER -> {
                    int alpha = (int) (210 * fade);
                    float r = 1.2f + progress * 2.8f;
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.55, z1, r, 0.28f, 4, progress * 3.14f, 255, 36, 56, alpha);
                    for (int k = 0; k < 4; k++) {
                        double a = progress * 4.5 + k * (Math.PI * 0.5);
                        drawSpinningCube(bb, poseStack, x1 + Math.cos(a) * r, y1 + 0.6, z1 + Math.sin(a) * r,
                                0.22f * fade + 0.06f, (float) a * 2.0f, 255, 55, 70, alpha);
                    }
                }
                case StoneVfxPacket.TYPE_REALITY_MIRAGE -> {
                    int alpha = (int) (225 * fade);
                    drawCylinderWall(bb, poseStack, x1, y1, z1, 0.9f, 2.0f * (1.0f - progress * 0.4f), 16, 255, 36, 56, alpha);
                    drawSpinningCube(bb, poseStack, x1, y1 + 1.1, z1, 0.35f * fade, progress * 7.0f, 255, 95, 110, alpha);
                }
                case StoneVfxPacket.TYPE_SOUL_ASTRAL -> {
                    float r = 0.6f + progress * 2.6f;
                    int alpha = (int) (235 * fade);
                    drawVerticalRing(bb, poseStack, x1, y1 + 1.0, z1, r, r + 0.3f, progress * 5.0f, 255, 155, 30, alpha);
                    drawFlatRing(bb, poseStack, x1, y1 + 0.2, z1, r * 0.8f, r + 0.3f, 20, 255, 215, 110, alpha);
                }
                case StoneVfxPacket.TYPE_SOUL_AWAKEN -> {
                    float r = 1.5f + progress * 13.5f;
                    int alpha = (int) (210 * fade);
                    drawFlatRing(bb, poseStack, x1, y1 + 0.2, z1, r, r + 0.7f, 32, 255, 195, 65, alpha);
                    drawCylinderWall(bb, poseStack, x1, y1, z1, 1.3f, 3.2f * fade, 24, 255, 235, 140, alpha);
                }
                case StoneVfxPacket.TYPE_TIME_REWIND -> {
                    float spin = -progress * 9.0f;
                    int alpha = (int) (225 * fade);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.2, z1, 1.8f, 0.16f, 20, spin, 20, 238, 102, alpha);
                    drawFlatPolygon(bb, poseStack, x2, y2 + 0.2, z2, 2.2f * fade + 0.4f, 0.16f, 4, spin * 1.5f, 120, 255, 175, alpha);
                    drawEnergyBeam(bb, poseStack, x1, y1 + 0.8, z1, x2, y2 + 0.8, z2, 0.12f * fade, 40, 245, 120, alpha);
                }
                case StoneVfxPacket.TYPE_TIME_ACCEL -> {
                    float r = 1.4f + progress * 9.0f;
                    float spin = progress * 10.0f;
                    int alpha = (int) (210 * fade);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.18, z1, r, 0.22f, 12, spin, 20, 238, 102, alpha);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.22, z1, r * 0.65f, 0.18f, 4, -spin * 1.4f, 150, 255, 180, alpha);
                }
                case StoneVfxPacket.TYPE_MIND_BEAM -> {
                    int alpha = (int) (240 * fade);
                    drawEnergyBeam(bb, poseStack, x1, y1, z1, x2, y2, z2, 0.18f * fade + 0.04f, 255, 220, 34, alpha);
                    drawEnergyBeam(bb, poseStack, x1, y1, z1, x2, y2, z2, 0.07f * fade + 0.02f, 255, 250, 190, alpha);
                    drawVerticalRing(bb, poseStack, x2, y2, z2, 0.4f + progress * 1.6f, 0.6f + progress * 1.8f, progress * 6.0f, 255, 225, 40, alpha);
                }
                case StoneVfxPacket.TYPE_MIND_TELEKINESIS -> {
                    int alpha = (int) (220 * (0.4f + 0.6f * fade));
                    float r = Math.max(0.75f, fx.intensity);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 0.1, z1, r, 0.14f, 6, progress * 5.0f, 255, 221, 34, alpha);
                    drawFlatPolygon(bb, poseStack, x1, y1 + 1.5, z1, r * 0.8f, 0.12f, 6, -progress * 5.0f, 255, 245, 130, alpha);
                }
                default -> {
                    continue;
                }
            }
            hasVerts = true;
        }

        if (hasVerts) {
            MeshData mesh = bb.build();
            if (mesh != null) {
                BufferUploader.drawWithShader(mesh);
            }
        }

        poseStack.popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void drawFlatRing(
            BufferBuilder bb, PoseStack ps,
            double cx, double cy, double cz,
            float innerR, float outerR, int segs,
            int r, int g, int b, int a
    ) {
        drawFlatPolygon(bb, ps, cx, cy, cz, innerR, outerR - innerR, segs, 0.0f, r, g, b, a);
    }

    private static void drawFlatPolygon(
            BufferBuilder bb, PoseStack ps,
            double cx, double cy, double cz,
            float innerR, float thickness, int segs, float angleOffset,
            int r, int g, int b, int a
    ) {
        Matrix4f mat = ps.last().pose();
        float outerR = innerR + thickness;
        for (int i = 0; i < segs; i++) {
            double a0 = angleOffset + (Math.PI * 2.0 * i) / segs;
            double a1 = angleOffset + (Math.PI * 2.0 * (i + 1)) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            float y = (float) cy;
            bb.addVertex(mat, (float) cx + c0 * innerR, y, (float) cz + s0 * innerR).setColor(r, g, b, a);
            bb.addVertex(mat, (float) cx + c0 * outerR, y, (float) cz + s0 * outerR).setColor(r, g, b, a);
            bb.addVertex(mat, (float) cx + c1 * outerR, y, (float) cz + s1 * outerR).setColor(r, g, b, a);
            bb.addVertex(mat, (float) cx + c1 * innerR, y, (float) cz + s1 * innerR).setColor(r, g, b, a);
        }
    }

    private static void drawCylinderWall(
            BufferBuilder bb, PoseStack ps,
            double cx, double cy, double cz,
            float radius, float height, int segs,
            int r, int g, int b, int a
    ) {
        Matrix4f mat = ps.last().pose();
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float x0 = (float) cx + (float) Math.cos(a0) * radius;
            float z0 = (float) cz + (float) Math.sin(a0) * radius;
            float x1 = (float) cx + (float) Math.cos(a1) * radius;
            float z1 = (float) cz + (float) Math.sin(a1) * radius;
            float y0 = (float) cy;
            float y1 = y0 + height;

            bb.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
            bb.addVertex(mat, x1, y0, z1).setColor(r, g, b, a);
            bb.addVertex(mat, x1, y1, z1).setColor(r, g, b, 0);
            bb.addVertex(mat, x0, y1, z0).setColor(r, g, b, 0);
        }
    }

    private static void drawVerticalRing(
            BufferBuilder bb, PoseStack ps,
            double cx, double cy, double cz,
            float innerR, float outerR, float spin,
            int r, int g, int b, int a
    ) {
        ps.pushPose();
        ps.translate(cx, cy, cz);
        Minecraft mc = Minecraft.getInstance();
        Quaternionf camRot = mc.gameRenderer.getMainCamera().rotation();
        ps.mulPose(camRot);
        Matrix4f mat = ps.last().pose();

        int segs = 16;
        for (int i = 0; i < segs; i++) {
            double a0 = spin + (Math.PI * 2.0 * i) / segs;
            double a1 = spin + (Math.PI * 2.0 * (i + 1)) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            bb.addVertex(mat, c0 * innerR, s0 * innerR, 0).setColor(r, g, b, a);
            bb.addVertex(mat, c0 * outerR, s0 * outerR, 0).setColor(r, g, b, a);
            bb.addVertex(mat, c1 * outerR, s1 * outerR, 0).setColor(r, g, b, a);
            bb.addVertex(mat, c1 * innerR, s1 * innerR, 0).setColor(r, g, b, a);
        }
        ps.popPose();
    }

    private static void drawSpinningCube(
            BufferBuilder bb, PoseStack ps,
            double cx, double cy, double cz,
            float half, float rot,
            int r, int g, int b, int a
    ) {
        ps.pushPose();
        ps.translate(cx, cy, cz);
        ps.mulPose(new Quaternionf().rotateYXZ(rot, rot * 0.7f, 0));
        Matrix4f mat = ps.last().pose();
        float h = half;

        // 6 faces of small Aether crystal cube
        bb.addVertex(mat, -h, -h,  h).setColor(r, g, b, a); bb.addVertex(mat,  h, -h,  h).setColor(r, g, b, a);
        bb.addVertex(mat,  h,  h,  h).setColor(r, g, b, a); bb.addVertex(mat, -h,  h,  h).setColor(r, g, b, a);

        bb.addVertex(mat,  h, -h, -h).setColor(r, g, b, a); bb.addVertex(mat, -h, -h, -h).setColor(r, g, b, a);
        bb.addVertex(mat, -h,  h, -h).setColor(r, g, b, a); bb.addVertex(mat,  h,  h, -h).setColor(r, g, b, a);

        bb.addVertex(mat, -h,  h,  h).setColor(r, g, b, a); bb.addVertex(mat,  h,  h,  h).setColor(r, g, b, a);
        bb.addVertex(mat,  h,  h, -h).setColor(r, g, b, a); bb.addVertex(mat, -h,  h, -h).setColor(r, g, b, a);

        bb.addVertex(mat, -h, -h, -h).setColor(r, g, b, a); bb.addVertex(mat,  h, -h, -h).setColor(r, g, b, a);
        bb.addVertex(mat,  h, -h,  h).setColor(r, g, b, a); bb.addVertex(mat, -h, -h,  h).setColor(r, g, b, a);

        bb.addVertex(mat,  h, -h,  h).setColor(r, g, b, a); bb.addVertex(mat,  h, -h, -h).setColor(r, g, b, a);
        bb.addVertex(mat,  h,  h, -h).setColor(r, g, b, a); bb.addVertex(mat,  h,  h,  h).setColor(r, g, b, a);

        bb.addVertex(mat, -h, -h, -h).setColor(r, g, b, a); bb.addVertex(mat, -h, -h,  h).setColor(r, g, b, a);
        bb.addVertex(mat, -h,  h,  h).setColor(r, g, b, a); bb.addVertex(mat, -h,  h, -h).setColor(r, g, b, a);

        ps.popPose();
    }

    private static void drawEnergyBeam(
            BufferBuilder bb, PoseStack ps,
            double x1, double y1, double z1,
            double x2, double y2, double z2,
            float w,
            int r, int g, int b, int a
    ) {
        Matrix4f mat = ps.last().pose();
        Vec3 dir = new Vec3(x2 - x1, y2 - y1, z2 - z1);
        double len = dir.length();
        if (len < 0.05) return;

        Vec3 norm = dir.normalize();
        Vec3 ref = Math.abs(norm.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = norm.cross(ref).normalize().scale(w);
        Vec3 up = norm.cross(right).normalize().scale(w);

        // Two crossed quads forming an omnidirectional 3D glowing beam
        bb.addVertex(mat, (float)(x1 - right.x), (float)(y1 - right.y), (float)(z1 - right.z)).setColor(r, g, b, a);
        bb.addVertex(mat, (float)(x1 + right.x), (float)(y1 + right.y), (float)(z1 + right.z)).setColor(r, g, b, a);
        bb.addVertex(mat, (float)(x2 + right.x), (float)(y2 + right.y), (float)(z2 + right.z)).setColor(r, g, b, a);
        bb.addVertex(mat, (float)(x2 - right.x), (float)(y2 - right.y), (float)(z2 - right.z)).setColor(r, g, b, a);

        bb.addVertex(mat, (float)(x1 - up.x), (float)(y1 - up.y), (float)(z1 - up.z)).setColor(r, g, b, a);
        bb.addVertex(mat, (float)(x1 + up.x), (float)(y1 + up.y), (float)(z1 + up.z)).setColor(r, g, b, a);
        bb.addVertex(mat, (float)(x2 + up.x), (float)(y2 + up.y), (float)(z2 + up.z)).setColor(r, g, b, a);
        bb.addVertex(mat, (float)(x2 - up.x), (float)(y2 - up.y), (float)(z2 - up.z)).setColor(r, g, b, a);
    }
}
