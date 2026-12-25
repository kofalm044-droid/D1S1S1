package com.example.client;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("silenthud.json");
    }

    public static void loadConfig() {
        try {
            Path path = configPath();
            if (!Files.exists(path)) return;
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            ExampleModClient.swapMode = parseEnum(raw, "swapMode", ExampleModClient.SwapMode.class, ExampleModClient.swapMode);
            ExampleModClient.airMode = parseEnum(raw, "airMode", ExampleModClient.AirMode.class, ExampleModClient.airMode);
            ExampleModClient.triggerMode = parseEnum(raw, "triggerMode", ExampleModClient.TriggerMode.class, ExampleModClient.triggerMode);
            ExampleModClient.airHelperEnabled = parseBool(raw, "airHelperEnabled", ExampleModClient.airHelperEnabled);
            ExampleModClient.triggerBotEnabled = parseBool(raw, "triggerBotEnabled", ExampleModClient.triggerBotEnabled);
            ExampleModClient.pearlReturnSlot = parseBool(raw, "pearlReturnSlot", ExampleModClient.pearlReturnSlot);
            ExampleModClient.hudEnabled = parseBool(raw, "hudEnabled", ExampleModClient.hudEnabled);
        } catch (Exception ignored) { }
    }

    public static void saveConfig() {
        try {
            Path path = configPath();
            Files.createDirectories(path.getParent());
            String json = "{\n"
                    + "  \"swapMode\": \"" + ExampleModClient.swapMode.name() + "\",\n"
                    + "  \"airMode\": \"" + ExampleModClient.airMode.name() + "\",\n"
                    + "  \"triggerMode\": \"" + ExampleModClient.triggerMode.name() + "\",\n"
                    + "  \"airHelperEnabled\": " + ExampleModClient.airHelperEnabled + ",\n"
                    + "  \"triggerBotEnabled\": " + ExampleModClient.triggerBotEnabled + ",\n"
                    + "  \"pearlReturnSlot\": " + ExampleModClient.pearlReturnSlot + ",\n"
                    + "  \"hudEnabled\": " + ExampleModClient.hudEnabled + "\n"
                    + "}\n";
            Files.writeString(path, json, StandardCharsets.UTF_8);
        } catch (Exception ignored) { }
    }

    private static <E extends Enum<E>> E parseEnum(String json, String key, Class<E> type, E fallback) {
        String marker = "\"" + key + "\": \"";
        int idx = json.indexOf(marker);
        if (idx < 0) return fallback;
        int start = idx + marker.length();
        int end = json.indexOf('"', start);
        if (end < 0) return fallback;
        try { return Enum.valueOf(type, json.substring(start, end)); }
        catch (IllegalArgumentException e) { return fallback; }
    }

    private static boolean parseBool(String json, String key, boolean fallback) {
        String marker = "\"" + key + "\": ";
        int idx = json.indexOf(marker);
        if (idx < 0) return fallback;
        String rest = json.substring(idx + marker.length()).trim();
        if (rest.startsWith("true")) return true;
        if (rest.startsWith("false")) return false;
        return fallback;
    }
}
