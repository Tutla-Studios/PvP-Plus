package net.tutla.pvpPlus.gui.editor;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.gui.menu.Menu;
import net.tutla.pvpPlus.kit.KitRules;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.DyeColor;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;

import java.util.Collections;

/** Flight time and stars of a firework rocket. All stars look the same. */
public class FireworkMenu extends Menu {
    private static final int FIRST_COLOR = 27;

    private final ItemGridEditor grid;
    private final int index;

    private int flight;
    private int stars;
    private FireworkEffect.Type shape = FireworkEffect.Type.BALL_LARGE;
    private DyeColor color = DyeColor.RED;
    private boolean trail;
    private boolean flicker;

    FireworkMenu(Player player, Menu parent, ItemGridEditor grid, int index) {
        super(player, parent);
        this.grid = grid;
        this.index = index;

        FireworkMeta meta = (FireworkMeta) grid.get(index).getItemMeta();
        flight = meta.hasPower() ? Math.clamp(meta.getPower(), 1, KitRules.MAX_FLIGHT) : 1;
        stars = meta.getEffectsSize();
        if (stars > 0) {
            FireworkEffect star = meta.getEffects().getFirst();
            shape = star.getType();
            trail = star.hasTrail();
            flicker = star.hasFlicker();
            if (!star.getColors().isEmpty()) {
                DyeColor dye = DyeColor.getByFireworkColor(star.getColors().getFirst());
                if (dye != null) color = dye;
            }
        }
    }

    @Override
    protected Component title() {
        return Messages.get("gui.firework.title");
    }

    @Override
    protected void draw() {
        int maxStars = KitRules.maxStars(flight);
        set(4, grid.get(index), null);
        set(10, icon(Material.GUNPOWDER, "gui.firework.flight", "flight", flight, "max", KitRules.MAX_FLIGHT), click ->
                change(() -> flight = flight % KitRules.MAX_FLIGHT + 1));
        set(12, icon(Material.FIREWORK_STAR, "gui.firework.stars", "stars", stars, "max", maxStars), click ->
                change(() -> stars = Math.clamp(stars + (click.isRightClick() ? -1 : 1), 0, maxStars)));
        set(14, icon(Material.FIRE_CHARGE, "gui.firework.shape", "shape", Component.translatable(shape.translationKey())), click ->
                change(() -> shape = FireworkEffect.Type.values()[(shape.ordinal() + 1) % FireworkEffect.Type.values().length]));
        set(15, withHint(icon(Material.DIAMOND, "gui.firework.trail"), trail, "gui.potion.toggle-hint"), click ->
                change(() -> trail = !trail));
        set(16, withHint(icon(Material.GLOWSTONE_DUST, "gui.firework.flicker"), flicker, "gui.potion.toggle-hint"), click ->
                change(() -> flicker = !flicker));

        for (DyeColor each : DyeColor.values()) {
            Material dye = Material.valueOf(each.name() + "_DYE");
            set(FIRST_COLOR + each.ordinal(), icon(dye, each == color ? "gui.firework.color-chosen" : "gui.firework.color",
                    "color", Component.translatable(dye.translationKey())), click -> change(() -> color = each));
        }
        set(49, icon(Material.BARRIER, "gui.back"), click -> back());
    }

    private void change(Runnable change) {
        change.run();
        stars = Math.min(stars, KitRules.maxStars(flight));
        grid.get(index).editMeta(FireworkMeta.class, meta -> {
            meta.setPower(flight);
            meta.clearEffects();
            meta.addEffects(Collections.nCopies(stars, FireworkEffect.builder()
                    .with(shape).withColor(color.getFireworkColor()).trail(trail).flicker(flicker).build()));
        });
        redraw();
    }
}
