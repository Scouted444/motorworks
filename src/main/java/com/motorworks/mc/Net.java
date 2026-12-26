package com.motorworks.mc;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Sending things between the server and its players. The client's half is client.NetClient. */
public final class Net {
    private Net() {
    }

    public interface Handler {
        void got(MinecraftServer server, ServerPlayerEntity player, PacketByteBuf buf);
    }

    public static PacketByteBuf buf() {
        return PacketByteBufs.create();
    }

    /** Read everything you need straight away, then do the work in server.execute. */
    public static void onServer(Identifier id, Handler handler) {
        ServerPlayNetworking.registerGlobalReceiver(id, (server, player, net, buf, sender) -> handler.got(server, player, buf));
    }

    public static void toClient(ServerPlayerEntity player, Identifier id, PacketByteBuf buf) {
        ServerPlayNetworking.send(player, id, buf);
    }
}
