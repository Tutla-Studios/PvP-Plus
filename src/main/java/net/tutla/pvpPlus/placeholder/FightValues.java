package net.tutla.pvpPlus.placeholder;

import net.tutla.pvpPlus.fight.Fight;
import net.tutla.pvpPlus.fight.FightTeam;
import net.tutla.pvpPlus.message.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** What placeholders show about one running fight. */
final class FightValues {
    /** These are about the player who sees them, so they don't exist for arenas. */
    static final Set<String> OWN = Set.of("score", "opponent", "opponent-score", "kills",
            "deaths", "hits", "combo", "best-combo", "dealt", "taken", "totems");

    private static final Set<String> COUNTS = Set.of("player-count", "alive-count", "spectators");
    private static final Set<String> OTHERS = Set.of("state", "type", "kit", "arena", "time", "players", "alive",
            "teams", "round", "rounds", "scores", "leader");
    private static final Pattern TEAM = Pattern.compile("team-([1-9]\\d?)-(name|players|alive|score)");

    private FightValues() {}

    /** The fight is null if there is none. Returns null if there is no such value. */
    static String read(Fight fight, UUID viewer, String value) {
        if (value.equals("active")) return Messages.getPlain("placeholders.active-" + (fight != null ? "yes" : "no"));
        Matcher team = TEAM.matcher(value);
        boolean isTeam = team.matches();
        boolean isCount = COUNTS.contains(value);
        boolean isOwn = OWN.contains(value);
        if (!isTeam && !isCount && !isOwn && !OTHERS.contains(value)) return null;
        if (fight == null) return isCount ? "0" : PlaceholderValues.none();

        String result;
        if (isTeam) result = team(fight, Integer.parseInt(team.group(1)) - 1, team.group(2));
        else if (isOwn) result = own(fight, viewer, value);
        else result = match(fight, value);
        return result == null || result.isEmpty() ? PlaceholderValues.none() : result;
    }

    private static String match(Fight fight, String value) {
        return switch (value) {
            case "state" -> word("states", fight.getState());
            case "type" -> word("types", fight.getType());
            case "kit" -> fight.getKit().getName();
            case "arena" -> fight.getArena().getName();
            case "time" -> {
                long seconds = (System.currentTimeMillis() - fight.getStarted()) / 1000;
                yield String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
            }
            case "spectators" -> String.valueOf(fight.getSpectators().size());
            case "players" -> names(fight.getAllParticipants());
            case "player-count" -> String.valueOf(fight.getAllParticipants().size());
            case "alive" -> names(alive(fight));
            case "alive-count" -> String.valueOf(alive(fight).size());
            case "teams" -> fight.getTeams().stream().map(FightTeam::getName)
                    .collect(Collectors.joining(Messages.getPlain("placeholders.versus")));
            case "round" -> String.valueOf(fight.getCurrentRound());
            case "rounds" -> String.valueOf(fight.getTotalRounds());
            case "scores" -> scores(fight.getTeams());
            case "leader" -> leader(fight.getTeams());
            default -> null;
        };
    }

    private static String team(Fight fight, int index, String value) {
        if (index >= fight.getTeams().size()) return null;
        FightTeam team = fight.getTeams().get(index);
        return switch (value) {
            case "name" -> team.getName();
            case "players" -> names(team.getMembers());
            case "alive" -> names(alive(team));
            default -> String.valueOf(team.getRoundWins());
        };
    }

    /** Null for spectators, and for what isn't known. */
    private static String own(Fight fight, UUID viewer, String value) {
        FightTeam team = viewer == null ? null : fight.getTeamOf(viewer);
        if (team == null) return null;
        return switch (value) {
            case "score" -> String.valueOf(team.getRoundWins());
            case "opponent", "opponent-score" -> {
                List<FightTeam> teams = fight.getTeams();
                if (teams.size() != 2) yield null;
                FightTeam other = teams.get(teams.get(0) == team ? 1 : 0);
                yield value.equals("opponent") ? other.getName() : String.valueOf(other.getRoundWins());
            }
            case "kills" -> String.valueOf(fight.getKillLog().getOrDefault(viewer, List.of()).size());
            default -> {
                Map<String, Object> counted = fight.getStats() == null ? Map.of() : fight.getStats().describe(viewer);
                Object number = counted.get(value);
                yield number == null ? null : number.toString();
            }
        };
    }

    private static List<UUID> alive(Fight fight) {
        return fight.getTeams().stream().flatMap(team -> alive(team).stream()).toList();
    }

    private static List<UUID> alive(FightTeam team) {
        return team.getMembers().stream().filter(uuid -> !team.isEliminated(uuid)).toList();
    }

    private static String scores(List<FightTeam> teams) {
        if (teams.size() == 2) {
            FightTeam first = teams.get(0), second = teams.get(1);
            return Messages.getPlain("placeholders.score",
                    "team1", first.getName(), "wins1", first.getRoundWins(),
                    "team2", second.getName(), "wins2", second.getRoundWins());
        }
        return teams.stream()
                .map(team -> Messages.getPlain("fight.score-entry", "team", team.getName(), "wins", team.getRoundWins()))
                .collect(Collectors.joining(Messages.getPlain("fight.score-separator")));
    }

    /** Null while several teams share the lead. */
    private static String leader(List<FightTeam> teams) {
        int most = teams.stream().max(Comparator.comparingInt(FightTeam::getRoundWins))
                .map(FightTeam::getRoundWins).orElse(0);
        List<FightTeam> leading = teams.stream().filter(team -> team.getRoundWins() == most).toList();
        return leading.size() == 1 ? leading.get(0).getName() : null;
    }

    private static String names(Collection<UUID> players) {
        return players.stream().map(Bukkit::getPlayer).filter(player -> player != null)
                .map(Player::getName).collect(Collectors.joining(", "));
    }

    private static String word(String section, Enum<?> value) {
        return Messages.getPlain("placeholders." + section + "."
                + value.name().toLowerCase(Locale.ROOT).replace('_', '-'));
    }
}
