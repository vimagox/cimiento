package com.example.app;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Properties;

/**
 * The app's settings, in one file in the app's folder: settings.properties. A missing or unreadable file means the
 * defaults. The folder is the system's place for an app's settings, or the {@code app.home} system property.
 */
public final class Settings {

    /** Show the splash screen at start. */
    public static final String SPLASH = "splash";
    /** The language of the app's words, as a language tag; empty for the system's. */
    public static final String LANGUAGE = "language";
    /** The theme, one of {@link Themes#THEMES}. */
    public static final String THEME = "theme";
    /** Huella's recording bar on its shortcut: off until the person turns it on. */
    public static final String RECORDING_BAR = "recording.bar";
    /** Huella's control, which lets tools on this computer run steps in the app: off until the person allows it. */
    public static final String RECORDING_TOOLS = "recording.tools";

    private final Path file;
    private final Properties values = new Properties();

    private Settings(Path folder) {
        this.file = folder.resolve("settings.properties");
    }

    /** Reads the settings in {@code folder}. */
    public static Settings load(Path folder) {
        Settings s = new Settings(folder);
        if (Files.isRegularFile(s.file)) {
            try (Reader in = Files.newBufferedReader(s.file, StandardCharsets.UTF_8)) {
                s.values.load(in);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("Settings not read, the defaults are used: " + e);
            }
        }
        return s;
    }

    /** The folder for the app's own files: {@code app.home}, else the system's place for them. */
    public static Path folder(AppInfo app) {
        String home = System.getProperty("app.home");
        if (home != null && !home.isEmpty()) return Paths.get(home);
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        Path user = Paths.get(System.getProperty("user.home"));
        if (os.contains("mac")) return user.resolve("Library").resolve("Application Support").resolve(app.name());
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            return (appData != null ? Paths.get(appData) : user.resolve("AppData").resolve("Roaming")).resolve(app.name());
        }
        String config = System.getenv("XDG_CONFIG_HOME");
        Path base = config != null && !config.isEmpty() ? Paths.get(config) : user.resolve(".config");
        return base.resolve(app.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-"));
    }

    public String get(String key, String otherwise) {
        return values.getProperty(key, otherwise);
    }

    public boolean get(String key, boolean otherwise) {
        String v = values.getProperty(key);
        return v == null ? otherwise : Boolean.parseBoolean(v);
    }

    public double get(String key, double otherwise) {
        try {
            String v = values.getProperty(key);
            return v == null ? otherwise : Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    public void set(String key, Object value) {
        if (value == null) values.remove(key);
        else values.setProperty(key, String.valueOf(value));
    }

    /** Writes the settings: to a new file first, then in place of the old one, so a failed write loses nothing. */
    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Path next = file.resolveSibling(file.getFileName() + ".new");
            try (Writer out = Files.newBufferedWriter(next, StandardCharsets.UTF_8)) {
                values.store(out, null);
            }
            Files.move(next, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
