package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.gui.menu.StatsKitMenu;
import net.tutla.pvpPlus.gui.menu.StatsMenu;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.stats.StatsManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class StatsCommand extends TutlaCommand {

    private final StatsManager statsManager;

    public StatsCommand(StatsManager statsManager) {
        super("stats", "/stats [player] [kit]", "View statistics", CommandSection.OTHER,
                new CommandTabAutoComplete("stats",
                        List.of(new CommandTabAutoComplete("*", List.of(), "<statskit>")),
                        "<player|statskit>"));
        this.statsManager = statsManager;
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (!StatsManager.checkAccess(ctx.player)) return true;
        if (ctx.args.length > 2) return false;
        if (ctx.args.length == 0) {
            open(ctx.player, ctx.player.getUniqueId(), ctx.player.getName(), null);
            return true;
        }

        String name = ctx.args[0];
        String kit = StatsManager.parseKit(ctx.args[ctx.args.length - 1]);
        if (ctx.args.length == 2 && kit == null) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return true;
        }

        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            open(ctx.player, online.getUniqueId(), online.getName(), ctx.args.length == 2 ? kit : null);
        } else if (ctx.args.length == 1 && kit != null) {
            open(ctx.player, ctx.player.getUniqueId(), ctx.player.getName(), kit);
        } else {
            statsManager.findPlayer(name, uuid -> {
                if (uuid != null) open(ctx.player, uuid, name, kit);
                else ctx.send("error.no-stats", "player", name);
            });
        }
        return true;
    }

    private static void open(Player viewer, UUID target, String name, String kit) {
        if (!viewer.isOnline()) return;
        if (kit == null) StatsMenu.show(viewer, target, name);
        else StatsKitMenu.show(viewer, target, name, kit);
    }
}
