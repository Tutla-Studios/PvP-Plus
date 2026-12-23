package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.fight.FightManager;
import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.fight.FightType;
import net.tutla.pvpPlus.gui.DuelGui;
import net.tutla.pvpPlus.gui.menu.KitViewMenu;
import net.tutla.pvpPlus.kit.KitManager;
import net.tutla.pvpPlus.party.Party;
import net.tutla.pvpPlus.party.PartyManager;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class PartyCommand extends TutlaCommand {

    private final PartyManager partyManager;
    private final FightManager fightManager;
    private final KitManager kitManager;
    private final ArenaManager arenaManager;

    public PartyCommand(PartyManager partyManager, FightManager fightManager,
                        KitManager kitManager, ArenaManager arenaManager) {
        super("party", "/party <subcommand>", "Manage your party",
                CommandSection.CONTROLS,
                new CommandTabAutoComplete("party",
                        List.of(
                                new CommandTabAutoComplete("create",  List.of(), ""),
                                new CommandTabAutoComplete("invite",  List.of(), "<player>"),
                                new CommandTabAutoComplete("accept",  List.of(), ""),
                                new CommandTabAutoComplete("deny",    List.of(), ""),
                                new CommandTabAutoComplete("leave",   List.of(), ""),
                                new CommandTabAutoComplete("kick",    List.of(), "<player>"),
                                new CommandTabAutoComplete("disband", List.of(), ""),
                                new CommandTabAutoComplete("list",    List.of(), ""),
                                new CommandTabAutoComplete("chat",    List.of(), ""),
                                new CommandTabAutoComplete("duel",    List.of(), "<leader>"),
                                new CommandTabAutoComplete("split",   List.of(), ""),
                                new CommandTabAutoComplete("ffa",     List.of(), "")
                        ),
                        "<values>"
                ).setValues(List.of(
                        "create","invite","accept","deny","leave",
                        "kick","disband","list","chat","duel","split","ffa"
                ))
        );
        this.partyManager = partyManager;
        this.fightManager = fightManager;
        this.kitManager = kitManager;
        this.arenaManager = arenaManager;
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (ctx.args.length == 0) return false;
        switch (ctx.args[0].toLowerCase()) {
            case "create"  -> runCreate(ctx);
            case "invite"  -> runInvite(ctx);
            case "accept"  -> runAccept(ctx);
            case "deny"    -> runDeny(ctx);
            case "leave"   -> runLeave(ctx);
            case "kick"    -> runKick(ctx);
            case "disband" -> runDisband(ctx);
            case "list"    -> runList(ctx);
            case "chat"    -> runChat(ctx);
            case "duel"    -> runDuel(ctx);
            case "split"   -> runSplit(ctx);
            case "ffa"     -> runFfa(ctx);
            default        -> { return false; }
        }
        return true;
    }

    private void runCreate(CommandContext ctx) {
        if (partyManager.isInParty(ctx.player)) {
            ctx.send("error.already-in-party");
            return;
        }
        Party party = partyManager.createParty(ctx.player);
        if (party == null) {
            ctx.send("error.already-in-party");
            return;
        }
        ctx.send("success.party-created");
    }

    private void runInvite(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/party invite <player>");
            return;
        }
        Player target = Bukkit.getPlayer(ctx.args[1]);
        if (target == null) {
            ctx.send("error.not-found", "type", Messages.get("words.player"), "name", ctx.args[1]);
            return;
        }
        switch (partyManager.invite(ctx.player, target)) {
            case SENT -> {
                ctx.send("success.party-invite-sent", "player", target.getName());
                Messages.send(target, "party.invited", "player", ctx.player.getName());
            }
            case NOT_LEADER ->
                    ctx.send("error.leader-only");
            case TARGET_IN_PARTY ->
                    ctx.send("error.target-in-party");
            case ALREADY_INVITED ->
                    ctx.send("error.already-pending", "type", Messages.get("words.party-invite"));
            case ALREADY_IN_PARTY ->
                    ctx.send("error.not-in-party");
        }
    }

    private void runAccept(CommandContext ctx) {
        if (!partyManager.hasPendingInvite(ctx.player)) {
            ctx.send("error.no-pending", "type", Messages.get("words.party-invite"));
            return;
        }
        partyManager.acceptInvite(ctx.player);
    }

    private void runDeny(CommandContext ctx) {
        // Check if this is a duel deny or invite deny
        if (ctx.args.length >= 2 && ctx.args[1].equalsIgnoreCase("duel")) {
            // handled under /party duel deny — redirect
            runDuelDeny(ctx);
            return;
        }
        if (!partyManager.hasPendingInvite(ctx.player)) {
            ctx.send("error.no-pending", "type", Messages.get("words.party-invite"));
            return;
        }
        partyManager.denyInvite(ctx.player);
        ctx.send("info.request-denied", "type", Messages.get("words.party-invite"));
    }

    private void runLeave(CommandContext ctx) {
        Party party = partyManager.getParty(ctx.player);
        if (party == null) {
            ctx.send("error.not-in-party");
            return;
        }
        if (party.isLeader(ctx.player.getUniqueId())) {
            ctx.send("error.leader-cannot-leave");
            return;
        }
        partyManager.leaveParty(ctx.player);
        ctx.send("info.party-left");
    }

    private void runKick(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/party kick <player>");
            return;
        }
        Player target = Bukkit.getPlayer(ctx.args[1]);
        if (target == null) {
            ctx.send("error.not-found", "type", Messages.get("words.player"), "name", ctx.args[1]);
            return;
        }
        if (!partyManager.kickMember(ctx.player, target)) {
            ctx.send("error.cannot-kick");
            return;
        }
        ctx.send("info.party-kicked", "player", target.getName());
    }

    private void runDisband(CommandContext ctx) {
        if (!partyManager.disbandParty(ctx.player)) {
            ctx.send("error.leader-only");
            return;
        }
        ctx.send("info.party-disbanded");
    }

    private void runList(CommandContext ctx) {
        Party party = partyManager.getParty(ctx.player);
        if (party == null) {
            ctx.send("error.not-in-party");
            return;
        }
        ctx.send("party.list-header");
        for (java.util.UUID uuid : party.getMembers()) {
            Player member = Bukkit.getPlayer(uuid);
            String name  = member != null ? member.getName() : uuid.toString();
            ctx.send(party.isLeader(uuid) ? "party.list-leader" : "party.list-member",
                    "status", Messages.get(member != null ? "party.status-online" : "party.status-offline"),
                    "player", name);
        }
    }

    private void runChat(CommandContext ctx) {
        if (!partyManager.isInParty(ctx.player)) {
            ctx.send("error.not-in-party");
            return;
        }
        partyManager.togglePartyChat(ctx.player);
        boolean active = partyManager.hasPartyChatActive(ctx.player);
        ctx.send(active ? "party.chat-enabled" : "party.chat-disabled");
    }

    private void runDuel(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/party duel <leader name>");
            return;
        }
        if (ctx.args[1].equalsIgnoreCase("accept")) { runDuelAccept(ctx); return; }
        if (ctx.args[1].equalsIgnoreCase("deny"))   { runDuelDeny(ctx);   return; }
        if (ctx.args[1].equalsIgnoreCase("view"))   { runDuelView(ctx);   return; }

        Party myParty = partyManager.getParty(ctx.player);
        if (myParty == null) {
            ctx.send("error.not-in-party");
            return;
        }
        if (!myParty.isLeader(ctx.player.getUniqueId())) {
            ctx.send("error.leader-only");
            return;
        }

        Player targetLeader = Bukkit.getPlayer(ctx.args[1]);
        if (targetLeader == null || partyManager.getParty(targetLeader) == null) {
            ctx.send("error.target-not-in-party");
            return;
        }
        if (targetLeader.equals(ctx.player)) {
            ctx.send("error.self-target");
            return;
        }

        // Open config GUI — target is the enemy leader, enemyIsTeam = true
        DuelGui.open(ctx.player,
                PvpPlus.getInstance().getDuelManager(),
                kitManager,
                targetLeader,
                true   // enemyIsTeam — send handler will call partyManager.sendDuel
        );
    }

    private void runDuelAccept(CommandContext ctx) {
        PartyManager.PartyDuelRequest req = partyManager.acceptDuel(ctx.player);
        if (req == null) {
            ctx.send("error.no-pending", "type", Messages.get("words.party-duel"));
            return;
        }

        Party challenged = partyManager.getParty(ctx.player);
        Party challenger = req.challenger();

        partyManager.broadcastToParty(challenger, "party.duel-accepted");
        partyManager.broadcastToParty(challenged, "party.duel-accepted");

        Arena arena = req.arena() != null
                ? req.arena()
                : arenaManager.getAvailableArena().orElse(null);

        if (arena == null) {
            partyManager.broadcastToParty(challenger, "error.no-arena");
            partyManager.broadcastToParty(challenged, "error.no-arena");
            return;
        }

        List<FightTeam> teams = List.of(
                new FightTeam(Messages.getPlain("fight.team-party",
                        "player", Bukkit.getPlayer(challenger.getLeader()).getName()),
                        new ArrayList<>(challenger.getMembers())),
                new FightTeam(Messages.getPlain("fight.team-party", "player", ctx.player.getName()),
                        new ArrayList<>(challenged.getMembers()))
        );

        boolean started = fightManager.startFight(
                FightType.PARTY_DUEL, teams, arena, req.kit(), req.rounds());

        if (!started) {
            partyManager.broadcastToParty(challenger, "error.fight-start-failed");
            partyManager.broadcastToParty(challenged, "error.fight-start-failed");
        }
    }

    private void runDuelView(CommandContext ctx) {
        PartyManager.PartyDuelRequest request = partyManager.getPendingDuel(ctx.player);
        if (request == null) {
            ctx.send("error.no-pending", "type", Messages.get("words.party-duel"));
            return;
        }
        if (fightManager.isInFight(ctx.player)) {
            ctx.send("error.in-fight");
            return;
        }
        new KitViewMenu(ctx.player, request.kit(), null).open();
    }

    private void runDuelDeny(CommandContext ctx) {
        if (!partyManager.denyDuel(ctx.player)) {
            ctx.send("error.no-pending", "type", Messages.get("words.party-duel"));
            return;
        }
        ctx.send("info.request-denied", "type", Messages.get("words.party-duel"));
    }

    private void runSplit(CommandContext ctx) {
        Party party = partyManager.getParty(ctx.player);
        if (party == null) {
            ctx.send("error.not-in-party");
            return;
        }
        if (!party.isLeader(ctx.player.getUniqueId())) {
            ctx.send("error.leader-only");
            return;
        }
        if (party.size() < 2) {
            ctx.send("error.not-enough-members", "count", 2);
            return;
        }

        List<UUID> members = new ArrayList<>(party.getMembers());
        Collections.shuffle(members);
        int half = members.size() / 2;

        List<FightTeam> teams = List.of(
                new FightTeam(Messages.getPlain("fight.team-red"),  new ArrayList<>(members.subList(0, half))),
                new FightTeam(Messages.getPlain("fight.team-blue"), new ArrayList<>(members.subList(half, members.size())))
        );

        DuelGui.openForTeams(ctx.player,
                PvpPlus.getInstance().getDuelManager(),
                kitManager, teams, FightType.SPLIT);
    }

    private void runFfa(CommandContext ctx) {
        Party party = partyManager.getParty(ctx.player);
        if (party == null) {
            ctx.send("error.not-in-party");
            return;
        }
        if (!party.isLeader(ctx.player.getUniqueId())) {
            ctx.send("error.leader-only");
            return;
        }
        if (party.size() < 2) {
            ctx.send("error.not-enough-members", "count", 2);
            return;
        }

        List<FightTeam> teams = party.getMembers().stream()
                .map(uuid -> {
                    Player p = Bukkit.getPlayer(uuid);
                    String name = p != null ? p.getName() : uuid.toString().substring(0, 8);
                    return new FightTeam(name, List.of(uuid));
                })
                .collect(Collectors.toList());

        DuelGui.openForTeams(ctx.player,
                PvpPlus.getInstance().getDuelManager(),
                kitManager, teams, FightType.FFA);
    }
}
