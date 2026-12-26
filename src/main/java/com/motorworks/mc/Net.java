package com.motorworks.mc;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.util.HashMap;
import java.util.Map;

/** Sending things between the server and its players. The client's half is client.NetClient. */
public final class Net {
    private static final Map<Identifier, CustomPacketPayload.Type<Raw>> OUT = new HashMap<>(), IN = new HashMap<>();

    private Net() {
    }

    public interface Handler {
        void got(MinecraftServer server, ServerPlayer player, FriendlyByteBuf buf);
    }

    /** Our packets are still plain bytes: this carries them. */
    public record Raw(CustomPacketPayload.Type<Raw> id, byte[] data) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return id;
        }

        public FriendlyByteBuf open() {
            return new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        }

        static StreamCodec<RegistryFriendlyByteBuf, Raw> codec(CustomPacketPayload.Type<Raw> id) {
            return StreamCodec.ofMember((raw, buf) -> buf.writeBytes(raw.data), buf -> {
                byte[] b = new byte[buf.readableBytes()];
                buf.readBytes(b);
                return new Raw(id, b);
            });
        }
    }

    public static FriendlyByteBuf buf() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    public static Raw pack(Identifier id, FriendlyByteBuf buf) {
        byte[] b = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), b);
        return new Raw(new CustomPacketPayload.Type<>(id), b);
    }

    /** Everything the server sends has to be announced on both sides, before the client listens for it. */
    public static CustomPacketPayload.Type<Raw> outgoing(Identifier id) {
        return OUT.computeIfAbsent(id, i -> {
            CustomPacketPayload.Type<Raw> n = new CustomPacketPayload.Type<>(i);
            PayloadTypeRegistry.clientboundPlay().register(n, Raw.codec(n));
            return n;
        });
    }

    public static CustomPacketPayload.Type<Raw> incoming(Identifier id) {
        return IN.computeIfAbsent(id, i -> {
            CustomPacketPayload.Type<Raw> n = new CustomPacketPayload.Type<>(i);
            PayloadTypeRegistry.serverboundPlay().register(n, Raw.codec(n));
            return n;
        });
    }

    /** Read everything you need straight away, then do the work in server.execute. */
    public static void onServer(Identifier id, Handler handler) {
        ServerPlayNetworking.registerGlobalReceiver(incoming(id), (raw, ctx) -> handler.got(ctx.server(), ctx.player(), raw.open()));
    }

    public static void toClient(ServerPlayer player, Identifier id, FriendlyByteBuf buf) {
        ServerPlayNetworking.send(player, pack(id, buf));
    }
}
