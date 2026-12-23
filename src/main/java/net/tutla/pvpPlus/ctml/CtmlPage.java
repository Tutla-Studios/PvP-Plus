package net.tutla.pvpPlus.ctml;

import net.tutla.craftytml.client.CTMLAPI;
import net.tutla.craftytml.client.dom.DOMContext;
import net.tutla.craftytml.client.dom.DOMTreeElement;
import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/** One player's copy of a .ctml design. */
final class CtmlPage {
    private final CtmlPageType type;
    private final Player player;
    private final DOMTreeElement tree;
    private final DOMContext ctx;
    private final DOMTreeElement list;
    private final String rowMarkup;

    private CtmlPage(CtmlPageType type, CtmlFiles.Design design, Player player) throws IOException {
        this.type = type;
        this.player = player;
        this.tree = CTMLAPI.buildUI(design.page(), Map.of("player", player));
        if (tree == null) throw new IOException("the file could not be read as ctml");
        this.ctx = new DOMContext(tree);
        this.rowMarkup = design.row();
        this.list = type.row == null ? null : ctx.getElementById(type.row + "s");
        if (type.row != null) {
            if (list == null) throw new IOException("it has no element with id=\"" + type.row + "s\"");
            if (CTMLAPI.buildUI(rowMarkup, Map.of()) == null) throw new IOException("its row file could not be read as ctml");
        }
        for (String key : PvpPlus.getInstance().getPluginConfig().getMessageKeys("ctml.")) {
            put("text." + key, Messages.getPlain("ctml." + key));
        }
    }

    /** Uses the file from the config, or the built-in design if that is unset or broken. Null if neither works. */
    static CtmlPage load(CtmlPageType type, Player player) {
        PvpPlus plugin = PvpPlus.getInstance();
        String custom = plugin.getPluginConfig().getString(type.setting);
        if (!custom.isBlank()) {
            try {
                return new CtmlPage(type, CtmlFiles.custom(type, custom), player);
            } catch (IOException e) {
                plugin.getLogger().warning("Using the built-in " + type.fileName + " design because "
                        + custom + " can't be used: " + e.getMessage());
            }
        }
        try {
            return new CtmlPage(type, CtmlFiles.builtIn(type), player);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not show the built-in " + type.fileName + " design", e);
            return null;
        }
    }

    DOMTreeElement tree() { return tree; }
    DOMContext ctx() { return ctx; }

    void put(String name, Object value) {
        ctx.putVariable(name, value);
    }

    /** Runs the action when the element is pressed. A tick later, because it may close the page being clicked. */
    void on(String callback, Runnable action) {
        ctx.putCallBack(callback, event -> {
            if (!event.isPress()) return;
            Bukkit.getScheduler().runTask(PvpPlus.getInstance(), () -> {
                if (player.isOnline()) action.run();
            });
        });
    }

    /** Adds the rows. ${kit.name} in the row file becomes ${kit.0.name} in the first row, and so on. */
    void addRows(int count) {
        for (int i = 0; i < count; i++) {
            String markup = rowMarkup.replace("${" + type.row + ".", "${" + type.row + "." + i + ".");
            DOMTreeElement row = CTMLAPI.buildUI(markup, Map.of());
            if (row == null) continue;
            for (DOMTreeElement element : List.copyOf(row.getChildElements())) list.append(element);
        }
        ctx.refresh();
    }
}
