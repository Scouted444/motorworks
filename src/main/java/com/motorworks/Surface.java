package com.motorworks;

import com.motorworks.mc.Ids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;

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
        this.tag = TagKey.create(Registries.BLOCK, Ids.of("motorworks", "surface/" + name().toLowerCase(java.util.Locale.ROOT)));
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
            if (state.is(s.tag)) {
                return s;
            }
        }
        float slip = state.getBlock().getFriction();
        if (slip > 0.9f) {
            return ICE;
        }
        var g = state.getSounds().orElse(null);
        if (g == BlockSoundSets.GRASS || g == BlockSoundSets.ROOTED_DIRT || g == BlockSoundSets.MOSS || g == BlockSoundSets.NYLIUM
                || g == BlockSoundSets.WART_BLOCK || g == BlockSoundSets.CROP || g == BlockSoundSets.AZALEA_LEAVES) {
            return DIRT;
        }
        if (g == BlockSoundSets.GRAVEL || g == BlockSoundSets.SUSPICIOUS_GRAVEL) {
            return GRAVEL;
        }
        if (g == BlockSoundSets.SAND || g == BlockSoundSets.SUSPICIOUS_SAND) {
            return SAND;
        }
        if (g == BlockSoundSets.SNOW || g == BlockSoundSets.POWDER_SNOW) {
            return SNOW;
        }
        if (g == BlockSoundSets.MUD || g == BlockSoundSets.MUDDY_MANGROVE_ROOTS || g == BlockSoundSets.SOUL_SAND || g == BlockSoundSets.SOUL_SOIL
                || g == BlockSoundSets.HONEY_BLOCK || g == BlockSoundSets.SLIME_BLOCK) {
            return MUD;
        }
        return HARD;
    }

    /** The block a wheel at this spot is resting on (a dusting of snow or a carpet counts), or null in the air. */
    public static BlockState under(Level world, double x, double y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        p.set(x, y + 0.02, z);
        BlockState at = world.getBlockState(p);
        if (at.is(Blocks.SNOW) || at.is(Blocks.MUD) || at.is(ROAD.tag) || at.is(SNOW.tag)) {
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
