package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.config.ConfigSetting;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.hologram.Hologram;
import net.tutla.pvpPlus.hologram.HologramManager;
import net.tutla.pvpPlus.hologram.HologramTemplate;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.rating.RankedManager;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.LeaderboardOptions;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsPeriod;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class PvpHologramsCommand extends TutlaCommand {

    private final HologramManager hologramManager;

    public PvpHologramsCommand(HologramManager hologramManager) {
        super("pvpholograms", "/pvpholograms create <queue|ranked|leaderboard|stats> [name] | /pvpholograms create leaderboard [name] [stat] [kit]"
                        + " | /pvpholograms edit <name> <stat|kit|period|places> <value> | /pvpholograms <move|remove> <name> | /pvpholograms list",
                "Manage holograms", CommandSection.SETUP,
                new CommandTabAutoComplete("pvpholograms",
                        List.of(
                                new CommandTabAutoComplete("create", List.of(leaderboardOptions(),
                                        new CommandTabAutoComplete("*", List.of(), "")), "<values>")
                                        .setValues(HologramTemplate.keys()),
                                new CommandTabAutoComplete("edit", List.of(editOptions()), "<hologram>"),
                                new CommandTabAutoComplete("move",   List.of(), "<hologram>"),
                                new CommandTabAutoComplete("remove", List.of(), "<hologram>"),
                                new CommandTabAutoComplete("list",   List.of(), "")
                        ),
                        "<values>"
                ).setValues(List.of("create", "edit", "move", "remove", "list")));
        this.hologramManager = hologramManager;
    }

    /** [name] [stat] [kit], where the name can be left out. */
    private static CommandTabAutoComplete leaderboardOptions() {
        List<CommandTabAutoComplete> kitAfterStat = StatType.keys().stream()
                .map(stat -> new CommandTabAutoComplete(stat, List.of(), "<statskit>"))
                .toList();
        List<CommandTabAutoComplete> afterFirst = new ArrayList<>(kitAfterStat);
        afterFirst.add(new CommandTabAutoComplete("*", kitAfterStat, "<values>").setValues(StatType.keys()));
        return new CommandTabAutoComplete("leaderboard", afterFirst, "<values>").setValues(StatType.keys());
    }

    /** Comes after the name. */
    private static CommandTabAutoComplete editOptions() {
        return new CommandTabAutoComplete("*", List.of(
                new CommandTabAutoComplete("stat", List.of(), "<values>").setValues(StatType.keys()),
                new CommandTabAutoComplete("kit", List.of(), "<boardkit>"),
                new CommandTabAutoComplete("period", List.of(), "<values>").setValues(StatsPeriod.keys()),
                new CommandTabAutoComplete("places", List.of(), "<values>").setValues(List.of("5", "10", "default"))
        ), "<values>").setValues(List.of("stat", "kit", "period", "places"));
    }

    @Override
    public String permission() {
        return "pvpplus.command.pvpholograms";
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (!CtmlFiles.isInstalled()) {
            ctx.send("error.ctml-missing");
            return true;
        }
        if (ctx.args.length == 0) return false;

        String sub = ctx.args[0].toLowerCase();
        if (sub.equals("list")) {
            runList(ctx);
            return true;
        }
        if (ctx.args.length < 2) return false;

        if (sub.equals("create")) return runCreate(ctx);

        String id = ctx.args[1].toLowerCase();
        switch (sub) {
            case "edit"   -> { return runEdit(ctx, id); }
            case "move"   -> runMove(ctx, id);
            case "remove" -> runRemove(ctx, id);
            default       -> { return false; }
        }
        return true;
    }

    private boolean runCreate(CommandContext ctx) {
        HologramTemplate template = HologramTemplate.fromKey(ctx.args[1]);
        if (template == null) {
            ctx.send("error.invalid-value", "value", ctx.args[1], "expected", String.join(", ", HologramTemplate.keys()));
            return true;
        }

        List<String> options = new ArrayList<>(Arrays.asList(ctx.args).subList(2, ctx.args.length));
        // The name of a stat isn't used as a name, so "create leaderboard kills" shows kills
        boolean named = !options.isEmpty()
                && !(template == HologramTemplate.LEADERBOARD && StatType.fromKey(options.getFirst()) != null);
        String id = named ? options.removeFirst().toLowerCase() : hologramManager.freeId(template);
        if (options.size() > (template == HologramTemplate.LEADERBOARD ? 2 : 0)) return false;

        if (!id.matches("[a-z0-9_-]+")) {
            ctx.send("error.invalid-value", "value", id, "expected", "a-z 0-9 _ -");
            return true;
        }
        if (hologramManager.exists(id)) {
            ctx.send("error.already-exists", "type", Messages.get("words.hologram"), "name", id);
            return true;
        }
        StatType stat = options.isEmpty() ? StatType.WINS : StatType.fromKey(options.getFirst());
        if (stat == null) {
            ctx.send("error.invalid-value", "value", options.getFirst(), "expected", String.join(", ", StatType.keys()));
            return true;
        }
        String kit = options.size() < 2 ? null : StatsManager.parseKit(options.get(1));
        if (options.size() == 2 && kit == null && !options.get(1).equalsIgnoreCase(LeaderboardOptions.ALL_KITS)) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", options.get(1));
            return true;
        }
        boolean allowed = switch (template) {
            case QUEUE -> true;
            case RANKED -> RankedManager.checkAccess(ctx.player);
            case LEADERBOARD -> stat.checkAccess(ctx.player);
            case STATS -> StatsManager.checkAccess(ctx.player);
        };
        if (!allowed) return true;
        sendResult(ctx, hologramManager.put(id, Hologram.create(template, inFrontOf(ctx), stat, kit)),
                "success.hologram-created", id);
        return true;
    }

    /** Changes one thing about a leaderboard. */
    private boolean runEdit(CommandContext ctx, String id) {
        if (ctx.args.length != 4) return false;
        if (isMissing(ctx, id)) return true;
        Hologram hologram = hologramManager.get(id);
        if (hologram.template() != HologramTemplate.LEADERBOARD) {
            ctx.send("error.hologram-not-editable", "hologram", id);
            return true;
        }
        String value = ctx.args[3];
        String expected;
        Hologram edited;
        switch (ctx.args[2].toLowerCase()) {
            case "stat" -> {
                StatType stat = StatType.fromKey(value);
                expected = String.join(", ", StatType.keys());
                edited = stat == null ? null : hologram.withStat(stat);
            }
            case "kit" -> {
                String kit = StatsManager.parseKit(value);
                expected = StatsManager.kitChoices().stream().map(LeaderboardOptions::keyOf).collect(Collectors.joining(", "));
                edited = kit == null && !value.equalsIgnoreCase(LeaderboardOptions.ALL_KITS) ? null : hologram.withKit(kit);
            }
            case "period" -> {
                StatsPeriod period = StatsPeriod.fromKey(value);
                expected = String.join(", ", StatsPeriod.keys());
                edited = period == null ? null : hologram.withPeriod(period);
            }
            case "places" -> {
                int max = ConfigSetting.LEADERBOARD_PLACES.max;
                int places = value.equalsIgnoreCase("default") ? 0 : value.matches("[1-9]\\d?") ? Integer.parseInt(value) : -1;
                expected = "1-" + max + ", default";
                edited = places < 0 || places > max ? null : hologram.withPlaces(places);
            }
            default -> { return false; }
        }
        if (edited == null) ctx.send("error.invalid-value", "value", value, "expected", expected);
        else sendResult(ctx, hologramManager.put(id, edited), "success.hologram-edited", id);
        return true;
    }

    private void runMove(CommandContext ctx, String id) {
        if (isMissing(ctx, id)) return;
        sendResult(ctx, hologramManager.put(id, hologramManager.get(id).moveTo(inFrontOf(ctx))), "success.hologram-moved", id);
    }

    private void runRemove(CommandContext ctx, String id) {
        if (isMissing(ctx, id)) return;
        if (hologramManager.remove(id)) {
            ctx.send("success.deleted", "type", Messages.get("words.hologram"), "name", id);
        } else {
            ctx.send("error.holograms-not-saved");
        }
    }

    private void runList(CommandContext ctx) {
        var holograms = hologramManager.getAll();
        if (holograms.isEmpty()) {
            ctx.send("info.no-holograms");
            return;
        }
        ctx.send("hologram.list-header");
        holograms.forEach((id, hologram) -> sendEntry(ctx, id, hologram));
    }

    private void sendEntry(CommandContext ctx, String id, Hologram hologram) {
        HologramManager.Placement at = hologram.at();
        String template = hologram.template().key;
        if (hologram.template() == HologramTemplate.LEADERBOARD) {
            Leaderboard.Key board = hologram.board();
            template += ": " + board.stat().displayName() + ", " + StatsManager.kitName(board.kit())
                    + ", " + board.period().displayName();
        }
        ctx.send("hologram.list-entry",
                "hologram", id,
                "template", template,
                "location", String.format("%.1f, %.1f, %.1f", at.x(), at.y(), at.z()),
                "world", at.world());
    }

    private boolean isMissing(CommandContext ctx, String id) {
        if (hologramManager.exists(id)) return false;
        ctx.send("error.not-found", "type", Messages.get("words.hologram"), "name", id);
        return true;
    }

    private void sendResult(CommandContext ctx, boolean saved, String path, String id) {
        if (saved) ctx.send(path, "hologram", id);
        else ctx.send("error.holograms-not-saved");
    }

    /** 3 blocks ahead at eye height, facing the player. */
    private Location inFrontOf(CommandContext ctx) {
        Location at = ctx.player.getEyeLocation();
        at.setPitch(0);
        at.add(at.getDirection().multiply(3));
        at.setYaw(Location.normalizeYaw(at.getYaw() + 180));
        return at;
    }
}
