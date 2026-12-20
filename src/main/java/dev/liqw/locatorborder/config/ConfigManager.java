package dev.liqw.locatorborder.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.liqw.locatorborder.LocatorBorder;
//~ if neoforge 'net.fabricmc.loader.api.FabricLoader' -> 'net.neoforged.fml.loading.FMLPaths'
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    //~ if neoforge 'FabricLoader.getInstance().getConfigDir()' -> 'FMLPaths.CONFIGDIR.get()'
    private static final Path PATH = FabricLoader.getInstance().getConfigDir()
            .resolve(LocatorBorder.PREFIX + ".json");

    private static volatile LocatorBorderConfig config = new LocatorBorderConfig();

    private ConfigManager() {}

    public static LocatorBorderConfig get() {
        return config;
    }

    public static void load() {
        LocatorBorderConfig loaded = null;

        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH)) {
                loaded = GSON.fromJson(reader, LocatorBorderConfig.class);
            } catch (IOException | RuntimeException e) {
                LocatorBorder.LOGGER.error("Could not read {}, using defaults", PATH.getFileName(), e);
            }
        }

        config = loaded != null ? loaded : new LocatorBorderConfig();
        save();
    }

    public static synchronized void save() {
        config.sanitize();

        try (Writer writer = Files.newBufferedWriter(PATH)) {
            GSON.toJson(config, writer);
        } catch (IOException e) {
            LocatorBorder.LOGGER.error("Could not save {}", PATH.getFileName(), e);
        }
    }
}