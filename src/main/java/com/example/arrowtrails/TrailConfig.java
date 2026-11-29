package com.example.arrowtrails;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class TrailConfig {
    public enum Filter {
        ALL("All arrows"), RAILGUN_ONLY("Railgun only"), NOT_RAILGUN("Not railgun");

        public final String label;

        Filter(String label) { this.label = label; }
    }

    public boolean enabled = true;
    public int color = 0xFF0000;
    public int seconds = 5;
    public Filter filter = Filter.ALL;
    /** Blocks per tick. A full bow is about 3.0 and a crossbow about 3.15. */
    public double railgunSpeed = 3.5;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("arrowtrails.json");

    public static TrailConfig load() {
        try {
            if (Files.exists(FILE)) {
                TrailConfig c = GSON.fromJson(Files.readString(FILE), TrailConfig.class);
                if (c != null) {
                    if (c.filter == null) c.filter = Filter.ALL;
                    return c;
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[ArrowTrails] Could not read config: " + e);
        }
        return new TrailConfig();
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[ArrowTrails] Could not save config: " + e);
        }
    }
}
