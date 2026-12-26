package com.motorworks.client;

import com.motorworks.mc.Net;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

/** The client's half of {@link com.motorworks.mc.Net}. */
@Environment(EnvType.CLIENT)
public final class NetClient {
    private NetClient() {
    }

    public interface Handler {
        void got(MinecraftClient client, PacketByteBuf buf);
    }

    public static void onClient(Identifier id, Handler handler) {
        ClientPlayNetworking.registerGlobalReceiver(Net.outgoing(id), (raw, ctx) -> handler.got(ctx.client(), raw.open()));
    }

    public static void toServer(Identifier id, PacketByteBuf buf) {
        ClientPlayNetworking.send(Net.pack(id, buf));
    }
}
