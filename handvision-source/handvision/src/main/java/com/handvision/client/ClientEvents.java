package com.handvision.client;

import com.handvision.HandVisionMod;
import com.handvision.VisionMappings;
import com.handvision.VisionState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = HandVisionMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static Set<Block> pending = Set.of();
    private static int wait = 0;

    public static List<ItemStack> sources() {
        var p = Minecraft.getInstance().player;
        List<ItemStack> list = new ArrayList<>();
        if (p == null) return list;
        int lvl = VisionState.level;
        list.add(p.getMainHandItem());
        if (lvl >= 2) list.add(p.getOffhandItem());
        if (lvl >= 3) list.add(p.getInventory().getItem(0));
        if (lvl >= 4) list.add(p.getInventory().getItem(1));
        return list;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        boolean restricted = VisionState.level >= 1 && VisionState.level < 5 && !mc.player.isSpectator();
        Set<Block> blocks = new HashSet<>();
        Set<EntityType<?>> entities = new HashSet<>();
        Set<Item> items = new HashSet<>();
        if (restricted) {
            for (ItemStack s : sources()) {
                if (s.isEmpty()) continue;
                items.add(s.getItem());
                VisionMappings.collect(s.getItem(), blocks, entities);
            }
        }
        VisionState.entities = Set.copyOf(entities);
        VisionState.items = Set.copyOf(items);

        if (restricted != VisionState.restricted) {
            VisionState.restricted = restricted;
            VisionState.blocks = Set.copyOf(blocks);
            mc.levelRenderer.allChanged();
        } else if (blocks.equals(VisionState.blocks)) {
            pending = VisionState.blocks;
        } else if (!blocks.equals(pending)) {
            pending = Set.copyOf(blocks);
            wait = 0;
        } else if (++wait >= 3) {
            Set<Block> changed = new HashSet<>(VisionState.blocks);
            changed.addAll(pending);
            Set<Block> same = new HashSet<>(VisionState.blocks);
            same.retainAll(pending);
            changed.removeAll(same);
            VisionState.blocks = pending;
            refresh(mc, changed);
        }
    }

    /** Обновляет только участки, где есть появившиеся или исчезнувшие блоки. */
    private static void refresh(Minecraft mc, Set<Block> changed) {
        Set<Long> dirty = new HashSet<>();
        int radius = mc.options.getEffectiveRenderDistance();
        var center = mc.player.chunkPosition();
        for (int x = center.x - radius; x <= center.x + radius; x++) {
            for (int z = center.z - radius; z <= center.z + radius; z++) {
                LevelChunk chunk = mc.level.getChunk(x, z);
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    if (sections[i].hasOnlyAir() || !sections[i].maybeHas(state ->
                            changed.contains(state.getBlock())
                            || changed.contains(state.getFluidState().createLegacyBlock().getBlock()))) continue;
                    int y = chunk.getSectionYFromSectionIndex(i);
                    dirty.add(SectionPos.asLong(x, y, z));
                    dirty.add(SectionPos.asLong(x + 1, y, z));
                    dirty.add(SectionPos.asLong(x - 1, y, z));
                    dirty.add(SectionPos.asLong(x, y + 1, z));
                    dirty.add(SectionPos.asLong(x, y - 1, z));
                    dirty.add(SectionPos.asLong(x, y, z + 1));
                    dirty.add(SectionPos.asLong(x, y, z - 1));
                }
            }
        }
        for (long pos : dirty) {
            mc.levelRenderer.setSectionDirty(SectionPos.x(pos), SectionPos.y(pos), SectionPos.z(pos));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        VisionState.reset();
        pending = Set.of();
    }

    // Цвет горизонта, как в обычном Minecraft.
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor e) {
        var level = Minecraft.getInstance().level;
        if (!VisionState.restricted || level == null) return;
        if (level.dimension() == Level.NETHER) {
            int c = level.getBiome(e.getCamera().getBlockPosition()).value().getFogColor();
            setColor(e, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
        } else if (level.dimension() == Level.END) {
            setColor(e, 0.09f, 0.07f, 0.09f);
        } else {
            double angle = level.getTimeOfDay((float) e.getPartialTick()) * Math.PI * 2;
            float day = (float) Math.max(0, Math.min(1, Math.cos(angle) * 2 + 0.5));
            float k = day * 0.94f + 0.06f;
            setColor(e, 0.753f * k, 0.847f * k, day * 0.91f + 0.09f);
        }
    }

    private static void setColor(ViewportEvent.ComputeFogColor e, float r, float g, float b) {
        e.setRed(r);
        e.setGreen(g);
        e.setBlue(b);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog e) {
        if (!VisionState.restricted || e.getMode() == FogRenderer.FogMode.FOG_SKY) return;
        e.setNearPlaneDistance(4096);
        e.setFarPlaneDistance(8192);
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOutline(RenderHighlightEvent.Block e) {
        var level = Minecraft.getInstance().level;
        if (level != null && VisionState.hides(level.getBlockState(e.getTarget().getBlockPos()))) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInsideBlock(RenderBlockScreenEffectEvent e) {
        if (VisionState.hides(e.getBlockState())) e.setCanceled(true);
    }
}
