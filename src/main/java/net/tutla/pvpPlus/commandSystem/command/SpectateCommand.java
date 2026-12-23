package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.List;

public class SpectateCommand extends TutlaCommand {

    private final FightManager fightManager;

    public SpectateCommand(FightManager fightManager) {
        super("spectate", "/spectate <player>", "Spectate a fight",
                CommandSection.CONTROLS,
                new CommandTabAutoComplete("spectate", List.of(), "<player>"));
        this.fightManager = fightManager;
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (ctx.args.length == 0) return false;
        Player target = Bukkit.getPlayer(ctx.args[0]);
        if (target == null) {
            ctx.send("error.not-found", "type", Messages.get("words.player"), "name", ctx.args[0]);
            return true;
        }
        if (!fightManager.addSpectator(ctx.player, target)) {
            ctx.send("error.cannot-spectate");
        }
        return true;
    }
}
