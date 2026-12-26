package com.motorworks.client;

import com.motorworks.mc.Ids;
import com.motorworks.CarEntity;
import com.motorworks.CdItem;
import com.motorworks.CdPlayerBlockEntity;
import com.motorworks.PortableCdPlayerItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * All Motorworks music on this client:
 * - the car you're sitting in: its radio station or the CD in its slot (the car decides, so everyone inside hears
 *   the same thing), played inside the car on the Jukebox/Note Blocks volume;
 * - CD Player blocks: positional, like a jukebox.
 * Songs from burned CDs play from your own motorworks_music folder.
 */
@Environment(EnvType.CLIENT)
public final class CarAudio {
    public static final String[] STATIONS = {"13 FM", "Cat Radio", "Blocks 99", "Chirp", "Far Out", "Mall Music", "Mellohi",
            "Stal Jazz", "Strad", "Ward", "Wait Up", "Pigstep", "Otherside", "Relic"};
    private static final SoundEvent[] STATION_SOUNDS = {SoundEvents.MUSIC_DISC_13.value(), SoundEvents.MUSIC_DISC_CAT.value(),
            SoundEvents.MUSIC_DISC_BLOCKS.value(), SoundEvents.MUSIC_DISC_CHIRP.value(), SoundEvents.MUSIC_DISC_FAR.value(), SoundEvents.MUSIC_DISC_MALL.value(),
            SoundEvents.MUSIC_DISC_MELLOHI.value(), SoundEvents.MUSIC_DISC_STAL.value(), SoundEvents.MUSIC_DISC_STRAD.value(), SoundEvents.MUSIC_DISC_WARD.value(),
            SoundEvents.MUSIC_DISC_WAIT.value(), SoundEvents.MUSIC_DISC_PIGSTEP.value(), SoundEvents.MUSIC_DISC_OTHERSIDE.value(), SoundEvents.MUSIC_DISC_RELIC.value()};

    private static String carKey = "";
    private static SoundInstance carSound;
    private static final Map<BlockPos, Object[]> blockSounds = new HashMap<>();   // pos -> {key, instance}

    private CarAudio() {
    }

    /** What a car is playing, for displays. */
    public static String label(CarEntity car) {
        int r = car.getRadio();
        if (r == CarEntity.RADIO_CD) {
            return car.getCd().isEmpty() ? "NO CD" : "CD " + CdItem.slotTitle(car.getCd());
        }
        if (r >= 0 && r < STATIONS.length) {
            return STATIONS[r];
        }
        return car.getCd().isEmpty() ? "RADIO OFF" : "CD READY";
    }

    /** Whether a burned CD's song file exists in this player's music folder (null if the slot isn't a burned CD). */
    public static Boolean fileAvailable(String slot) {
        if (!slot.startsWith("file:")) {
            return null;
        }
        return Files.isRegularFile(FileSoundInstance.musicFolder().resolve(slot.substring(5)));
    }

    private static SoundInstance create(String key, Vec3d pos) {
        boolean positional = pos != null;
        if (key.startsWith("station:")) {
            int i = Integer.parseInt(key.substring(8));
            return inCar(STATION_SOUNDS[i]);
        }
        String slot = key.substring(3);          // "cd:" + slot
        if (slot.startsWith("disc:")) {
            ItemStack stack = CdItem.fromSlot(slot);
            SoundEvent song = song(stack);
            return song == null ? null : positional ? PositionedSoundInstance.record(song, pos) : inCar(song);
        }
        if (slot.startsWith("file:")) {
            Path file = FileSoundInstance.musicFolder().resolve(slot.substring(5));
            if (!Files.isRegularFile(file)) {
                return null;
            }
            return positional ? new FileSoundInstance(file, true, pos.x, pos.y, pos.z) : new FileSoundInstance(file, false, 0, 0, 0);
        }
        return null;
    }

    private static SoundEvent song(ItemStack disc) {
        var world = net.minecraft.client.MinecraftClient.getInstance().world;
        return world == null ? null : net.minecraft.block.jukebox.JukeboxSong.getSongEntryFromStack(world.getRegistryManager(), disc).map(e -> e.value().soundEvent().value()).orElse(null);
    }

    /** Music carried by a player (portable CD player): in your own headphones, or heard from someone else. */
    private static SoundInstance carried(String key, PlayerEntity who, boolean mine) {
        if (mine) {
            return create(key, null);
        }
        String slot = key.substring(3);
        if (slot.startsWith("disc:")) {
            ItemStack stack = CdItem.fromSlot(slot);
            SoundEvent song = song(stack);
            return song == null ? null : new Follow(song, who);
        }
        if (slot.startsWith("file:")) {
            Path file = FileSoundInstance.musicFolder().resolve(slot.substring(5));
            return Files.isRegularFile(file) ? new FileSoundInstance(file, who) : null;
        }
        return null;
    }

    /** A record sound that follows an entity around. */
    private static final class Follow extends MovingSoundInstance {
        private final Entity entity;

        Follow(SoundEvent event, Entity entity) {
            super(event, SoundCategory.RECORDS, SoundInstance.createRandom());
            this.entity = entity;
            this.volume = 1.0f;
            this.attenuationType = AttenuationType.LINEAR;
            tick();
        }

        @Override
        public void tick() {
            if (entity.isRemoved()) {
                setDone();
                return;
            }
            x = entity.getX();
            y = entity.getY() + 1.0;
            z = entity.getZ();
        }
    }

    private static final Map<UUID, Object[]> portable = new HashMap<>();   // player -> {key, instance}

    /** What a player's portable CD player is playing ("" for nothing). Yours plays from anywhere in your inventory. */
    private static String portableKey(PlayerEntity who, boolean mine) {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        if (mine) {
            stacks.addAll(who.getInventory().getMainStacks());
            stacks.add(who.getOffHandStack());
        } else {
            stacks.add(who.getMainHandStack());
            stacks.add(who.getOffHandStack());
        }
        for (ItemStack st : stacks) {
            if (st.getItem() instanceof PortableCdPlayerItem && PortableCdPlayerItem.playing(st)) {
                return "cd:" + PortableCdPlayerItem.slot(st) + "#" + PortableCdPlayerItem.session(st);
            }
        }
        return "";
    }

    private static void tickPortables(MinecraftClient client) {
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        if (client.world != null) {
            for (PlayerEntity who : client.world.getPlayers()) {
                boolean mine = who == client.player;
                String want = portableKey(who, mine);
                seen.add(who.getUuid());
                Object[] cur = portable.get(who.getUuid());
                String have = cur == null ? "" : (String) cur[0];
                if (want.equals(have)) {
                    continue;
                }
                if (cur != null) {
                    client.getSoundManager().stop((SoundInstance) cur[1]);
                    portable.remove(who.getUuid());
                }
                if (!want.isEmpty()) {
                    SoundInstance snd = carried(want.substring(0, want.lastIndexOf('#')), who, mine);
                    if (snd != null) {
                        if (mine) {
                            client.getMusicTracker().stop();
                        }
                        client.getSoundManager().play(snd);
                        portable.put(who.getUuid(), new Object[]{want, snd});
                    } else {
                        portable.put(who.getUuid(), new Object[]{want, NONE});
                    }
                }
            }
        }
        for (Iterator<Map.Entry<UUID, Object[]>> it = portable.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Object[]> e = it.next();
            if (!seen.contains(e.getKey())) {
                client.getSoundManager().stop((SoundInstance) e.getValue()[1]);
                it.remove();
            }
        }
    }

    private static final SoundInstance NONE = new PositionedSoundInstance(Ids.of("minecraft", "ui.button.click"), SoundCategory.RECORDS,
            0f, 1f, SoundInstance.createRandom(), false, 0, SoundInstance.AttenuationType.NONE, 0, 0, 0, true);

    private static SoundInstance inCar(SoundEvent event) {
        return new PositionedSoundInstance(event.id(), SoundCategory.RECORDS, 1.0f, 1.0f, SoundInstance.createRandom(),
                false, 0, SoundInstance.AttenuationType.NONE, 0.0, 0.0, 0.0, true);
    }

    /** Every client tick: keep the car's music in step with the car you're in. */
    static void tick(MinecraftClient client) {
        String want = "";
        if (client.player != null && client.player.getVehicle() instanceof CarEntity car) {
            int r = car.getRadio();
            if (r == CarEntity.RADIO_CD && !car.getCd().isEmpty()) {
                want = "cd:" + car.getCd();
            } else if (r >= 0 && r < STATIONS.length) {
                want = "station:" + r;
            }
        }
        boolean finished = carSound != null && !client.getSoundManager().isPlaying(carSound);
        if (!want.equals(carKey) || (finished && !want.isEmpty())) {
            if (carSound != null) {
                client.getSoundManager().stop(carSound);
            }
            carSound = null;
            carKey = want;
            if (!want.isEmpty()) {
                carSound = create(want, null);
                if (carSound != null) {
                    client.getMusicTracker().stop();
                    client.getSoundManager().play(carSound);
                }
            }
        }
        tickPortables(client);
        // forget CD Players that have gone
        for (Iterator<Map.Entry<BlockPos, Object[]>> it = blockSounds.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Object[]> e = it.next();
            if (client.world == null || !(client.world.getBlockEntity(e.getKey()) instanceof CdPlayerBlockEntity)) {
                client.getSoundManager().stop((SoundInstance) e.getValue()[1]);
                it.remove();
            }
        }
    }

    /** Called from each CD Player's client ticker. */
    static void tickPlayer(CdPlayerBlockEntity be) {
        MinecraftClient client = MinecraftClient.getInstance();
        BlockPos pos = be.getPos().toImmutable();
        String want = be.slot().isEmpty() ? "" : "cd:" + be.slot();
        Object[] cur = blockSounds.get(pos);
        String have = cur == null ? "" : (String) cur[0];
        if (want.equals(have)) {
            return;
        }
        if (cur != null) {
            client.getSoundManager().stop((SoundInstance) cur[1]);
            blockSounds.remove(pos);
        }
        if (!want.isEmpty()) {
            SoundInstance s = create(want, Vec3d.ofCenter(pos));
            if (s != null) {
                client.getSoundManager().play(s);
                blockSounds.put(pos, new Object[]{want, s});
            }
        }
    }

}
