package ru.bigwarp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

final class Points {
    record Point(String name, double x, double y, double z, String dim) {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bigwarp.json");
    static Map<Integer, Point> slots = new HashMap<>();

    static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Map<Integer, Point> m = GSON.fromJson(Files.readString(FILE),
                    new TypeToken<HashMap<Integer, Point>>() {}.getType());
            if (m != null) slots = m;
        } catch (Exception e) {
            // битый файл сохраняем копией, чтобы не потерять точки
            try { Files.copy(FILE, FILE.resolveSibling("bigwarp.broken.json"), StandardCopyOption.REPLACE_EXISTING); }
            catch (Exception ignored) {}
        }
    }

    static void save() {
        try { Files.writeString(FILE, GSON.toJson(slots)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
