package net.tutla.pvpPlus.gui.editor;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;

import static org.bukkit.enchantments.Enchantment.*;

/**
 * Ready-made items from the common PvP kits: sword, axe, SMP, crystal, pot, UHC, cart, mace, spear and
 * vanilla (https://minecraft.wiki/w/Tutorial:PvP_(Java_Edition)), plus trident, bow and elytra items.
 */
final class KitGear {
    private static List<ItemStack> items;

    private KitGear() {}

    static List<ItemStack> items() {
        if (items == null) items = build();
        return items;
    }

    private static List<ItemStack> build() {
        List<ItemStack> list = new ArrayList<>();
        for (String tier : List.of("NETHERITE", "DIAMOND")) {
            list.add(item(tier + "_SWORD", SHARPNESS, 5, SWEEPING_EDGE, 3, FIRE_ASPECT, 2, KNOCKBACK, 1, UNBREAKING, 3));
            list.add(item(tier + "_SWORD", SHARPNESS, 5, SWEEPING_EDGE, 3, KNOCKBACK, 1, UNBREAKING, 3));
            list.add(item(tier + "_SWORD", SHARPNESS, 5, UNBREAKING, 3));
            list.add(item(tier + "_AXE", SHARPNESS, 5, EFFICIENCY, 5, UNBREAKING, 3));
            list.add(item(tier + "_SPEAR", SHARPNESS, 5, LUNGE, 3, UNBREAKING, 3));
            list.add(item(tier + "_PICKAXE", EFFICIENCY, 5, UNBREAKING, 3));
            list.add(item(tier + "_HELMET", PROTECTION, 4, RESPIRATION, 3, AQUA_AFFINITY, 1, UNBREAKING, 3, MENDING, 1));
            list.add(item(tier + "_CHESTPLATE", PROTECTION, 4, UNBREAKING, 3, MENDING, 1));
            list.add(item(tier + "_LEGGINGS", PROTECTION, 4, UNBREAKING, 3, MENDING, 1));
            list.add(item(tier + "_LEGGINGS", BLAST_PROTECTION, 4, UNBREAKING, 3, MENDING, 1));
            list.add(item(tier + "_BOOTS", PROTECTION, 4, FEATHER_FALLING, 4, DEPTH_STRIDER, 3, UNBREAKING, 3, MENDING, 1));
        }
        // UHC
        list.add(item("DIAMOND_SWORD", SHARPNESS, 1));
        list.add(item("DIAMOND_AXE", SHARPNESS, 1));
        for (String piece : List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS")) {
            list.add(item("DIAMOND_" + piece, PROTECTION, 2));
        }
        list.add(item("BOW", POWER, 1));
        list.add(item("CROSSBOW", PIERCING, 1));

        list.add(item("BOW", POWER, 5, PUNCH, 2, FLAME, 1, UNBREAKING, 3));
        list.add(item("BOW", POWER, 5, FLAME, 1, UNBREAKING, 3));
        list.add(item("CROSSBOW", QUICK_CHARGE, 3, MULTISHOT, 1, UNBREAKING, 3));
        list.add(item("CROSSBOW", QUICK_CHARGE, 3, PIERCING, 4, UNBREAKING, 3));
        list.add(item("MACE", DENSITY, 5, WIND_BURST, 1, UNBREAKING, 3));
        list.add(item("MACE", BREACH, 4, UNBREAKING, 3));
        list.add(item("TRIDENT", RIPTIDE, 3, IMPALING, 5, UNBREAKING, 3));
        list.add(item("TRIDENT", LOYALTY, 3, CHANNELING, 1, IMPALING, 5, UNBREAKING, 3));
        list.add(item("SHIELD", UNBREAKING, 3, MENDING, 1));
        list.add(item("ELYTRA", UNBREAKING, 3, MENDING, 1));
        list.add(item("FLINT_AND_STEEL", UNBREAKING, 3));

        for (PotionType type : List.of(PotionType.STRONG_HEALING, PotionType.STRONG_STRENGTH, PotionType.STRONG_SWIFTNESS,
                PotionType.REGENERATION, PotionType.LONG_FIRE_RESISTANCE)) {
            list.add(potion(Material.SPLASH_POTION, type));
        }
        list.add(potion(Material.TIPPED_ARROW, PotionType.LONG_SLOW_FALLING));
        list.add(potion(Material.TIPPED_ARROW, PotionType.STRONG_HARMING));

        for (Material material : List.of(Material.ARROW, Material.SPECTRAL_ARROW, Material.TOTEM_OF_UNDYING,
                Material.GOLDEN_APPLE, Material.ENCHANTED_GOLDEN_APPLE, Material.COOKED_BEEF, Material.GOLDEN_CARROT,
                Material.ENDER_PEARL, Material.WIND_CHARGE, Material.EXPERIENCE_BOTTLE, Material.FIREWORK_ROCKET,
                Material.END_CRYSTAL, Material.OBSIDIAN, Material.RESPAWN_ANCHOR, Material.GLOWSTONE,
                Material.ENDER_CHEST, Material.TNT_MINECART, Material.RAIL, Material.COBWEB, Material.WATER_BUCKET,
                Material.LAVA_BUCKET, Material.OAK_LOG, Material.OAK_PLANKS, Material.COBBLESTONE, Material.RED_BED)) {
            list.add(new ItemStack(material));
        }
        return list;
    }

    /** enchantments alternates between an enchantment and its level. */
    private static ItemStack item(String material, Object... enchantments) {
        ItemStack item = new ItemStack(Material.valueOf(material));
        item.editMeta(meta -> {
            for (int i = 0; i < enchantments.length; i += 2) {
                meta.addEnchant((Enchantment) enchantments[i], (Integer) enchantments[i + 1], false);
            }
        });
        return item;
    }

    private static ItemStack potion(Material material, PotionType type) {
        ItemStack item = new ItemStack(material);
        item.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(type));
        return item;
    }
}
