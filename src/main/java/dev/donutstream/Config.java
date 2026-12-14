package dev.donutstream;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class Config {
    public static boolean enabled = true;
    public static final Map<String, Boolean> OPTIONS = new LinkedHashMap<>();
    public static String fakeName = "Streamer";

    static {
        for (String k : new String[]{"f3", "scoreboard", "name", "coords", "money", "private"}) OPTIONS.put(k, true);
    }

    public static boolean on(String key) {
        return enabled && OPTIONS.getOrDefault(key, false);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("donutstream.properties");
    }

    public static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
        } catch (IOException e) {
            return; // first launch: keep defaults (everything hidden)
        }
        OPTIONS.replaceAll((k, v) -> Boolean.parseBoolean(p.getProperty(k, "true")));
        fakeName = p.getProperty("fakeName", fakeName);
    }

    public static void save() {
        Properties p = new Properties();
        OPTIONS.forEach((k, v) -> p.setProperty(k, v.toString()));
        p.setProperty("fakeName", fakeName);
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Donut Stream Mode");
        } catch (IOException e) {
            System.err.println("[donutstream] could not save config: " + e);
        }
    }
}
