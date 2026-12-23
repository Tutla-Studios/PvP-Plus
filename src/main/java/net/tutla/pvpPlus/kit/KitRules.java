package net.tutla.pvpPlus.kit;

import io.papermc.paper.potion.SuspiciousEffectEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SuspiciousStewMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** What players may put in their own kits. */
public final class KitRules {
    public static final int MAX_MIXED_EFFECTS = 5;
    public static final int MAX_FLIGHT = 3;
    public static final int SHULKER_SIZE = 27;

    // These start raids or trials, which spawn mobs in the arena
    private static final Set<PotionEffectType> BLOCKED_EFFECTS = Set.of(
            PotionEffectType.BAD_OMEN, PotionEffectType.RAID_OMEN,
            PotionEffectType.TRIAL_OMEN, PotionEffectType.HERO_OF_THE_VILLAGE);

    // Effects of suspicious stew and how many ticks they last
    private static final Map<PotionEffectType, Integer> STEWS = new LinkedHashMap<>();
    static {
        STEWS.put(PotionEffectType.SATURATION, 7);
        STEWS.put(PotionEffectType.REGENERATION, 140);
        STEWS.put(PotionEffectType.FIRE_RESISTANCE, 60);
        STEWS.put(PotionEffectType.JUMP_BOOST, 100);
        STEWS.put(PotionEffectType.NIGHT_VISION, 100);
        STEWS.put(PotionEffectType.BLINDNESS, 220);
        STEWS.put(PotionEffectType.WEAKNESS, 140);
        STEWS.put(PotionEffectType.POISON, 220);
        STEWS.put(PotionEffectType.WITHER, 140);
        STEWS.put(PotionEffectType.NAUSEA, 140);
    }

    private static List<String> blockedList;
    private static Set<Material> blocked = Set.of();

    private KitRules() {}

    public static boolean isAllowed(Material material) {
        return material.isItem() && !material.isAir() && !material.isLegacy()
                && !blockedMaterials().contains(material);
    }

    public static boolean isAllowed(PotionEffectType effect) {
        return !BLOCKED_EFFECTS.contains(effect);
    }

    public static boolean isShulker(Material material) {
        return Tag.SHULKER_BOXES.isTagged(material);
    }

    public static int maxPotionLevel() {
        return PvpPlus.getInstance().getPluginConfig().getInt(ConfigSetting.CUSTOM_KITS_POTION_LEVEL);
    }

    public static int maxPotionTicks() {
        return PvpPlus.getInstance().getPluginConfig().getInt(ConfigSetting.CUSTOM_KITS_POTION_MINUTES) * 60 * 20;
    }

    private static Set<Material> blockedMaterials() {
        List<String> list = PvpPlus.getInstance().getPluginConfig().getBlockedKitItems();
        if (list.equals(blockedList)) return blocked;

        Set<Material> found = EnumSet.noneOf(Material.class);
        for (String entry : list) {
            String pattern = entry.toLowerCase(Locale.ROOT).replace("minecraft:", "").strip();
            if (!pattern.matches("[a-z0-9_*]+")) continue;
            String regex = pattern.replace("*", ".*");
            for (Material material : Material.values()) {
                if (!material.isLegacy() && material.getKey().getKey().matches(regex)) found.add(material);
            }
        }
        blockedList = List.copyOf(list);
        blocked = found;
        return blocked;
    }

    public static void clean(Kit kit) {
        ItemStack[] items = KitLayout.read(kit);
        for (int i = 0; i < items.length; i++) items[i] = clean(items[i]);
        KitLayout.write(kit, items);
    }

    /**
     * Rebuilds the item with only what the editor can make, so nothing else (custom data, attributes,
     * enchantments above the vanilla maximum) gets through. Null if the item isn't allowed.
     */
    public static ItemStack clean(ItemStack item) {
        return clean(item, true);
    }

    private static ItemStack clean(ItemStack item, boolean allowShulker) {
        if (item == null || !isAllowed(item.getType())) return null;
        if (!allowShulker && isShulker(item.getType())) return null;

        ItemStack result = new ItemStack(item.getType());
        result.setAmount(Math.clamp(item.getAmount(), 1, result.getMaxStackSize()));
        ItemMeta from = item.getItemMeta();
        ItemMeta to = result.getItemMeta();
        if (from == null || to == null) return result;

        for (Map.Entry<Enchantment, Integer> entry : from.getEnchants().entrySet()) {
            Enchantment enchantment = entry.getKey();
            if (!enchantment.canEnchantItem(result) || to.hasConflictingEnchant(enchantment)) continue;
            to.addEnchant(enchantment, Math.clamp(entry.getValue(), 1, enchantment.getMaxLevel()), false);
        }
        if (from instanceof PotionMeta fromPotion && to instanceof PotionMeta toPotion) {
            cleanPotion(fromPotion, toPotion);
        }
        if (from instanceof ArmorMeta fromArmor && to instanceof ArmorMeta toArmor && fromArmor.hasTrim()) {
            toArmor.setTrim(fromArmor.getTrim());
        }
        if (from instanceof FireworkMeta fromRocket && to instanceof FireworkMeta toRocket) {
            int flight = fromRocket.hasPower() ? Math.clamp(fromRocket.getPower(), 1, MAX_FLIGHT) : 1;
            toRocket.setPower(flight);
            toRocket.addEffects(fromRocket.getEffects().stream().limit(maxStars(flight)).toList());
        }
        if (from instanceof MusicInstrumentMeta fromHorn && to instanceof MusicInstrumentMeta toHorn
                && fromHorn.getInstrument() != null) {
            toHorn.setInstrument(fromHorn.getInstrument());
        }
        PotionEffect stew = stewEffect(item);
        if (stew != null && STEWS.containsKey(stew.getType())) return stew(stew.getType());
        result.setItemMeta(to);

        if (isShulker(item.getType())) {
            ItemStack[] contents = readShulker(item);
            for (int i = 0; i < contents.length; i++) contents[i] = clean(contents[i], false);
            return writeShulker(result, contents);
        }
        return result;
    }

    private static void cleanPotion(PotionMeta from, PotionMeta to) {
        to.setBasePotionType(from.getBasePotionType());
        int effects = 0;
        for (PotionEffect effect : from.getCustomEffects()) {
            if (!isAllowed(effect.getType()) || effects++ >= MAX_MIXED_EFFECTS) continue;
            int amplifier = Math.clamp(effect.getAmplifier(), 0, maxPotionLevel() - 1);
            int duration = effect.getDuration() < 0 ? maxPotionTicks() : Math.clamp(effect.getDuration(), 1, maxPotionTicks());
            to.addCustomEffect(new PotionEffect(effect.getType(), duration, amplifier), true);
        }
        if (!to.hasCustomEffects()) return;
        boolean single = to.getBasePotionType() == null && to.getCustomEffects().size() == 1;
        Component name = single
                ? Messages.get("gui.potion.single-name", "effect",
                        Component.translatable(to.getCustomEffects().getFirst().getType().translationKey()))
                : Messages.get("gui.potion.mixed-name");
        to.displayName(name.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
    }

    /** What fits in the crafting grid next to the paper and gunpowder. */
    public static int maxStars(int flight) {
        return 8 - flight;
    }

    /** One suspicious stew for every effect a flower gives. */
    public static List<ItemStack> stews() {
        return STEWS.keySet().stream().map(KitRules::stew).toList();
    }

    private static ItemStack stew(PotionEffectType type) {
        ItemStack stew = new ItemStack(Material.SUSPICIOUS_STEW);
        stew.editMeta(SuspiciousStewMeta.class, meta ->
                meta.addCustomEffect(SuspiciousEffectEntry.create(type, STEWS.get(type)), true));
        return stew;
    }

    /** The effect of a suspicious stew, or null for anything else. */
    public static PotionEffect stewEffect(ItemStack item) {
        return item.getItemMeta() instanceof SuspiciousStewMeta meta && meta.hasCustomEffects()
                ? meta.getCustomEffects().getFirst() : null;
    }

    public static ItemStack[] readShulker(ItemStack item) {
        ItemStack[] contents = new ItemStack[SHULKER_SIZE];
        if (item.getItemMeta() instanceof BlockStateMeta meta && meta.getBlockState() instanceof ShulkerBox box) {
            ItemStack[] stored = box.getInventory().getContents();
            for (int i = 0; i < Math.min(stored.length, SHULKER_SIZE); i++) {
                if (stored[i] != null && !stored[i].getType().isAir()) contents[i] = stored[i].clone();
            }
        }
        return contents;
    }

    /** Never puts a shulker box in a shulker box, whatever the contents are. */
    public static ItemStack writeShulker(ItemStack item, ItemStack[] items) {
        ItemStack[] contents = items.clone();
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] != null && isShulker(contents[i].getType())) contents[i] = null;
        }
        ItemStack result = item.clone();
        if (result.getItemMeta() instanceof BlockStateMeta meta && meta.getBlockState() instanceof ShulkerBox box) {
            box.getInventory().setContents(contents);
            meta.setBlockState(box);
            result.setItemMeta(meta);
        }
        return result;
    }
}
