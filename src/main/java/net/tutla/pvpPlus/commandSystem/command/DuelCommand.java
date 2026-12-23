package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.duel.DuelManager;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.gui.DuelGui;
import net.tutla.pvpPlus.gui.menu.KitViewMenu;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

public class DuelCommand extends TutlaCommand {

    private final DuelManager duelManager;
    private final FightManager fightManager;
    private final KitManager kitManager;

    public DuelCommand(DuelManager duelManager, FightManager fightManager, KitManager kitManager) {
        super("duel", "/duel <player|accept|deny|view|toggle>", "Challenge players to duels",
                CommandSection.CONTROLS,
                new CommandTabAutoComplete("duel",
                        List.of(
                                new CommandTabAutoComplete("accept", List.of(), ""),
                                new CommandTabAutoComplete("deny",   List.of(), ""),
                                new CommandTabAutoComplete("view",   List.of(), ""),
                                new CommandTabAutoComplete("toggle", List.of(), "")
                        ),
                        "<subcommand|player>"
                ).setValues(List.of("accept", "deny", "view", "toggle"))
        );
        this.duelManager = duelManager;
        this.fightManager = fightManager;
        this.kitManager = kitManager;
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (ctx.args.length == 0) return false;
        switch (ctx.args[0].toLowerCase()) {
            case "accept" -> runAccept(ctx);
            case "deny"   -> runDeny(ctx);
            case "view"   -> runView(ctx);
            case "toggle" -> runToggle(ctx);
            default       -> runChallenge(ctx);
        }
        return true;
    }

    private void runChallenge(CommandContext ctx) {
        Player target = Bukkit.getPlayer(ctx.args[0]);
        if (target == null) {
            ctx.send("error.not-found", "type", Messages.get("words.player"), "name", ctx.args[0]);
            return;
        }
        DuelGui.open(ctx.player, duelManager, kitManager, target, false);

    }

    private void runAccept(CommandContext ctx) {
        if (!duelManager.hasPendingRequest(ctx.player)) {
            ctx.send("error.no-pending", "type", Messages.get("words.duel"));
            return;
        }
        if (!duelManager.acceptDuel(ctx.player)) {
            ctx.send("error.fight-start-failed");
            return;
        }
    }

    private void runView(CommandContext ctx) {
        DuelManager.DuelRequest request = duelManager.getPendingRequest(ctx.player);
        if (request == null) {
            ctx.send("error.no-pending", "type", Messages.get("words.duel"));
            return;
        }
        if (fightManager.isInFight(ctx.player)) {
            ctx.send("error.in-fight");
            return;
        }
        new KitViewMenu(ctx.player, request.kit(), null).open();
    }

    private void runDeny(CommandContext ctx) {
        if (!duelManager.denyDuel(ctx.player)) {
            ctx.send("error.no-pending", "type", Messages.get("words.duel"));
            return;
        }
        ctx.send("info.request-denied", "type", Messages.get("words.duel"));
    }


    private void runToggle(CommandContext ctx) {
        boolean nowEnabled = duelManager.toggleDuelRequests(ctx.player);
        ctx.send(nowEnabled ? "info.duel-requests-enabled" : "info.duel-requests-disabled");
    }
}
