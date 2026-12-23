package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.CommandContext;
import net.tutla.pvpPlus.commandSystem.CommandSection;
import net.tutla.pvpPlus.commandSystem.CommandTabAutoComplete;
import net.tutla.pvpPlus.commandSystem.TutlaCommand;
import net.tutla.pvpPlus.gui.menu.LeaderboardMenu;
import net.tutla.pvpPlus.message.Messages;
import net.tutla.pvpPlus.stats.Leaderboard;
import net.tutla.pvpPlus.stats.StatType;
import net.tutla.pvpPlus.stats.StatsManager;
import net.tutla.pvpPlus.stats.StatsPeriod;

import java.util.List;

public class LeaderboardCommand extends TutlaCommand {

    public LeaderboardCommand() {
        super("leaderboard", "/leaderboard [stat] [kit]", "View the best players", CommandSection.OTHER,
                new CommandTabAutoComplete("leaderboard",
                        List.of(new CommandTabAutoComplete("*", List.of(), "<statskit>")),
                        "<values>"
                ).setValues(StatType.keys()));
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (!StatsManager.checkAccess(ctx.player)) return true;
        if (ctx.args.length > 2) return false;

        StatType stat = ctx.args.length > 0 ? StatType.fromKey(ctx.args[0]) : StatType.WINS;
        if (stat == null) {
            ctx.send("error.invalid-value", "value", ctx.args[0], "expected", String.join(", ", StatType.keys()));
            return true;
        }
        String kit = ctx.args.length > 1 ? StatsManager.parseKit(ctx.args[1]) : null;
        if (ctx.args.length > 1 && kit == null) {
            ctx.send("error.not-found", "type", Messages.get("words.kit"), "name", ctx.args[1]);
            return true;
        }
        LeaderboardMenu.show(ctx.player, new Leaderboard.Key(stat, kit, StatsPeriod.ALL));
        return true;
    }
}
