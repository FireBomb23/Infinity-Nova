package com.infinitynova.network;

import com.infinitynova.InfinityNova;
import com.infinitynova.client.ClientPayloadHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> Client packet that spawns 3D world VFX rings, beams, mandalas, portals,
 * and screen/camera feedback for the 6 Infinity Stones and the Snap.
 */
public record StoneVfxPacket(
        int vfxType,
        double x1, double y1, double z1,
        double x2, double y2, double z2,
        float intensity
) implements CustomPacketPayload {

    public static final int TYPE_POWER_SHOCKWAVE = 0;
    public static final int TYPE_SPACE_PORTAL    = 1;
    public static final int TYPE_REALITY_SHATTER = 2;
    public static final int TYPE_REALITY_DODGE   = 3;
    public static final int TYPE_SOUL_DRAIN_BEAM = 4;
    public static final int TYPE_TIME_MANDALA    = 5;
    public static final int TYPE_TIME_LOCK_RING  = 6;
    public static final int TYPE_MIND_DOME        = 7;
    public static final int TYPE_SNAP_WAVE        = 8;
    public static final int TYPE_POWER_SEISMIC    = 9;
    public static final int TYPE_POWER_OVERDRIVE  = 10;
    public static final int TYPE_SPACE_SINGULARITY= 11;
    public static final int TYPE_SPACE_PHASE      = 12;
    public static final int TYPE_REALITY_MATTER   = 13;
    public static final int TYPE_REALITY_MIRAGE   = 14;
    public static final int TYPE_SOUL_ASTRAL      = 15;
    public static final int TYPE_SOUL_AWAKEN      = 16;
    public static final int TYPE_TIME_REWIND      = 17;
    public static final int TYPE_TIME_ACCEL       = 18;
    public static final int TYPE_MIND_BEAM        = 19;
    public static final int TYPE_MIND_TELEKINESIS = 20;

    public static final Type<StoneVfxPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNova.MODID, "stone_vfx"));

    public static final StreamCodec<ByteBuf, StoneVfxPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public StoneVfxPacket decode(ByteBuf buf) {
            return new StoneVfxPacket(
                    buf.readInt(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readFloat()
            );
        }

        @Override
        public void encode(ByteBuf buf, StoneVfxPacket p) {
            buf.writeInt(p.vfxType());
            buf.writeDouble(p.x1());
            buf.writeDouble(p.y1());
            buf.writeDouble(p.z1());
            buf.writeDouble(p.x2());
            buf.writeDouble(p.y2());
            buf.writeDouble(p.z2());
            buf.writeFloat(p.intensity());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StoneVfxPacket packet, IPayloadContext context) {
        if (FMLEnvironment.dist.isClient()) {
            ClientPayloadHandler.handleStoneVfx(packet, context);
        }
    }
}
