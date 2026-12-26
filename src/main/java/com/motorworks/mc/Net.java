package com.motorworks.mc;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Sending things between the server and its players. The client's half is client.NetClient. */
public final class Net {
    private static final Map<Identifier, CustomPayload.Id<Raw>> OUT = new HashMap<>(), IN = new HashMap<>();

    private Net() {
    }

    public interface Handler {
        void got(MinecraftServer server, ServerPlayerEntity player, PacketByteBuf buf);
    }

    /** Our packets are still plain bytes: this carries them. */
    public record Raw(CustomPayload.Id<Raw> id, byte[] data) implements CustomPayload {
        @Override
        public Id<? extends CustomPayload> getId() {
            return id;
        }

        public PacketByteBuf open() {
            return new PacketByteBuf(Unpooled.wrappedBuffer(data));
        }

        static PacketCodec<RegistryByteBuf, Raw> codec(CustomPayload.Id<Raw> id) {
            return PacketCodec.of((raw, buf) -> buf.writeBytes(raw.data), buf -> {
                byte[] b = new byte[buf.readableBytes()];
                buf.readBytes(b);
                return new Raw(id, b);
            });
        }
    }

    public static PacketByteBuf buf() {
        return new PacketByteBuf(Unpooled.buffer());
    }

    public static Raw pack(Identifier id, PacketByteBuf buf) {
        byte[] b = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), b);
        return new Raw(new CustomPayload.Id<>(id), b);
    }

    /** Everything the server sends has to be announced on both sides, before the client listens for it. */
    public static CustomPayload.Id<Raw> outgoing(Identifier id) {
        return OUT.computeIfAbsent(id, i -> {
            CustomPayload.Id<Raw> n = new CustomPayload.Id<>(i);
            PayloadTypeRegistry.playS2C().register(n, Raw.codec(n));
            return n;
        });
    }

    public static CustomPayload.Id<Raw> incoming(Identifier id) {
        return IN.computeIfAbsent(id, i -> {
            CustomPayload.Id<Raw> n = new CustomPayload.Id<>(i);
            PayloadTypeRegistry.playC2S().register(n, Raw.codec(n));
            return n;
        });
    }

    /** Read everything you need straight away, then do the work in server.execute. */
    public static void onServer(Identifier id, Handler handler) {
        ServerPlayNetworking.registerGlobalReceiver(incoming(id), (raw, ctx) -> handler.got(ctx.player().server, ctx.player(), raw.open()));
    }

    public static void toClient(ServerPlayerEntity player, Identifier id, PacketByteBuf buf) {
        ServerPlayNetworking.send(player, pack(id, buf));
    }
}
