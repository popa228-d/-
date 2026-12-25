package com.handvision.client;

import com.handvision.HandVisionMod;
import com.handvision.VisionMappings;
import com.handvision.VisionState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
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

    /** Предметы из открытых источников зрения. */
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
        // Перестраиваем чанки, только если набор видимых блоков изменился.
        boolean rebuild = restricted != VisionState.restricted || !blocks.equals(VisionState.blocks);
        VisionState.restricted = restricted;
        VisionState.blocks = Set.copyOf(blocks);
        VisionState.entities = Set.copyOf(entities);
        VisionState.items = Set.copyOf(items);
        if (rebuild) mc.levelRenderer.allChanged();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        VisionState.reset();
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor e) {
        if (!VisionState.restricted) return;
        e.setRed(0);
        e.setGreen(0);
        e.setBlue(0);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog e) {
        if (!VisionState.restricted) return;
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
