package net.tutla.pvpPlus.gui.editor;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.Tag;

import net.tutla.pvpPlus.kit.KitRules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** The tabs of the item picker. An item is in every tab that matches it, or else in BUILDING or MISC. */
public enum ItemCategory {
    /** Filled by KitGear instead of from the materials. */
    KIT_GEAR(Material.NETHERITE_CHESTPLATE, m -> false),
    WEAPONS(Material.NETHERITE_SWORD, m -> endsWith(m, "_SWORD", "_AXE", "_SPEAR") || switch (m) {
        case MACE, TRIDENT, SHIELD -> true;
        default -> false;
    }),
    RANGED(Material.BOW, m -> switch (m) {
        case BOW, CROSSBOW, TRIDENT, WIND_CHARGE, SNOWBALL, ICE_BALL, EGG, BLUE_EGG, BROWN_EGG, FISHING_ROD,
             FIREWORK_ROCKET, ARROW, SPECTRAL_ARROW -> true;
        default -> false;
    }),
    ARROWS(Material.TIPPED_ARROW, m -> endsWith(m, "ARROW")),
    ARMOR(Material.DIAMOND_HELMET, m -> switch (m.getEquipmentSlot()) {
        case HEAD, CHEST, LEGS, FEET -> true;
        default -> false;
    }),
    TOOLS(Material.DIAMOND_PICKAXE, m -> endsWith(m, "_PICKAXE", "_AXE", "_SHOVEL", "_HOE", "_ON_A_STICK", "COMPASS") || switch (m) {
        case SHEARS, BRUSH, FLINT_AND_STEEL, FISHING_ROD, SPYGLASS, LEAD, NAME_TAG, CLOCK, MAP -> true;
        default -> false;
    }),
    EXPLOSIVES(Material.END_CRYSTAL, m -> endsWith(m, "_BED", "RAIL") || switch (m) {
        case END_CRYSTAL, OBSIDIAN, CRYING_OBSIDIAN, ENDER_CHEST, RESPAWN_ANCHOR, GLOWSTONE, TNT, TNT_MINECART,
             FLINT_AND_STEEL, FIRE_CHARGE -> true;
        default -> false;
    }),
    POTIONS(Material.SPLASH_POTION, m -> switch (m) {
        case POTION, SPLASH_POTION, LINGERING_POTION -> true;
        default -> false;
    }),
    FOOD(Material.COOKED_BEEF, m -> m.isEdible() || switch (m) {
        case CAKE, MILK_BUCKET, HONEY_BOTTLE -> true;
        default -> false;
    }),
    ESSENTIALS(Material.TOTEM_OF_UNDYING, m -> endsWith(m, "BUCKET") || switch (m) {
        case TOTEM_OF_UNDYING, GOLDEN_APPLE, ENCHANTED_GOLDEN_APPLE, ENDER_PEARL, ENDER_EYE, WIND_CHARGE,
             EXPERIENCE_BOTTLE, CHORUS_FRUIT, SHIELD, COBWEB, LADDER, SCAFFOLDING, FLINT_AND_STEEL,
             FIREWORK_ROCKET, GOAT_HORN, SPONGE, WET_SPONGE, SNOWBALL, SPYGLASS, ENDER_CHEST -> true;
        default -> false;
    }),
    TRAVEL(Material.ELYTRA, m -> endsWith(m, "_BOAT", "_RAFT", "RAIL", "MINECART", "_HORSE_ARMOR", "_NAUTILUS_ARMOR",
            "_HARNESS", "_ON_A_STICK") || switch (m) {
        case ELYTRA, FIREWORK_ROCKET, WIND_CHARGE, ENDER_PEARL, CHORUS_FRUIT, TRIDENT, SADDLE, LEAD, WOLF_ARMOR -> true;
        default -> false;
    }),
    SHULKERS(Material.SHULKER_BOX, KitRules::isShulker),
    SPECIAL_BLOCKS(Material.SLIME_BLOCK, m -> BlockProperty.of(m) != null),
    BUILDING(Material.BRICKS, null),
    DECORATION(Material.LIME_WOOL, m -> endsWith(m, "_WOOL", "_CARPET", "GLASS", "GLASS_PANE", "CANDLE", "_BANNER",
            "TERRACOTTA", "_CONCRETE", "_CUSHION", "_HEAD", "_SKULL", "_SIGN", "_SHELF", "LANTERN", "TORCH", "CAMPFIRE",
            "FROGLIGHT", "_STATUE", "CHAIN", "BARS", "BANNER_PATTERN", "ITEM_FRAME") || switch (m) {
        case PAINTING, FLOWER_POT, DECORATED_POT, ARMOR_STAND, BOOKSHELF, CHISELED_BOOKSHELF, END_ROD, GLOWSTONE,
             SEA_LANTERN, SHROOMLIGHT, BELL, BEACON, CONDUIT, LECTERN -> true;
        default -> false;
    }),
    NATURE(Material.OAK_SAPLING, m -> isTagged(m, Tag.LEAVES, Tag.SAPLINGS, Tag.FLOWERS, Tag.CORAL_BLOCKS, Tag.DIRT,
            Tag.SAND, Tag.ICE, Tag.SNOW, Tag.NYLIUM, Tag.CROPS)
            || endsWith(m, "_CORAL", "_CORAL_FAN", "_SEEDS", "MUSHROOM", "MUSHROOM_BLOCK", "_FUNGUS", "_ROOTS", "VINES",
            "_ORE", "_BUD", "_CLUSTER", "FERN", "GRASS", "DRIPLEAF", "MOSS", "_EGG", "BUSH") || switch (m) {
        case GRAVEL, CLAY, CACTUS, CACTUS_FLOWER, BAMBOO, SUGAR_CANE, KELP, SEA_PICKLE, VINE, LILY_PAD, GLOW_LICHEN,
             PUMPKIN, CARVED_PUMPKIN, MELON, HAY_BLOCK, POINTED_DRIPSTONE, SOUL_SAND, SOUL_SOIL, BONE_MEAL, COCOA_BEANS,
             NETHER_WART, NETHER_SPROUTS, CHORUS_PLANT, CHORUS_FLOWER, SPORE_BLOSSOM, PITCHER_POD, LEAF_LITTER,
             PINK_PETALS, WILDFLOWERS, ICICLE, ICE_CRYSTAL, BEE_NEST, BEEHIVE, FROGSPAWN -> true;
        default -> false;
    }),
    REDSTONE(Material.REDSTONE, m -> endsWith(m, "_BUTTON", "_PRESSURE_PLATE", "DOOR", "RAIL", "PISTON", "FENCE_GATE",
            "SCULK_SENSOR", "COPPER_BULB", "LIGHTNING_ROD") || switch (m) {
        case REDSTONE, REDSTONE_BLOCK, REDSTONE_TORCH, REDSTONE_LAMP, REPEATER, COMPARATOR, LEVER, OBSERVER, TARGET,
             TRIPWIRE_HOOK, DAYLIGHT_DETECTOR, NOTE_BLOCK, JUKEBOX, SCULK_SHRIEKER, TNT, SLIME_BLOCK, HONEY_BLOCK,
             HOPPER, DISPENSER, DROPPER, CRAFTER -> true;
        default -> false;
    }),
    MISC(Material.STICK, null);

    private static final List<String> TIERS = List.of(
            "NETHERITE", "DIAMOND", "IRON", "COPPER", "GOLDEN", "CHAINMAIL", "STONE", "LEATHER", "WOODEN");

    private static Map<ItemCategory, List<Material>> materials;

    final Material icon;
    private final Predicate<Material> matches; // null for the two that take what is left

    ItemCategory(Material icon, Predicate<Material> matches) {
        this.icon = icon;
        this.matches = matches;
    }

    String messagePath() {
        return "gui.picker.categories." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    List<Material> materials() {
        if (materials == null) materials = sort();
        return materials.get(this);
    }

    private static Map<ItemCategory, List<Material>> sort() {
        Map<ItemCategory, List<Material>> sorted = new EnumMap<>(ItemCategory.class);
        for (ItemCategory category : values()) sorted.put(category, new ArrayList<>());
        for (Material material : Material.values()) {
            if (material.isLegacy() || !material.isItem() || material.isAir()) continue;
            boolean found = false;
            for (ItemCategory category : values()) {
                if (category.matches == null || !category.matches.test(material)) continue;
                sorted.get(category).add(material);
                if (category != SPECIAL_BLOCKS) found = true; // those are building blocks too
            }
            if (!found) sorted.get(material.isBlock() ? BUILDING : MISC).add(material);
        }

        Comparator<Material> byName = Comparator.comparing(Material::name);
        Comparator<Material> byTier = Comparator.comparingInt(ItemCategory::tier);
        sorted.get(WEAPONS).sort(byTier.thenComparing(byName));
        sorted.get(TOOLS).sort(byTier.thenComparing(byName));
        sorted.get(ARMOR).sort(byTier.thenComparing(byName));
        sorted.get(DECORATION).sort(Comparator.comparing(ItemCategory::withoutColor).thenComparing(byName));
        sorted.get(SPECIAL_BLOCKS).sort(Comparator.comparing(BlockProperty::of).thenComparing(byName));
        return sorted;
    }

    private static int tier(Material material) {
        for (int i = 0; i < TIERS.size(); i++) if (material.name().startsWith(TIERS.get(i) + "_")) return i;
        return TIERS.size();
    }

    /** Puts all wool together, then all carpets, and so on. */
    private static String withoutColor(Material material) {
        for (DyeColor color : DyeColor.values()) {
            if (material.name().startsWith(color.name() + "_")) return material.name().substring(color.name().length() + 1);
        }
        return material.name();
    }

    private static boolean endsWith(Material material, String... endings) {
        for (String ending : endings) if (material.name().endsWith(ending)) return true;
        return false;
    }

    @SafeVarargs
    private static boolean isTagged(Material material, Tag<Material>... tags) {
        for (Tag<Material> tag : tags) if (tag.isTagged(material)) return true;
        return false;
    }
}
