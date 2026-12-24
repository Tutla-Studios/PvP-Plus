package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.gui.QueueGui;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.rating.RatingStore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RankedCommand extends TutlaCommand {
    private static final String ADMIN = "pvpplus.command.ranked";
    private static final int MAX_ELO = 100_000;

    public RankedCommand() {
        super("ranked", "/ranked | /ranked set <player> <kit> <elo> | /ranked reset <player|all> [kit]",
                "Join the ranked queue", CommandSection.CONTROLS,
                new CommandTabAutoComplete("ranked",
                        List.of(
                                new CommandTabAutoComplete("set", List.of(
                                        new CommandTabAutoComplete("*", List.of(
                                                new CommandTabAutoComplete("*", List.of(), "")), "<serverkit>")), "<player>"),
                                new CommandTabAutoComplete("reset", List.of(
                                        new CommandTabAutoComplete("*", List.of(), "<serverkit>")), "<subcommand|player>")
                                        .setValues(List.of("all"))
                        ),
                        "<values>"
                ).setValues(List.of("set", "reset")));
    }

    @Override
    public boolean run(CommandContext ctx) {
        PvpPlus plugin = PvpPlus.getInstance();
        if (ctx.args.length == 0) {
            QueueGui.open(ctx.player, plugin.getRankedQueue(), plugin.getKitManager());
            return true;
        }
        if (!ctx.player.hasPermission(ADMIN)) {
            ctx.send("error.no-permission", "permission", ADMIN);
            return true;
        }
        if (!RankedManager.checkAccess(ctx.player)) return true;
        return switch (ctx.args[0].toLowerCase()) {
            case "set" -> set(ctx, plugin);
            case "reset" -> reset(ctx, plugin);
            default -> false;
        };
    }

    private boolean set(CommandContext ctx, PvpPlus plugin) {
        if (ctx.args.length != 4) return false;
        RatingStore.Target target = findPlayer(ctx, ctx.args[1]);
        String kit = target == null ? null : findKit(ctx, ctx.args[2]);
        if (kit == null) return true;
        int elo = ctx.args[3].matches("\\d{1,6}") ? Integer.parseInt(ctx.args[3]) : -1;
        if (elo < 0 || elo > MAX_ELO) {
            ctx.send("error.invalid-value", "value", ctx.args[3], "expected", "0-" + MAX_ELO);
            return true;
        }
        plugin.getRankedManager().set(target, kit, elo);
        ctx.send("success.elo-set", "player", target.name(), "kit", kit, "elo", elo);
        return true;
    }

    private boolean reset(CommandContext ctx, PvpPlus plugin) {
        List<String> args = new ArrayList<>(Arrays.asList(ctx.args).subList(1, ctx.args.length));
        boolean confirmed = args.size() > 1 && args.getLast().equalsIgnoreCase("confirm");
        if (confirmed) args.removeLast();
        if (args.isEmpty() || args.size() > 2) return false;

        boolean everyone = args.getFirst().equalsIgnoreCase("all");
        RatingStore.Target target = everyone ? null : findPlayer(ctx, args.getFirst());
        if (!everyone && target == null) return true;
        String kit = args.size() == 2 ? findKit(ctx, args.get(1)) : null;
        if (args.size() == 2 && kit == null) return true;

        String kitName = kit == null ? Messages.getPlain("stats.all-kits") : kit;
        if (everyone && !confirmed) {
            ctx.send("ranked.confirm-reset", "kit", kitName,
                    "command", "/ranked reset all " + (kit == null ? "" : kit + " ") + "confirm");
            return true;
        }
        plugin.getRankedManager().reset(everyone ? null : target.uuid(), kit);
        if (everyone) ctx.send("success.elo-reset-all", "kit", kitName);
        else ctx.send("success.elo-reset", "player", target.name(), "kit", kitName);
        return true;
    }

    // -------------------------------------------------------------------------
    // Shared with /tier. These tell the player if there is no such thing.
    // -------------------------------------------------------------------------

    static RatingStore.Target findPlayer(CommandContext ctx, String name) {
        RatingStore.Target target = PvpPlus.getInstance().getRatingStore().find(name);
        if (target == null) ctx.send("error.not-found", "type", Messages.get("words.player"), "name", name);
        return target;
    }

    static String findKit(CommandContext ctx, String name) {
        Kit kit = PvpPlus.getInstance().getKitManager().getKit(name, false);
        if (kit != null) return kit.getName();
        ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", name);
        return null;
    }
}
