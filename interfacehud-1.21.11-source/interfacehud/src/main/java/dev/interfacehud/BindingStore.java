package dev.interfacehud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Extra bindings, stored by name so entries for removed mods are kept. */
public final class BindingStore {
    private static final Logger LOG = LoggerFactory.getLogger("interfacehud");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final class Data {
        int version = 1;
        Map<String, List<String>> bindings = new TreeMap<>();
    }

    private static Data data = new Data();
    private static final Map<InputConstants.Key, List<String>> byKey = new HashMap<>();
    private static final Map<String, List<InputConstants.Key>> byName = new HashMap<>();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("interfacehud.json");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) return;
        try {
            Data read = GSON.fromJson(Files.readString(path), new TypeToken<Data>() { }.getType());
            if (read != null && read.bindings != null) data = read;
        } catch (Exception e) {
            LOG.error("Could not read {}, keeping a copy", path, e);
            try {
                Files.copy(path, path.resolveSibling("interfacehud.broken-" + System.currentTimeMillis() + ".json"));
            } catch (IOException copyError) {
                LOG.error("Backup failed", copyError);
            }
        }
        reindex();
    }

    private static void save() {
        try {
            Path path = file();
            Path temp = path.resolveSibling("interfacehud.json.tmp");
            Files.createDirectories(path.getParent());
            Files.writeString(temp, GSON.toJson(data));
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.error("Could not save bindings", e);
        }
    }

    private static void reindex() {
        byKey.clear();
        byName.clear();
        data.bindings.forEach((name, keys) -> {
            if (keys == null) return;
            for (String id : keys) {
                try {
                    InputConstants.Key key = InputConstants.getKey(id);
                    List<InputConstants.Key> list = byName.computeIfAbsent(name, n -> new ArrayList<>());
                    if (list.contains(key)) continue;
                    list.add(key);
                    byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(name);
                } catch (RuntimeException e) {
                    LOG.warn("Ignoring unknown input {} for {}", id, name);
                }
            }
        });
    }

    public static List<InputConstants.Key> extras(String name) {
        return byName.getOrDefault(name, List.of());
    }

    public static List<String> namesFor(InputConstants.Key key) {
        return byKey.getOrDefault(key, List.of());
    }

    public static void add(String name, InputConstants.Key key) {
        List<String> list = data.bindings.computeIfAbsent(name, n -> new ArrayList<>());
        if (!list.contains(key.getName())) list.add(key.getName());
        changed();
    }

    public static void remove(String name, InputConstants.Key key) {
        List<String> list = data.bindings.get(name);
        if (list == null) return;
        list.remove(key.getName());
        if (list.isEmpty()) data.bindings.remove(name);
        changed();
    }

    public static void reset(String name) {
        data.bindings.remove(name);
        changed();
    }

    public static void resetAll() {
        data.bindings.clear();
        changed();
    }

    private static void changed() {
        reindex();
        save();
    }
}
