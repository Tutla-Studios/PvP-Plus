package net.tutla.pvpPlus.commandSystem;


import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.commandSystem.command.*;
import net.tutla.pvpPlus.commandSystem.command.PvpSettingsCommand;
import net.tutla.pvpPlus.arena.Arena;
import net.tutla.pvpPlus.ctml.CtmlFiles;
import net.tutla.pvpPlus.kit.Kit;
import net.tutla.pvpPlus.rating.Tier;
import net.tutla.pvpPlus.stats.LeaderboardOptions;
import net.tutla.pvpPlus.stats.StatsManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class CommandSystem {
    //private final CommandManhunt manhuntCommand = new CommandManhunt();
    PvpPlus pvpPlus;

    private final List<TutlaCommand> commands = new ArrayList<>();


    public void initialise() {
        //List<TutlaCommand> toPut = new ArrayList<>(manhuntCommand.getSubcommands());
        //toPut.addAll(commands);
        //CommandManhuntHelp.generateHelpString(toPut);
        pvpPlus = PvpPlus.getInstance();
        commands.add(new ArenaCommand(pvpPlus.getArenaManager()));
        commands.add(new KitCommand(pvpPlus.getKitManager()));
        commands.add(new KitsCommand(pvpPlus.getPlayerKits(), pvpPlus.getKitManager()));
        commands.add(new PartyCommand(pvpPlus.getPartyManager(), pvpPlus.getFightManager(), pvpPlus.getKitManager(), pvpPlus.getArenaManager()));
        commands.add(new DuelCommand(pvpPlus.getDuelManager(), pvpPlus.getFightManager(), pvpPlus.getKitManager()));
        commands.add(new QueueCommand(pvpPlus.getQueueManager(), pvpPlus.getKitManager()));
        commands.add(new RankedCommand());
        commands.add(new TierTestCommand());
        commands.add(new TierCommand());
        commands.add(new LeaveFightCommand(pvpPlus.getFightManager()));
        commands.add(new SpectateCommand(pvpPlus.getFightManager()));
        commands.add(new StatsCommand(pvpPlus.getStatsManager()));
        commands.add(new LeaderboardCommand());
        commands.add(new PvpSettingsCommand());
        commands.add(new PvpHologramsCommand(pvpPlus.getHologramManager()));
    }

    public boolean execute(CommandContext cmdParams){
        for (TutlaCommand command : commands){
            if (cmdParams.cmd.getName().equalsIgnoreCase(command.name())){
                if (!command.canUse(cmdParams.player)) {
                    cmdParams.send("error.no-permission", "permission", command.permission());
                    return true;
                }
                if (!command.run(cmdParams)){
                    command.help(cmdParams.player);
                };
            }
        }
        return false;
    }

    public List<String> tabComplete(CommandContext ctx){
        if (ctx.args.length > 0) {
            for (TutlaCommand command : commands) {
                if (command.name().equalsIgnoreCase(ctx.cmd.getName())) {
                    if (!command.canUse(ctx.player)) return Collections.emptyList();
                    int cidx = 0;
                    CommandTabAutoComplete complete = getAutoComplete(command.autocomplete, ctx, cidx);
                    if (complete != null) {
                        return generateAutoComplete(complete, ctx.args[ctx.args.length - 1], ctx.player);
                    }
                    return Collections.emptyList();
                }
            }
        }
        return Collections.emptyList();
    }

    public CommandTabAutoComplete getAutoComplete(CommandTabAutoComplete complete, CommandContext ctx, int cidx) {
        if (cidx == ctx.args.length - 1) {
            return complete;
        }

        if (complete.childAutoCompletes != null) {
            for (CommandTabAutoComplete child : complete.childAutoCompletes) {
                if (child == null) continue;
                if (child.name.equals("*") || child.name.equalsIgnoreCase(ctx.args[cidx])) { // * matches anything
                    return getAutoComplete(child, ctx, cidx + 1);
                }
            }
        }

        if (complete.value != null && !complete.value.equals("<values>")) {
            return getAutoComplete(complete, ctx, cidx + 1);
        }

        return null;
    }

    /** Server kits, and "custom" for every kit made by players. */
    private static Stream<String> statsKits(String arg) {
        return StatsManager.kitChoices().stream()
                .filter(Objects::nonNull)
                .map(kit -> kit.equals(StatsManager.CUSTOM_KIT) ? "custom" : kit)
                .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()));
    }

    public List<String> generateAutoComplete(CommandTabAutoComplete autocomplete, String arg, Player player){
        if (autocomplete.value == null || autocomplete.value.isBlank()){
            return Collections.emptyList();
        }

        switch (autocomplete.value) {
            case "<values>" -> {
                if (autocomplete.values == null) return Collections.emptyList();
                return autocomplete.values.stream()
                        .filter(s -> s.startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<player>" -> {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<arena>" -> {
                return pvpPlus.getArenaManager().getAllArenas().stream()
                        .map(Arena::getName)
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<kit>" -> {
                return pvpPlus.getKitManager().getAllKits().stream()
                        .map(Kit::getName)
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<serverkit>" -> {
                return pvpPlus.getKitManager().getServerKits().stream()
                        .map(Kit::getName)
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<tier>" -> {
                return pvpPlus.getTierManager().tiers().stream()
                        .map(Tier::id)
                        .filter(id -> id.startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<boardstat>" -> {
                return LeaderboardOptions.stats().stream()
                        .map(stat -> stat.key)
                        .filter(key -> key.startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<boardkit>" -> {
                return StatsManager.kitChoices().stream()
                        .map(LeaderboardOptions::keyOf)
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<statskit>" -> {
                return statsKits(arg).toList();
            }
            case "<player|statskit>" -> {
                return Stream.concat(
                        Bukkit.getOnlinePlayers().stream()
                                .map(Player::getName)
                                .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase())),
                        statsKits(arg)
                ).toList();
            }
            case "<ownkit>" -> {
                return pvpPlus.getPlayerKits().list(player).stream()
                        .map(Kit::getName)
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<hologram>" -> {
                return pvpPlus.getHologramManager().getAll().keySet().stream()
                        .filter(id -> id.startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<ctml>" -> {
                // The values are words of longer settings, such as "kit" after "ctml file stats"
                List<String> words = autocomplete.values == null ? List.of() : autocomplete.values;
                return Stream.of(words.stream(), CtmlFiles.list().stream(), Stream.of("clear"))
                        .flatMap(names -> names)
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<leader>" -> {
                return pvpPlus.getPartyManager().getAllPartyLeaderNames().stream()
                        .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase()))
                        .toList();
            }
            case "<subcommand|player>" -> {
                return Stream.concat(
                        Bukkit.getOnlinePlayers().stream()
                                .map(Player::getName)
                                .filter(name -> name.toLowerCase().startsWith(arg.toLowerCase())),
                        autocomplete.values.stream()
                                .filter(s -> s.startsWith(arg.toLowerCase()))
                ).toList();
            }
            default -> {return Collections.emptyList();}
        }
    }
}