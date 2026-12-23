package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.gui.menu.Menu;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;

import java.util.Comparator;
import java.util.List;

/** Picks an armor trim. Each choice is shown on the piece of armor itself. */
public class TrimMenu extends Menu {
    private static final int FIRST_PATTERN = 9;
    private static final int FIRST_MATERIAL = 36;
    private static final int LAST_MATERIAL = 48;

    private final ItemGridEditor grid;
    private final int index;
    private final List<TrimPattern> patterns = sorted(Registry.TRIM_PATTERN);
    private final List<TrimMaterial> materials = sorted(Registry.TRIM_MATERIAL);

    TrimMenu(Player player, Menu parent, ItemGridEditor grid, int index) {
        super(player, parent);
        this.grid = grid;
        this.index = index;
    }

    private static <T extends Keyed> List<T> sorted(Registry<T> registry) {
        return registry.stream().sorted(Comparator.comparing(each -> each.getKey().getKey())).toList();
    }

    @Override
    protected Component title() {
        return Messages.get("gui.trim.title");
    }

    private ArmorTrim trim() {
        return ((ArmorMeta) grid.get(index).getItemMeta()).getTrim();
    }

    private void setTrim(int target, ArmorTrim trim) {
        grid.get(target).editMeta(ArmorMeta.class, meta -> meta.setTrim(trim));
    }

    @Override
    protected void draw() {
        ArmorTrim trim = trim();
        TrimPattern pattern = trim != null ? trim.getPattern() : patterns.getFirst();
        TrimMaterial material = trim != null ? trim.getMaterial() : materials.getFirst();

        set(4, grid.get(index), null);
        set(2, icon(Material.MILK_BUCKET, "gui.trim.remove"), click -> choose(null));
        set(6, icon(Material.ARMOR_STAND, "gui.trim.all"), click -> {
            for (int i = 0; i < grid.count(); i++) {
                if (grid.get(i) != null && grid.get(i).getItemMeta() instanceof ArmorMeta) setTrim(i, trim());
            }
            back();
        });

        for (int i = 0; i < patterns.size() && FIRST_PATTERN + i < FIRST_MATERIAL; i++) {
            TrimPattern each = patterns.get(i);
            set(FIRST_PATTERN + i, example(new ArmorTrim(material, each), each.description(),
                    trim != null && each.equals(pattern)), click -> choose(new ArmorTrim(material, each)));
        }
        for (int i = 0; i < materials.size() && FIRST_MATERIAL + i <= LAST_MATERIAL; i++) {
            TrimMaterial each = materials.get(i);
            set(FIRST_MATERIAL + i, example(new ArmorTrim(each, pattern), each.description(),
                    trim != null && each.equals(material)), click -> choose(new ArmorTrim(each, pattern)));
        }
        set(49, icon(Material.BARRIER, "gui.back"), click -> back());
    }

    private void choose(ArmorTrim trim) {
        setTrim(index, trim);
        redraw();
    }

    private ItemStack example(ArmorTrim trim, Component name, boolean chosen) {
        ItemStack armor = new ItemStack(grid.get(index).getType());
        armor.editMeta(ArmorMeta.class, meta -> meta.setTrim(trim));
        return icon(armor, chosen ? "gui.trim.chosen" : "gui.trim.option", "trim", name);
    }
}
