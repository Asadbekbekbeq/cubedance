package com.example.cubedance.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Stored in config/cubedance.json. */
public final class DanceConfig {
    public float volume = 0.8f;
    public boolean autoThirdPerson = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("cubedance.json");
    }

    static DanceConfig load() {
        if (Files.exists(path())) {
            try (Reader in = Files.newBufferedReader(path(), StandardCharsets.UTF_8)) {
                DanceConfig config = GSON.fromJson(in, DanceConfig.class);
                if (config != null) {
                    config.volume = Math.max(0f, Math.min(1f, config.volume));
                    return config;
                }
            } catch (IOException | RuntimeException e) {
                System.err.println("[CubeDance] Could not read config, using defaults: " + e);
            }
        }
        DanceConfig config = new DanceConfig();
        config.save();
        return config;
    }

    void save() {
        try (Writer out = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
            GSON.toJson(this, out);
        } catch (IOException e) {
            System.err.println("[CubeDance] Could not save config: " + e);
        }
    }
}
