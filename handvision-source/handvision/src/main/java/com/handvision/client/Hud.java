package com.handvision.client;

import com.google.gson.JsonParser;
import com.handvision.VisionState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Hud {
    private static final String[] SLOTS = {"main", "off", "slot1", "slot2"};
    private static Boolean enabled;

    private static boolean enabled() {
        if (enabled == null) {
            Path file = FMLPaths.CONFIGDIR.get().resolve("handvision/client.json");
            try {
                if (Files.notExists(file)) {
                    Files.createDirectories(file.getParent());
                    Files.writeString(file, "{\n  \"hud\": true\n}\n");
                }
                enabled = JsonParser.parseString(Files.readString(file)).getAsJsonObject().get("hud").getAsBoolean();
            } catch (Exception e) {
                enabled = true;
            }
        }
        return enabled;
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        int lvl = VisionState.level;
        if (lvl == 0 || mc.player == null || mc.options.hideGui || !enabled()) return;
        Font font = mc.font;

        line(g, font, Component.literal("HAND VISION"), 6, 6, 0xFF55FFFF);
        line(g, font, Component.translatable("handvision.level", lvl,
                Component.translatable("handvision.name." + lvl)), 6, 17, 0xFFFFFFFF);
        line(g, font, Component.translatable("handvision.goal." + lvl), 6, 28, 0xFFAAAAAA);

        if (lvl < 5) {
            List<ItemStack> src = ClientEvents.sources();
            int y = g.guiHeight() - 14 - src.size() * 11;
            line(g, font, Component.translatable("handvision.open", src.size()), 6, y - 11, 0xFF55FFFF);
            for (int i = 0; i < src.size(); i++) {
                ItemStack s = src.get(i);
                Component name = s.isEmpty() ? Component.translatable("handvision.empty") : s.getHoverName();
                line(g, font, Component.translatable("handvision." + SLOTS[i], name), 6, y + i * 11, 0xFFFFFFFF);
            }
        }

        // Плавное появление и исчезновение надписи о новом уровне (3 секунды).
        long t = System.currentTimeMillis() - VisionState.levelChangedAt;
        if (t >= 0 && t < 3000) {
            float a = Math.min(1f, Math.min(t / 500f, (3000 - t) / 800f));
            int alpha = Math.max(8, (int) (a * 255));
            Component text = Component.translatable("handvision.unlocked", lvl);
            int y = g.guiHeight() / 4 + (int) ((1 - a) * 10);
            g.drawString(font, text, (g.guiWidth() - font.width(text)) / 2, y, (alpha << 24) | 0xFFD700);
        }
    }

    private static void line(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        g.fill(x - 2, y - 2, x + font.width(text) + 2, y + 9, 0x80000000);
        g.drawString(font, text, x, y, color);
    }
}
