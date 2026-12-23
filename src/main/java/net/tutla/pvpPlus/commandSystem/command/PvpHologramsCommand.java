package net.tutla.pvpPlus.commandSystem.command;

import net.tutla.pvpPlus.commandSystem.*;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.hologram.HologramManager;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Location;

import java.util.List;

public class PvpHologramsCommand extends TutlaCommand {

    private final HologramManager hologramManager;

    public PvpHologramsCommand(HologramManager hologramManager) {
        super("pvpholograms", "/pvpholograms <create|move|remove> <id> | /pvpholograms list",
                "Manage queue holograms", CommandSection.SETUP,
                new CommandTabAutoComplete("pvpholograms",
                        List.of(
                                new CommandTabAutoComplete("create", List.of(), ""),
                                new CommandTabAutoComplete("move",   List.of(), "<hologram>"),
                                new CommandTabAutoComplete("remove", List.of(), "<hologram>"),
                                new CommandTabAutoComplete("list",   List.of(), "")
                        ),
                        "<values>"
                ).setValues(List.of("create", "move", "remove", "list")));
        this.hologramManager = hologramManager;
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

        String id = ctx.args[1].toLowerCase();
        switch (sub) {
            case "create" -> runCreate(ctx, id);
            case "move"   -> runMove(ctx, id);
            case "remove" -> runRemove(ctx, id);
            default       -> { return false; }
        }
        return true;
    }

    private void runCreate(CommandContext ctx, String id) {
        if (!id.matches("[a-z0-9_-]+")) {
            ctx.send("error.invalid-value", "value", id, "expected", "a-z 0-9 _ -");
            return;
        }
        if (hologramManager.exists(id)) {
            ctx.send("error.already-exists", "type", Messages.get("words.hologram"), "name", id);
            return;
        }
        sendResult(ctx, hologramManager.put(id, inFrontOf(ctx)), "success.hologram-created", id);
    }

    private void runMove(CommandContext ctx, String id) {
        if (isMissing(ctx, id)) return;
        sendResult(ctx, hologramManager.put(id, inFrontOf(ctx)), "success.hologram-moved", id);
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
        holograms.forEach((id, at) -> ctx.send("hologram.list-entry",
                "hologram", id,
                "location", String.format("%.1f, %.1f, %.1f", at.x(), at.y(), at.z()),
                "world", at.world()));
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
