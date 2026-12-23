package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.gui.menu.PagedMenu;
import net.tutla.pvpPlus.kit.KitRules;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Amount and enchantments of one item, and the way to its potion, trim or shulker box editor. */
public class ItemOptionsMenu extends PagedMenu {
    private final ItemGridEditor grid;
    private final int index;

    ItemOptionsMenu(Player player, ItemGridEditor grid, int index) {
        super(player, grid);
        this.grid = grid;
        this.index = index;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.options.title");
    }

    private ItemStack item() {
        return grid.get(index);
    }

    @Override
    protected List<Entry> entries() {
        ItemStack plain = new ItemStack(item().getType());
        return Registry.ENCHANTMENT.stream()
                .filter(enchantment -> enchantment.canEnchantItem(plain))
                .sorted(Comparator.comparing(enchantment -> enchantment.getKey().getKey()))
                .map(enchantment -> new Entry(() -> enchantmentIcon(enchantment), click -> changeLevel(enchantment, click)))
                .toList();
    }

    private ItemStack enchantmentIcon(Enchantment enchantment) {
        int level = item().getEnchantmentLevel(enchantment);
        if (level > 0) {
            return withHint(icon(Material.ENCHANTED_BOOK, "gui.options.enchantment-on",
                    "enchantment", enchantment.displayName(level), "level", level, "max", enchantment.getMaxLevel()),
                    true, "gui.options.enchantment-hint");
        }
        List<Enchantment> conflicts = conflicts(enchantment);
        if (!conflicts.isEmpty()) {
            return icon(Material.BARRIER, "gui.options.enchantment-conflict",
                    "enchantment", enchantment.description(), "other", conflicts.getFirst().description());
        }
        return withHint(icon(Material.BOOK, "gui.options.enchantment-off",
                "enchantment", enchantment.description(), "max", enchantment.getMaxLevel()),
                false, "gui.options.enchantment-hint");
    }

    private List<Enchantment> conflicts(Enchantment enchantment) {
        List<Enchantment> conflicts = new ArrayList<>();
        for (Enchantment other : item().getEnchantments().keySet()) {
            if (!other.equals(enchantment) && other.conflictsWith(enchantment)) conflicts.add(other);
        }
        return conflicts;
    }

    /** Left and right click change the level by one, shift click goes straight to the maximum or to none. */
    private void changeLevel(Enchantment enchantment, ClickType click) {
        int old = item().getEnchantmentLevel(enchantment);
        int max = enchantment.getMaxLevel();
        int level = click.isShiftClick() ? (click.isLeftClick() ? max : 0) : old + (click.isLeftClick() ? 1 : -1);
        level = Math.clamp(level, 0, max);

        ItemMeta meta = item().getItemMeta();
        meta.removeEnchant(enchantment);
        if (level > 0) {
            conflicts(enchantment).forEach(meta::removeEnchant);
            meta.addEnchant(enchantment, level, false);
        }
        item().setItemMeta(meta);
        redraw();
    }

    @Override
    protected void drawButtons() {
        ItemStack item = item();
        set(4, item, null);

        int max = item.getMaxStackSize();
        if (max > 1) {
            set(1, icon(Material.RED_STAINED_GLASS_PANE, "gui.options.amount", "change", "-10"), click -> addAmount(-10));
            set(2, icon(Material.RED_STAINED_GLASS_PANE, "gui.options.amount", "change", "-1"), click -> addAmount(-1));
            set(6, icon(Material.LIME_STAINED_GLASS_PANE, "gui.options.amount", "change", "+1"), click -> addAmount(1));
            set(7, icon(Material.LIME_STAINED_GLASS_PANE, "gui.options.amount", "change", "+10"), click -> addAmount(10));
            set(8, icon(Material.CHEST, "gui.options.full-stack", "max", max), click -> addAmount(max));
        }

        ItemMeta meta = item.getItemMeta();
        if (meta instanceof PotionMeta) {
            set(46, icon(Material.BREWING_STAND, "gui.options.potion"), click -> new PotionMenu(player, this, grid, index).open());
            drawPotionButtons((PotionMeta) meta);
        } else if (meta instanceof FireworkMeta) {
            set(46, icon(Material.FIREWORK_STAR, "gui.options.firework"), click -> new FireworkMenu(player, this, grid, index).open());
        } else if (meta instanceof ArmorMeta) {
            set(46, icon(Material.SMITHING_TABLE, "gui.options.trim"), click -> new TrimMenu(player, this, grid, index).open());
        } else if (KitRules.isShulker(item.getType())) {
            set(46, icon(Material.SHULKER_BOX, "gui.options.shulker"), click -> new ShulkerEditor(player, this, grid, index).open());
        }
        set(48, icon(Material.HOPPER, "gui.options.fill"), click -> {
            grid.fill(item());
            back();
        });
        set(50, icon(Material.LAVA_BUCKET, "gui.options.remove"), click -> {
            grid.put(index, null);
            back();
        });
    }

    // Potions have no enchantments, so these go where the list would be
    private void drawPotionButtons(PotionMeta meta) {
        drawUpgrade(20, meta, PotionUpgrade.STRONG, Material.GLOWSTONE_DUST, "gui.options.stronger");
        drawUpgrade(22, meta, PotionUpgrade.LONG, Material.REDSTONE, "gui.options.longer");
        Material next = switch (item().getType()) {
            case POTION -> Material.SPLASH_POTION;
            case SPLASH_POTION -> Material.LINGERING_POTION;
            case LINGERING_POTION -> Material.POTION;
            default -> null; // arrows
        };
        if (next != null && KitRules.isAllowed(next)) {
            set(24, icon(next, "gui.options.form", "form", Component.translatable(next.translationKey())), click -> {
                grid.put(index, item().withType(next));
                redraw();
            });
        }
    }

    private void drawUpgrade(int slot, PotionMeta meta, PotionUpgrade upgrade, Material material, String path) {
        boolean active = PotionUpgrade.of(meta.getBasePotionType()) == upgrade;
        if (upgrade.apply(meta.getBasePotionType()) == null && !meta.hasCustomEffects()) {
            set(slot, icon(Material.BARRIER, path + "-unavailable"), null);
            return;
        }
        set(slot, withHint(icon(material, path), active, "gui.potion.toggle-hint"), click -> {
            ItemStack changed = item().clone();
            changed.editMeta(PotionMeta.class, potion -> upgrade(potion, upgrade));
            ItemStack limited = KitRules.clean(changed);
            if (limited != null) grid.put(index, limited);
            redraw();
        });
    }

    /** Switches the base potion to or from this version, and raises the level or duration of every extra effect. */
    private static void upgrade(PotionMeta potion, PotionUpgrade upgrade) {
        PotionType base = potion.getBasePotionType();
        PotionType upgraded = upgrade.apply(base);
        if (upgraded != null) potion.setBasePotionType(upgraded == base ? PotionUpgrade.family(base) : upgraded);

        for (PotionEffect effect : List.copyOf(potion.getCustomEffects())) {
            int level = effect.getAmplifier();
            int ticks = effect.getDuration();
            if (upgrade == PotionUpgrade.STRONG) level = (level + 1) % KitRules.maxPotionLevel();
            else if (!effect.getType().isInstant()) ticks = PotionMenu.nextDuration(ticks / 20) * 20;
            potion.addCustomEffect(new PotionEffect(effect.getType(), ticks, level), true);
        }
    }

    private void addAmount(int by) {
        item().setAmount(Math.clamp(item().getAmount() + by, 1, item().getMaxStackSize()));
        redraw();
    }
}
