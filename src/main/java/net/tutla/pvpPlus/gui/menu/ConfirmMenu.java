package net.tutla.pvpPlus.gui.menu;

import net.kyori.adventure.text.Component;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Asks before a kit is deleted. */
public class ConfirmMenu extends Menu {
    private final Kit kit;
    private final Runnable onConfirm;
    private final Runnable back;

    public ConfirmMenu(Player player, Kit kit, Runnable onConfirm, Runnable back) {
        super(player, null);
        this.kit = kit;
        this.onConfirm = onConfirm;
        this.back = back;
    }

    @Override
    protected Component title() {
        return Messages.get("gui.confirm.title", "kit", kit.getName());
    }

    @Override
    protected void draw() {
        set(20, icon(Material.RED_CONCRETE, "gui.confirm.delete", "kit", kit.getName()), click -> leave(() -> {
            onConfirm.run();
            back.run();
        }));
        set(24, icon(Material.LIME_CONCRETE, "gui.confirm.keep"), click -> back());
    }

    @Override
    protected void back() {
        leave(back);
    }
}
