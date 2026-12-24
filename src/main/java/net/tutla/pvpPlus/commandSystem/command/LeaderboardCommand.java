package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.gui.menu.LeaderboardMenu;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.LeaderboardOptions;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsPeriod;

import java.util.List;
import java.util.stream.Collectors;

public class LeaderboardCommand extends TutlaCommand {

    public LeaderboardCommand() {
        super("leaderboard", "/leaderboard [stat] [kit] [period]", "View the best players", CommandSection.OTHER,
                new CommandTabAutoComplete("leaderboard",
                        List.of(new CommandTabAutoComplete("*",
                                List.of(new CommandTabAutoComplete("*", List.of(), "<values>").setValues(StatsPeriod.keys())),
                                "<boardkit>")),
                        "<boardstat>"
                ));
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (ctx.args.length > 3) return false;
        if (ctx.args.length == 0) {
            LeaderboardMenu.showDefault(ctx.player);
            return true;
        }

        StatType stat = StatType.fromKey(ctx.args[0]);
        List<StatType> stats = LeaderboardOptions.stats();
        if (stat != null && !stat.isAvailable()) {
            stat.checkAccess(ctx.player); // says what is turned off
            return true;
        }
        if (stat == null || !stats.contains(stat)) {
            if (stats.isEmpty()) ctx.send("error.stats-disabled");
            else ctx.send("error.invalid-value", "value", ctx.args[0],
                    "expected", stats.stream().map(offered -> offered.key).collect(Collectors.joining(", ")));
            return true;
        }

        Leaderboard.Key key = LeaderboardOptions.defaultKey(stat);
        String kit = key.kit();
        if (ctx.args.length > 1) {
            kit = StatsManager.parseKit(ctx.args[1]);
            boolean known = kit != null || ctx.args[1].equalsIgnoreCase(LeaderboardOptions.ALL_KITS);
            if (!known || !LeaderboardOptions.kits(stat).contains(kit)) {
                ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
                return true;
            }
        }
        StatsPeriod period = key.period();
        if (ctx.args.length > 2) {
            period = StatsPeriod.fromKey(ctx.args[2]);
            List<StatsPeriod> periods = LeaderboardOptions.periods(stat);
            if (period == null || !periods.contains(period)) {
                ctx.send("error.invalid-value", "value", ctx.args[2],
                        "expected", periods.stream().map(offered -> offered.key).collect(Collectors.joining(", ")));
                return true;
            }
        }
        LeaderboardMenu.show(ctx.player, new Leaderboard.Key(stat, kit, period));
        return true;
    }
}
