package com.motorworks.client;

import com.motorworks.CarEntity;
import com.motorworks.Motorworks;
import com.ultreon.devices.block.entity.LaptopBlockEntity;
import com.ultreon.devices.core.Laptop;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * Opens the laptop mounted in a police car. The Devices Mod can run a laptop that isn't placed in the world ("world-less"
 * mode); its desktop, installed apps and app data are loaded from the laptop item and saved back to it when you close
 * the lid, so the laptop keeps them when you take it out and place it again.
 */
@Environment(EnvType.CLIENT)
public final class LaptopMount {
    private static Object open;
    private static int carId;

    private LaptopMount() {
    }

    public static boolean available() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("devices");
    }

    public static void open(CarEntity car) {
        MinecraftClient client = MinecraftClient.getInstance();
        ItemStack lap = car.getLaptop();
        if (!available() || lap.isEmpty() || client.player == null || client.world == null
                || !(lap.getItem() instanceof BlockItem item)) {
            return;
        }
        try {
            NbtCompound data = BlockItem.getBlockEntityNbt(lap);
            data = data == null ? new NbtCompound() : data.copy();
            if (!data.contains("system_data")) {
                data.put("system_data", new NbtCompound());
            }
            if (!data.contains("application_data")) {
                data.put("application_data", new NbtCompound());
            }
            data.remove("open");
            // somewhere below the world, so the laptop's own save messages can't touch a real block
            BlockPos pos = new BlockPos(client.player.getBlockX(), client.world.getBottomY() - 64, client.player.getBlockZ());
            open = Devices.open(client, pos, item, data);
            carId = car.getId();
        } catch (Throwable t) {
            open = null;
            client.player.sendMessage(Text.literal("Couldn't open the laptop (" + t.getClass().getSimpleName() + ")"), true);
            Motorworks.LOGGER.warn("Motorworks: couldn't open the mounted laptop", t);
        }
    }

    /** Once the laptop screen closes, sends its desktop and app data to be saved on the mounted laptop. */
    static void tick(MinecraftClient client) {
        if (open == null || Devices.isLaptop(client.currentScreen)) {
            return;
        }
        try {
            NbtCompound data = ((BlockEntity) open).createNbt();
            data.remove("open");
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeVarInt(carId);
            buf.writeNbt(data);
            ClientPlayNetworking.send(Motorworks.LAPTOP_SAVE_PACKET, buf);
        } catch (Throwable t) {
            Motorworks.LOGGER.warn("Motorworks: couldn't save the mounted laptop", t);
        }
        open = null;
    }

    /** Everything that touches Devices Mod classes, in its own class so it's only loaded when that mod is installed. */
    private static final class Devices {
        static Object open(MinecraftClient client, BlockPos pos, BlockItem item, NbtCompound data) {
            LaptopBlockEntity be = new LaptopBlockEntity(pos, item.getBlock().getDefaultState());
            ((BlockEntity) (Object) be).readNbt(data);
            client.setScreen(new Laptop(be, true));
            return be;
        }

        static boolean isLaptop(Object screen) {
            return screen instanceof Laptop;
        }
    }
}
