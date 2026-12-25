package com.handvision;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Таблица "предмет -> блоки и мобы" из config/handvision/vision_mappings.json. */
public final class VisionMappings {
    private static volatile String json = "{}";
    private static JsonObject parsed = new JsonObject();

    public static String json() { return json; }

    public static void load(String text) {
        try {
            parsed = JsonParser.parseString(text).getAsJsonObject();
            json = text;
        } catch (RuntimeException e) {
            System.err.println("[HandVision] Ошибка в vision_mappings.json: " + e.getMessage());
        }
    }

    public static void loadFromFile() {
        Path file = FMLPaths.CONFIGDIR.get().resolve("handvision/vision_mappings.json");
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, defaults(), StandardCharsets.UTF_8);
            }
            load(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            load(defaults());
        }
    }

    private static String defaults() {
        try (var in = VisionMappings.class.getResourceAsStream("/handvision_default_mappings.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "{}";
        }
    }

    /** Добавляет в наборы всё, что открывает данный предмет. */
    public static void collect(Item item, Set<Block> blocks, Set<EntityType<?>> entities) {
        if (item instanceof BlockItem) {
            blocks.addAll(byItem().getOrDefault(item, Set.of()));
            blocks.add(((BlockItem) item).getBlock());
        }
        JsonElement entry = parsed.get(BuiltInRegistries.ITEM.getKey(item).toString());
        if (entry == null || !entry.isJsonObject()) return;
        for (String id : strings(entry.getAsJsonObject(), "blocks")) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null) BuiltInRegistries.BLOCK.getOptional(rl).ifPresent(blocks::add);
        }
        for (String id : strings(entry.getAsJsonObject(), "entities")) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null) BuiltInRegistries.ENTITY_TYPE.getOptional(rl).ifPresent(entities::add);
        }
    }

    private static String[] strings(JsonObject o, String key) {
        if (!o.has(key) || !o.get(key).isJsonArray()) return new String[0];
        JsonArray a = o.getAsJsonArray(key);
        String[] out = new String[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsString();
        return out;
    }

    // Варианты блока с тем же предметом (например, настенный факел). Строится один раз.
    private static Map<Item, Set<Block>> cache;

    private static Map<Item, Set<Block>> byItem() {
        if (cache == null) {
            Map<Item, Set<Block>> map = new HashMap<>();
            for (Block b : BuiltInRegistries.BLOCK) {
                map.computeIfAbsent(b.asItem(), k -> new java.util.HashSet<>()).add(b);
            }
            cache = map;
        }
        return cache;
    }
}
