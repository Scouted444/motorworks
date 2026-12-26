package com.motorworks;

import com.motorworks.mc.Ids;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.block.Block;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What the tyres are standing on. Blocks are sorted by the tags in data/motorworks/tags/blocks/surface/*.json (which
 * list other mods' roads and soils too, and which data packs can add to). Anything not listed is judged by the sound it
 * makes underfoot, so blocks from any mod behave sensibly: what crunches like gravel drives like gravel.
 */
public enum Surface {
    //      grip   drag    rough  dusty
    ROAD(1.10, 0.0000, 0.00, false),
    HARD(1.00, 0.0003, 0.12, false),
    PACKED(0.90, 0.0012, 0.25, true),
    DIRT(0.80, 0.0034, 0.40, true),
    GRAVEL(0.72, 0.0050, 0.60, true),
    SAND(0.62, 0.0170, 0.30, true),
    SNOW(0.42, 0.0075, 0.15, true),
    MUD(0.50, 0.0240, 0.40, true),
    ICE(0.16, 0.0000, 0.00, false);

    /** Sideways and stopping grip (1 = dry tarmac), rolling drag per tick, how much it shakes the car. */
    public final double grip, drag, rough;
    /** Kicks up dust and bits of itself rather than tyre smoke. */
    public final boolean loose;
    private final TagKey<Block> tag;

    Surface(double grip, double drag, double rough, boolean loose) {
        this.grip = grip;
        this.drag = drag;
        this.rough = rough;
        this.loose = loose;
        this.tag = TagKey.of(RegistryKeys.BLOCK, Ids.of("motorworks", "surface/" + name().toLowerCase(java.util.Locale.ROOT)));
    }

    public String label() {
        return switch (this) {
            case ROAD -> "Road";
            case HARD -> "Hard ground";
            case PACKED -> "Packed earth";
            case DIRT -> "Grass and dirt";
            case GRAVEL -> "Gravel";
            case SAND -> "Sand";
            case SNOW -> "Snow";
            case MUD -> "Mud";
            case ICE -> "Ice";
        };
    }

    public static Surface of(BlockState state) {
        for (Surface s : values()) {
            if (state.isIn(s.tag)) {
                return s;
            }
        }
        float slip = state.getBlock().getSlipperiness();
        if (slip > 0.9f) {
            return ICE;
        }
        BlockSoundGroup g = state.getSoundGroup();
        if (g == BlockSoundGroup.GRASS || g == BlockSoundGroup.ROOTED_DIRT || g == BlockSoundGroup.MOSS_BLOCK || g == BlockSoundGroup.NYLIUM
                || g == BlockSoundGroup.WART_BLOCK || g == BlockSoundGroup.CROP || g == BlockSoundGroup.AZALEA_LEAVES) {
            return DIRT;
        }
        if (g == BlockSoundGroup.GRAVEL || g == BlockSoundGroup.SUSPICIOUS_GRAVEL) {
            return GRAVEL;
        }
        if (g == BlockSoundGroup.SAND || g == BlockSoundGroup.SUSPICIOUS_SAND) {
            return SAND;
        }
        if (g == BlockSoundGroup.SNOW || g == BlockSoundGroup.POWDER_SNOW) {
            return SNOW;
        }
        if (g == BlockSoundGroup.MUD || g == BlockSoundGroup.MUDDY_MANGROVE_ROOTS || g == BlockSoundGroup.SOUL_SAND || g == BlockSoundGroup.SOUL_SOIL
                || g == BlockSoundGroup.HONEY || g == BlockSoundGroup.SLIME) {
            return MUD;
        }
        return HARD;
    }

    /** The block a wheel at this spot is resting on (a dusting of snow or a carpet counts), or null in the air. */
    public static BlockState under(World world, double x, double y, double z) {
        BlockPos.Mutable p = new BlockPos.Mutable();
        p.set(x, y + 0.02, z);
        BlockState at = world.getBlockState(p);
        if (at.isOf(Blocks.SNOW) || at.isOf(Blocks.MUD) || at.isIn(ROAD.tag) || at.isIn(SNOW.tag)) {
            return at;
        }
        p.set(x, y - 0.2, z);
        BlockState below = world.getBlockState(p);
        if (!below.isAir()) {
            return below;
        }
        p.set(x, y - 1.1, z);
        below = world.getBlockState(p);
        return below.isAir() ? null : below;
    }

    /** Grip for a car that's this good off-road (0 = low sports car .. 1 = off-roader), wet or dry. */
    public double gripFor(double offroad, boolean wet) {
        double g = this == ICE ? grip : grip + Math.max(0, 0.98 - grip) * 0.6 * offroad;
        return wet ? g * (this == ROAD || this == HARD ? 0.80 : 0.86) : g;
    }

    public double dragFor(double offroad) {
        return drag * (1.0 - 0.7 * offroad);
    }
}
