package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.gui.menu.TierPendingMenu;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RatingStore;
import net.tutla.pvpPlus.rating.Tier;
import net.tutla.pvpPlus.rating.TierManager;

import java.util.List;
import java.util.stream.Collectors;

public class TierCommand extends TutlaCommand {
    private static final String ADMIN = "pvpplus.command.tier";

    public TierCommand() {
        super("tier", "/tier [player] | /tier pending | /tier set <player> <kit> <tier> | /tier clear <player> <kit>"
                        + " | /tier tester <add|remove> <player> [kit] | /tier tester list",
                "View and manage tiers", CommandSection.OTHER,
                new CommandTabAutoComplete("tier",
                        List.of(
                                new CommandTabAutoComplete("pending", List.of(), ""),
                                new CommandTabAutoComplete("set", List.of(
                                        new CommandTabAutoComplete("*", List.of(
                                                new CommandTabAutoComplete("*", List.of(), "<tier>")), "<serverkit>")), "<player>"),
                                new CommandTabAutoComplete("clear", List.of(
                                        new CommandTabAutoComplete("*", List.of(), "<serverkit>")), "<player>"),
                                new CommandTabAutoComplete("tester", List.of(
                                        testerOptions("add"), testerOptions("remove"),
                                        new CommandTabAutoComplete("list", List.of(), "")), "<values>")
                                        .setValues(List.of("add", "remove", "list"))
                        ),
                        "<subcommand|player>"
                ).setValues(List.of("pending", "set", "clear", "tester")));
    }

    private static CommandTabAutoComplete testerOptions(String name) {
        return new CommandTabAutoComplete(name,
                List.of(new CommandTabAutoComplete("*", List.of(), "<serverkit>")), "<player>");
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (!TierManager.checkAccess(ctx.player)) return true;
        TierManager tiers = PvpPlus.getInstance().getTierManager();
        if (ctx.args.length == 0) {
            show(ctx, new RatingStore.Target(ctx.player.getUniqueId(), ctx.player.getName()));
            return true;
        }
        String sub = ctx.args[0].toLowerCase();
        switch (sub) {
            case "pending" -> {
                if (tiers.pending(ctx.player).isEmpty()) ctx.send("info.no-pending-tests");
                else new TierPendingMenu(ctx.player, null).open();
                return true;
            }
            case "set", "clear", "tester" -> {
                if (ctx.player.hasPermission(ADMIN)) {
                    return switch (sub) {
                        case "set" -> set(ctx, tiers);
                        case "clear" -> clear(ctx, tiers);
                        default -> tester(ctx, tiers);
                    };
                }
                ctx.send("error.no-permission", "permission", ADMIN);
                return true;
            }
            default -> {
                if (ctx.args.length > 1) return false;
                RatingStore.Target target = RankedCommand.findPlayer(ctx, ctx.args[0]);
                if (target != null) show(ctx, target);
                return true;
            }
        }
    }

    private void show(CommandContext ctx, RatingStore.Target target) {
        PvpPlus plugin = PvpPlus.getInstance();
        List<RatingStore.HeldTier> held = plugin.getRatingStore().tiers(target.uuid()).stream()
                .filter(tier -> plugin.getTierManager().find(tier.tier()) != null).toList();
        if (held.isEmpty()) {
            ctx.send("info.no-tiers", "player", target.name());
            return;
        }
        ctx.send("tier.list-header", "player", target.name());
        for (RatingStore.HeldTier tier : held) {
            ctx.send("tier.list-entry", "kit", tier.kit(), "tier", plugin.getTierManager().find(tier.tier()).display());
        }
    }

    private boolean set(CommandContext ctx, TierManager tiers) {
        if (ctx.args.length != 4) return false;
        RatingStore.Target target = RankedCommand.findPlayer(ctx, ctx.args[1]);
        String kit = target == null ? null : RankedCommand.findKit(ctx, ctx.args[2]);
        if (kit == null) return true;
        Tier tier = tiers.find(ctx.args[3]);
        if (tier == null) {
            ctx.send("error.invalid-value", "value", ctx.args[3],
                    "expected", tiers.tiers().stream().map(Tier::id).collect(Collectors.joining(", ")));
            return true;
        }
        tiers.set(target, kit, tier);
        ctx.send("success.tier-set", "player", target.name(), "kit", kit, "tier", tier.display());
        return true;
    }

    private boolean clear(CommandContext ctx, TierManager tiers) {
        if (ctx.args.length != 3) return false;
        RatingStore.Target target = RankedCommand.findPlayer(ctx, ctx.args[1]);
        String kit = target == null ? null : RankedCommand.findKit(ctx, ctx.args[2]);
        if (kit == null) return true;
        if (tiers.clear(target.uuid(), kit)) ctx.send("success.tier-cleared", "player", target.name(), "kit", kit);
        else ctx.send("info.no-tiers", "player", target.name());
        return true;
    }

    private boolean tester(CommandContext ctx, TierManager tiers) {
        if (ctx.args.length == 2 && ctx.args[1].equalsIgnoreCase("list")) {
            listTesters(ctx);
            return true;
        }
        if (ctx.args.length < 3 || ctx.args.length > 4) return false;
        boolean add = ctx.args[1].equalsIgnoreCase("add");
        if (!add && !ctx.args[1].equalsIgnoreCase("remove")) return false;

        RatingStore.Target target = RankedCommand.findPlayer(ctx, ctx.args[2]);
        if (target == null) return true;
        String kit = ctx.args.length == 4 ? RankedCommand.findKit(ctx, ctx.args[3]) : null;
        if (ctx.args.length == 4 && kit == null) return true;

        boolean changed = add ? tiers.addTester(target, kit) : tiers.removeTester(target.uuid(), kit);
        String path = add ? (changed ? "success.tester-added" : "error.already-tester")
                : (changed ? "success.tester-removed" : "error.no-tester");
        ctx.send(path, "player", target.name(), "kit", kitName(kit == null ? "" : kit));
        return true;
    }

    private void listTesters(CommandContext ctx) {
        RatingStore store = PvpPlus.getInstance().getRatingStore();
        if (store.testers().isEmpty()) {
            ctx.send("info.no-testers");
            return;
        }
        ctx.send("tier.tester-header");
        for (RatingStore.Tester tester : store.testers()) {
            ctx.send("tier.tester-entry", "player", store.name(tester.player()), "kit", kitName(tester.kit()));
        }
    }

    private static String kitName(String kit) {
        return kit.isEmpty() ? Messages.getPlain("stats.all-kits") : kit;
    }
}
