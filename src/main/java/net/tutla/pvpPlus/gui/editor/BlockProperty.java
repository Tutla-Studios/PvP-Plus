package net.tutla.pvpPlus.gui.editor;

import org.bukkit.Material;

import java.util.Locale;

/** What makes a block useful in a fight. */
enum BlockProperty {
    SLIPPERY, BRITTLE, BOUNCY, SLOWING, CLIMBABLE, HURTS, LIFTS, SOFT_LANDING, FALLS, BLAST_PROOF;

    private static final float OBSIDIAN_LIKE = 600;
    private static final float NORMAL_SLIPPERINESS = 0.6f;

    String messagePath() {
        return "gui.picker.properties." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** Null for ordinary blocks. */
    static BlockProperty of(Material material) {
        if (!material.isBlock()) return null;
        switch (material) {
            case BRITTLE_ICE: return BRITTLE;
            case SLIME_BLOCK: return BOUNCY;
            case COBWEB, HONEY_BLOCK: return SLOWING;
            case LADDER, SCAFFOLDING, VINE, TWISTING_VINES, WEEPING_VINES: return CLIMBABLE;
            case CACTUS, MAGMA_BLOCK, CAMPFIRE, SOUL_CAMPFIRE, WITHER_ROSE, POINTED_DRIPSTONE, SULFUR_SPIKE, ICICLE: return HURTS;
            case SOUL_SAND: return LIFTS;
            case HAY_BLOCK: return SOFT_LANDING;
            default: break;
        }
        if (material.name().endsWith("_BED")) return BOUNCY;
        if (material.getSlipperiness() > NORMAL_SLIPPERINESS) return SLIPPERY;
        if (material.hasGravity()) return FALLS;
        if (material.getBlastResistance() >= OBSIDIAN_LIKE) return BLAST_PROOF;
        return null;
    }
}
