package ace.actually.sableinbottle;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BottleConfig {
    private static final String COOLDOWN = "capture_cooldown_seconds";
    private static final int DEFAULT_SECONDS = 60;
    private static int cooldownTicks = DEFAULT_SECONDS * 20;

    private BottleConfig() {}

    static void load() {
        Path file = FMLPaths.CONFIGDIR.get().resolve("sableinbottle.json");
        try {
            cooldownTicks = loadTicks(file);
        } catch (IOException | RuntimeException ex) {
            SableInBottle.LOGGER.warn("Cannot read {}. Using a {} second capture cooldown.", file, DEFAULT_SECONDS, ex);
        }
    }

    static int loadTicks(Path file) throws IOException {
        JsonObject json = Files.exists(file)
            ? JsonParser.parseString(Files.readString(file)).getAsJsonObject() : new JsonObject();
        if (!json.has(COOLDOWN) || !json.has("max_structure_size")) {
            if (!json.has(COOLDOWN)) json.addProperty(COOLDOWN, DEFAULT_SECONDS);
            if (!json.has("max_structure_size")) {
                json.add("max_structure_size", JsonParser.parseString("[48,32,48]"));
            }
            Files.createDirectories(file.getParent());
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n");
        }
        double seconds = json.get(COOLDOWN).getAsDouble();
        if (!Double.isFinite(seconds) || seconds < 0) return DEFAULT_SECONDS * 20;
        return (int) Math.ceil(seconds * 20);
    }

    public static int cooldownTicks() {
        return cooldownTicks;
    }
}
