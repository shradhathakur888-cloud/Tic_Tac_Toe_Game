package crosswire;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/** Remembers the player's name, last host address and port between runs (file handling). */
final class Settings {
    private static final Path DIR = Paths.get(System.getProperty("user.home"), ".crosswire");
    private static final Path FILE = DIR.resolve("settings.properties");
    private static final Properties props = new Properties();

    static {
        try (InputStream in = Files.newInputStream(FILE)) {
            props.load(in);
        } catch (IOException ignored) {
            // first run or unreadable file: defaults are used
        }
    }

    private Settings() {}

    static String get(String key, String def) { return props.getProperty(key, def); }

    static void put(String key, String value) { props.setProperty(key, value); }

    static void save() {
        try {
            Files.createDirectories(DIR);
            try (OutputStream out = Files.newOutputStream(FILE)) {
                props.store(out, "CrossWire Duel settings");
            }
        } catch (IOException ignored) {
            // settings are a convenience; failing to save must never break the game
        }
    }

    /** Trims, strips control characters, collapses spaces and limits length. Returns null if empty. */
    static String cleanName(String raw) {
        if (raw == null) return null;
        String s = raw.replaceAll("\\p{Cntrl}", "").trim().replaceAll("\\s+", " ");
        if (s.length() > 14) s = s.substring(0, 14).trim();
        return s.isEmpty() ? null : s;
    }
}
