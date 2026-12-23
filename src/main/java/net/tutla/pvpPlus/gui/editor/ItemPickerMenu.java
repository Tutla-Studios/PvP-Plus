package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.gui.menu.Menu;
import net.tutla.pvpPlus.gui.menu.PagedMenu;
import net.tutla.pvpPlus.kit.KitRules;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** The kit room: every allowed item, sorted into tabs. */
public class ItemPickerMenu extends PagedMenu {
    private static final int EFFECT_SECONDS = 90;

    private final Predicate<ItemStack> filter;
    private final Consumer<ItemStack> onPick;
    private final Runnable back;
    private final List<ItemCategory> tabs = new ArrayList<>();
    private ItemCategory category;

    // How the potion and arrow tabs show their potions
    private Material potionForm = Material.SPLASH_POTION;
    private PotionUpgrade upgrade = PotionUpgrade.NORMAL;

    /** back runs after picking an item too. */
    public ItemPickerMenu(Player player, Menu parent, ItemCategory category, Predicate<ItemStack> filter,
                          Consumer<ItemStack> onPick, Runnable back) {
        super(player, parent);
        this.filter = filter;
        this.onPick = onPick;
        this.back = back;
        // Leaves out tabs without anything for this slot, such as shulker boxes inside a shulker box
        for (ItemCategory each : ItemCategory.values()) if (hasItems(each)) tabs.add(each);
        this.category = tabs.contains(category) || tabs.isEmpty() ? category : tabs.getFirst();
    }

    private boolean hasItems(ItemCategory category) {
        if (category == ItemCategory.KIT_GEAR) return KitGear.items().stream().anyMatch(this::fits);
        return category.materials().stream().anyMatch(material -> fits(new ItemStack(material)));
    }

    private boolean fits(ItemStack item) {
        return KitRules.isAllowed(item.getType()) && filter.test(item);
    }

    @Override
    protected Component title() {
        return Messages.get("gui.picker.title");
    }

    @Override
    protected int headerRows() {
        return 2;
    }

    // -------------------------------------------------------------------------
    // Items
    // -------------------------------------------------------------------------

    @Override
    protected List<Entry> entries() {
        List<ItemStack> items = new ArrayList<>();
        switch (category) {
            case KIT_GEAR -> items.addAll(KitGear.items());
            case POTIONS -> items.addAll(potions(potionForm));
            default -> {
                for (Material material : category.materials()) {
                    if (KitRules.isAllowed(material)) items.addAll(variants(material));
                }
            }
        }
        return items.stream()
                .filter(this::fits)
                .map(item -> new Entry(() -> describe(item), click -> {
                    ItemStack picked = item.clone();
                    if (click.isRightClick()) picked.setAmount(picked.getMaxStackSize());
                    onPick.accept(picked);
                    leave(back);
                }))
                .toList();
    }

    private ItemStack describe(ItemStack item) {
        ItemStack icon = item;
        BlockProperty property = category == ItemCategory.SPECIAL_BLOCKS ? BlockProperty.of(item.getType()) : null;
        if (property != null) icon = withHint(icon, false, property.messagePath());
        PotionEffect stew = KitRules.stewEffect(item); // the game doesn't show it
        if (stew != null) {
            icon = withHint(icon, false, "gui.picker.stew",
                    "effect", Component.translatable(stew.getType().translationKey()));
        }
        return withHint(icon, false, "gui.picker.item-hint");
    }

    /** Items that come in several kinds. */
    private List<ItemStack> variants(Material material) {
        return switch (material) {
            case TIPPED_ARROW -> potions(material);
            case FIREWORK_ROCKET -> rockets();
            case SUSPICIOUS_STEW -> KitRules.stews();
            case GOAT_HORN -> horns();
            default -> List.of(new ItemStack(material));
        };
    }

    /** Every potion once, then the effects that have no potion in the normal game. */
    private List<ItemStack> potions(Material form) {
        List<ItemStack> potions = new ArrayList<>();
        Set<PotionEffectType> covered = new HashSet<>();
        for (PotionType family : PotionUpgrade.families()) {
            for (PotionEffect effect : family.getPotionEffects()) covered.add(effect.getType());
            PotionType upgraded = upgrade.apply(family);
            ItemStack item = new ItemStack(form);
            item.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(upgraded != null ? upgraded : family));
            potions.add(item);
        }

        int level = upgrade == PotionUpgrade.STRONG ? KitRules.maxPotionLevel() : 1;
        int ticks = upgrade == PotionUpgrade.LONG
                ? KitRules.maxPotionTicks() : Math.min(EFFECT_SECONDS * 20, KitRules.maxPotionTicks());
        for (PotionEffectType type : Registry.POTION_EFFECT_TYPE) {
            if (covered.contains(type) || !KitRules.isAllowed(type)) continue;
            ItemStack item = new ItemStack(form);
            item.editMeta(PotionMeta.class, meta ->
                    meta.addCustomEffect(new PotionEffect(type, type.isInstant() ? 1 : ticks, level - 1), true));
            ItemStack named = KitRules.clean(item);
            if (named != null) potions.add(named);
        }
        return potions;
    }

    /** Plain rockets for flying, then ones with as many stars as fit, which do damage from a crossbow. */
    private static List<ItemStack> rockets() {
        List<ItemStack> rockets = new ArrayList<>();
        for (boolean stars : new boolean[]{false, true}) {
            for (int power = 1; power <= KitRules.MAX_FLIGHT; power++) {
                int flight = power;
                ItemStack item = new ItemStack(Material.FIREWORK_ROCKET);
                item.editMeta(FireworkMeta.class, meta -> {
                    meta.setPower(flight);
                    if (stars) meta.addEffects(Collections.nCopies(KitRules.maxStars(flight),
                            FireworkEffect.builder().with(FireworkEffect.Type.BALL_LARGE).withColor(Color.RED).build()));
                });
                rockets.add(item);
            }
        }
        return rockets;
    }

    private static List<ItemStack> horns() {
        List<ItemStack> horns = new ArrayList<>();
        for (MusicInstrument instrument : Registry.INSTRUMENT) {
            ItemStack item = new ItemStack(Material.GOAT_HORN);
            item.editMeta(MusicInstrumentMeta.class, meta -> meta.setInstrument(instrument));
            horns.add(item);
        }
        return horns;
    }

    // -------------------------------------------------------------------------
    // Buttons
    // -------------------------------------------------------------------------

    @Override
    protected void drawButtons() {
        for (int i = 0; i < tabs.size(); i++) {
            ItemCategory each = tabs.get(i);
            set(i, withHint(icon(each.icon, each.messagePath()), each == category, "gui.picker.category-hint"), click -> {
                category = each;
                page = 0;
                redraw();
            });
        }
        if (category == ItemCategory.POTIONS) {
            drawForm(46, Material.POTION, "gui.potion.form-drink");
            drawForm(47, Material.SPLASH_POTION, "gui.potion.form-splash");
            drawForm(48, Material.LINGERING_POTION, "gui.potion.form-lingering");
        }
        if (category == ItemCategory.POTIONS || category == ItemCategory.ARROWS) {
            drawUpgrade(51, Material.GLOWSTONE_DUST, PotionUpgrade.STRONG, "gui.potion.show-stronger");
            drawUpgrade(52, Material.REDSTONE, PotionUpgrade.LONG, "gui.potion.show-longer");
        }
    }

    private void drawForm(int slot, Material form, String path) {
        set(slot, withHint(icon(form, path), form == potionForm, "gui.picker.category-hint"), click -> {
            potionForm = form;
            redraw();
        });
    }

    private void drawUpgrade(int slot, Material material, PotionUpgrade each, String path) {
        set(slot, withHint(icon(material, path), each == upgrade, "gui.potion.toggle-hint"), click -> {
            upgrade = each == upgrade ? PotionUpgrade.NORMAL : each;
            redraw();
        });
    }

    @Override
    protected void back() {
        leave(back);
    }
}
