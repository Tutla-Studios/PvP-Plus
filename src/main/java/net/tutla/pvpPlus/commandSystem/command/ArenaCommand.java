package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.arena.ArenaManager;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.message.Messages;

import java.util.ArrayList;
import java.util.List;

public class ArenaCommand extends TutlaCommand {

    private final ArenaManager arenaManager;

    public ArenaCommand(ArenaManager arenaManager) {
        super("arena", "/arena <subcommand>", "Manage PvP arenas",
                CommandSection.SETUP,
                new CommandTabAutoComplete("arena",
                        List.of(
                                new CommandTabAutoComplete("create",   List.of(), ""),
                                new CommandTabAutoComplete("setpos1",  List.of(), ""),
                                new CommandTabAutoComplete("setpos2",  List.of(), ""),
                                new CommandTabAutoComplete("addspawn1",List.of(), ""),
                                new CommandTabAutoComplete("addspawn2",List.of(), ""),
                                new CommandTabAutoComplete("save",     List.of(), ""),
                                new CommandTabAutoComplete("cancel",   List.of(), ""),
                                new CommandTabAutoComplete("delete",   List.of(), "<arena>"),
                                new CommandTabAutoComplete("list",     List.of(), ""),
                                new CommandTabAutoComplete("restore",  List.of(), "<arena>")
                        ),
                        "<values>"
                ).setValues(List.of(
                        "create","setpos1","setpos2",
                        "addspawn1","addspawn2",
                        "save","cancel","delete","list", "restore"
                ))
        );
        this.arenaManager = arenaManager;
    }

    @Override
    public String permission() {
        return "pvpplus.command.arena";
    }

    @Override
    public boolean run(CommandContext ctx) {
        if (ctx.args.length == 0) return false;

        String sub = ctx.args[0].toLowerCase();
        switch (sub) {
            case "create"    -> runCreate(ctx);
            case "setpos1"   -> runSetPos(ctx, 1);
            case "setpos2"   -> runSetPos(ctx, 2);
            case "addspawn1" -> runAddSpawn(ctx, 1);
            case "addspawn2" -> runAddSpawn(ctx, 2);
            case "save"      -> runSave(ctx);
            case "cancel"    -> runCancel(ctx);
            case "delete"    -> runDelete(ctx);
            case "list"      -> runList(ctx);
            case "restore"   -> runRestore(ctx);
            default          -> { return false; }
        }
        return true;
    }

    // /arena create <name>
    private void runCreate(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/arena create <name>");
            return;
        }
        String name = ctx.args[1];
        if (arenaManager.isInSetup(ctx.player)) {
            ctx.send("error.setup-in-progress");
            return;
        }
        if (!arenaManager.startSetup(ctx.player, name)) {
            ctx.send("error.already-exists", "type", Messages.get("words.arena"), "name", name);
            return;
        }
        ctx.send("success.arena-created", "arena", name);
    }

    // /arena setpos1  |  /arena setpos2
    private void runSetPos(CommandContext ctx, int pos) {
        if (!arenaManager.isInSetup(ctx.player)) {
            ctx.send("error.setup-not-started");
            return;
        }
        Arena arena = arenaManager.getSetupArena(ctx.player);
        if (pos == 1) arena.setPos1(ctx.player.getLocation());
        else          arena.setPos2(ctx.player.getLocation());
        ctx.send("success.arena-position-set",
                "number", pos, "location", Messages.formatLocation(ctx.player.getLocation()));
    }

    // /arena addspawn1  |  /arena addspawn2
    private void runAddSpawn(CommandContext ctx, int team) {
        if (!arenaManager.isInSetup(ctx.player)) {
            ctx.send("error.setup-not-started");
            return;
        }
        Arena arena = arenaManager.getSetupArena(ctx.player);
        if (team == 1) arena.addTeam1Spawn(ctx.player.getLocation());
        else           arena.addTeam2Spawn(ctx.player.getLocation());
        int count = (team == 1 ? arena.getTeam1Spawns() : arena.getTeam2Spawns()).size();
        ctx.send("success.arena-spawn-added",
                "team", team, "number", count, "location", Messages.formatLocation(ctx.player.getLocation()));
    }

    // /arena save
    private void runSave(CommandContext ctx) {
        if (!arenaManager.isInSetup(ctx.player)) {
            ctx.send("error.setup-not-started");
            return;
        }
        Arena arena = arenaManager.getSetupArena(ctx.player);

        List<String> needed = new ArrayList<>();
        if (arena.getPos1() == null) needed.add("/arena setpos1");
        if (arena.getPos2() == null) needed.add("/arena setpos2");
        if (arena.getTeam1Spawns().isEmpty()) needed.add("/arena addspawn1");
        if (arena.getTeam2Spawns().isEmpty()) needed.add("/arena addspawn2");
        if (!needed.isEmpty()) {
            ctx.send("error.setup-incomplete", "needed", String.join(", ", needed));
            return;
        }

        arenaManager.saveSetup(ctx.player);
        ctx.send("success.arena-saved",
                "arena", arena.getName(), "blocks", arena.getSnapshotSize());
    }

    private void runCancel(CommandContext ctx) {
        if (!arenaManager.isInSetup(ctx.player)) {
            ctx.send("error.setup-not-started");
            return;
        }
        String name = arenaManager.getSetupArena(ctx.player).getName();
        arenaManager.cancelSetup(ctx.player);
        ctx.send("info.arena-setup-cancelled", "arena", name);
    }

    // /arena delete <name>
    private void runDelete(CommandContext ctx) {
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/arena delete <name>");
            return;
        }
        String name = ctx.args[1];
        if (!arenaManager.deleteArena(name)) {
            ctx.send("error.not-found", "type", Messages.get("words.arena"), "name", name);
            return;
        }
        ctx.send("success.deleted", "type", Messages.get("words.arena"), "name", name);
    }

    // /arena list
    private void runList(CommandContext ctx) {
        var arenas = arenaManager.getAllArenas();
        if (arenas.isEmpty()) {
            ctx.send("info.no-arenas-configured");
            return;
        }
        ctx.send("arena.list-header");
        for (Arena a : arenas) {
            ctx.send("arena.list-entry",
                    "status", Messages.get(a.isInUse() ? "arena.status-in-use" : "arena.status-free"),
                    "arena", a.getName(),
                    "spawns1", a.getTeam1Spawns().size(),
                    "spawns2", a.getTeam2Spawns().size(),
                    "configured", Messages.get(a.isFullyConfigured() ? "arena.configured" : "arena.not-configured"));
        }
    }

    // /arena restore
    private void runRestore(CommandContext ctx){
        if (ctx.args.length < 2) {
            ctx.send("error.usage", "usage", "/arena restore <name>");
            return;
        }
        String name = ctx.args[1];
        Arena arena = arenaManager.getArena(name);
        if (arena == null) {
            ctx.send("error.not-found", "type", Messages.get("words.arena"), "name", name);
            return;
        }

        arena.restoreSnapshot();
        arena.setInUse(false);

        ctx.send("success.arena-restored", "arena", name);
    }
}
