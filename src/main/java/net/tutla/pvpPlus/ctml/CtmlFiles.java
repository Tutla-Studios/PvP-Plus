package net.tutla.pvpPlus.ctml;

import net.tutla.pvpPlus.PvpPlus;
import net.tutla.pvpPlus.config.ConfigSetting;
import org.bukkit.Bukkit;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.stream.Stream;

/** Finds the .ctml files. Uses no CraftyTML classes, so it is safe to call when CraftyTML isn't installed. */
public final class CtmlFiles {
    private static final String BUILT_IN = "ctml/examples/";
    private static final String EXTENSION = ".ctml";
    private static final String ROW_EXTENSION = ".row.ctml";

    public record Design(String page, String row) {}

    private CtmlFiles() {}

    public static boolean isInstalled() {
        return Bukkit.getPluginManager().isPluginEnabled("CraftyTML");
    }

    public static boolean useScreens() {
        return isInstalled() && PvpPlus.getInstance().getPluginConfig().getBoolean(ConfigSetting.CTML_SCREENS);
    }

    private static Path folder() {
        return PvpPlus.getInstance().getDataFolder().toPath().resolve("ctml");
    }

    public static void copyExamples() {
        PvpPlus plugin = PvpPlus.getInstance();
        for (CtmlPageType type : CtmlPageType.values()) {
            plugin.saveResource(BUILT_IN + type.fileName + EXTENSION, true);
            if (type.row != null) plugin.saveResource(BUILT_IN + type.fileName + ROW_EXTENSION, true);
        }
    }

    /** The file with this name in the ctml folder, or null if it doesn't exist or is outside the folder. */
    public static Path find(String name) {
        try {
            Path file = folder().resolve(name);
            if (!name.endsWith(EXTENSION) || !Files.isRegularFile(file)) return null;
            return file.toRealPath().startsWith(folder().toRealPath()) ? file : null;
        } catch (IOException | InvalidPathException e) {
            return null;
        }
    }

    public static List<String> list() {
        if (!Files.isDirectory(folder())) return List.of();
        try (Stream<Path> files = Files.list(folder())) {
            return files.filter(Files::isRegularFile)
                    .map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(EXTENSION) && !name.endsWith(ROW_EXTENSION))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            PvpPlus.getInstance().getLogger().log(Level.WARNING, "Could not list the ctml folder", e);
            return List.of();
        }
    }

    static Design builtIn(CtmlPageType type) throws IOException {
        return new Design(
                resource(type.fileName + EXTENSION),
                type.row == null ? null : resource(type.fileName + ROW_EXTENSION));
    }

    /** my-queue.ctml uses my-queue.row.ctml for its rows, or the built-in rows if there is no such file. */
    static Design custom(CtmlPageType type, String name) throws IOException {
        Path page = find(name);
        if (page == null) throw new IOException("there is no such file in " + folder());
        String row = null;
        if (type.row != null) {
            Path rowFile = find(name.substring(0, name.length() - EXTENSION.length()) + ROW_EXTENSION);
            row = rowFile != null ? Files.readString(rowFile) : resource(type.fileName + ROW_EXTENSION);
        }
        return new Design(Files.readString(page), row);
    }

    private static String resource(String name) throws IOException {
        try (InputStream in = PvpPlus.getInstance().getResource(BUILT_IN + name)) {
            if (in == null) throw new IOException("the plugin jar has no " + BUILT_IN + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
