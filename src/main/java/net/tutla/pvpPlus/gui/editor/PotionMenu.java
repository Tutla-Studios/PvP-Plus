package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.gui.menu.Menu;
import net.tutla.pvpPlus.gui.menu.PagedMenu;
import net.tutla.pvpPlus.kit.KitRules;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Mixes a potion or tipped arrow: one base potion, plus extra effects with their own level and duration. */
public class PotionMenu extends PagedMenu {
    private static final int[] SECONDS = {5, 10, 15, 20, 30, 45, 60, 90, 120, 180, 240, 300, 480, 600, 900, 1800, 3600};
    private static final int DEFAULT_SECONDS = 30;

    private final ItemGridEditor grid;
    private final int index;
    private boolean showingBases = false;

    PotionMenu(Player player, Menu parent, ItemGridEditor grid, int index) {
        super(player, parent);
        this.grid = grid;
        this.index = index;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.potion.title");
    }

    private PotionMeta meta() {
        return (PotionMeta) grid.get(index).getItemMeta();
    }

    private void edit(Consumer<PotionMeta> change) {
        ItemStack item = grid.get(index);
        item.editMeta(PotionMeta.class, change);
        ItemStack limited = KitRules.clean(item); // applies the limits and the name of a mix
        if (limited != null) grid.put(index, limited);
        redraw();
    }

    @Override
    protected List<Entry> entries() {
        if (showingBases) {
            return PotionUpgrade.families().stream()
                    .map(type -> new Entry(() -> baseIcon(type), click -> edit(meta -> meta.setBasePotionType(type))))
                    .toList();
        }
        return Registry.POTION_EFFECT_TYPE.stream()
                .filter(KitRules::isAllowed)
                .sorted(Comparator.comparing(PotionEffectType::getEffectCategory)
                        .thenComparing(type -> type.getKey().getKey()))
                .map(type -> new Entry(() -> effectIcon(type), click -> changeEffect(type, click)))
                .toList();
    }

    @Override
    protected void drawButtons() {
        set(1, withHint(icon(Material.BLAZE_POWDER, "gui.potion.effects"), !showingBases, "gui.picker.category-hint"),
                click -> showTab(false));
        set(2, withHint(icon(Material.GLASS_BOTTLE, "gui.potion.bases"), showingBases, "gui.picker.category-hint"),
                click -> showTab(true));
        set(4, grid.get(index), null);
        set(7, icon(Material.MILK_BUCKET, "gui.potion.clear"), click -> edit(PotionMeta::clearCustomEffects));
    }

    private void showTab(boolean bases) {
        showingBases = bases;
        page = 0;
        redraw();
    }

    private ItemStack baseIcon(PotionType type) {
        ItemStack icon = new ItemStack(grid.get(index).getType());
        icon.editMeta(PotionMeta.class, meta -> meta.setBasePotionType(type));
        return withHint(icon, type == PotionUpgrade.family(meta().getBasePotionType()), "gui.potion.base-hint");
    }

    private PotionEffect current(PotionEffectType type) {
        for (PotionEffect effect : meta().getCustomEffects()) {
            if (effect.getType().equals(type)) return effect;
        }
        return null;
    }

    private ItemStack effectIcon(PotionEffectType type) {
        PotionEffect effect = current(type);
        ItemStack bottle = new ItemStack(Material.POTION);
        bottle.editMeta(PotionMeta.class, meta -> meta.setColor(type.getColor()));
        Component name = Component.translatable(type.translationKey());
        ItemStack icon = effect == null
                ? icon(bottle, "gui.potion.effect-off", "effect", name)
                : icon(bottle, "gui.potion.effect-on", "effect", name, "level", effect.getAmplifier() + 1,
                        "duration", type.isInstant() ? Messages.get("gui.potion.instant") : time(effect.getDuration()));
        return withHint(icon, effect != null, "gui.potion.effect-hint", "max", KitRules.maxPotionLevel());
    }

    private static String time(int ticks) {
        int seconds = ticks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    /** Left click raises the level, right click the duration. Both start over after the highest. */
    private void changeEffect(PotionEffectType type, ClickType click) {
        PotionEffect effect = current(type);
        if (click.isShiftClick()) {
            if (effect != null) edit(meta -> meta.removeCustomEffect(type));
            return;
        }
        if (effect == null) {
            if (meta().getCustomEffects().size() >= KitRules.MAX_MIXED_EFFECTS) {
                Messages.send(player, "error.too-many-effects", "max", KitRules.MAX_MIXED_EFFECTS);
                return;
            }
            put(type, 0, DEFAULT_SECONDS);
        } else if (click.isLeftClick()) {
            put(type, (effect.getAmplifier() + 1) % KitRules.maxPotionLevel(), effect.getDuration() / 20);
        } else {
            put(type, effect.getAmplifier(), nextDuration(effect.getDuration() / 20));
        }
    }

    private void put(PotionEffectType type, int amplifier, int seconds) {
        int ticks = type.isInstant() ? 1 : seconds * 20;
        edit(meta -> meta.addCustomEffect(new PotionEffect(type, ticks, amplifier), true));
    }

    static int nextDuration(int seconds) {
        for (int next : SECONDS) {
            if (next > seconds && next * 20 <= KitRules.maxPotionTicks()) return next;
        }
        return SECONDS[0];
    }
}
