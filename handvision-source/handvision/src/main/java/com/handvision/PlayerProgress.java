package com.handvision;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Уровень хранится в данных игрока на сервере и переживает смерть. */
@Mod.EventBusSubscriber(modid = HandVisionMod.MODID)
public final class PlayerProgress {
    private static final String KEY = "handvision_level";

    public static int getLevel(ServerPlayer p) {
        int v = p.getPersistentData().getInt(KEY);
        return Math.max(1, Math.min(5, v));
    }

    public static void setLevel(ServerPlayer p, int level) {
        p.getPersistentData().putInt(KEY, level);
        Network.sync(p);
    }

    public static void unlock(ServerPlayer p, int level) {
        if (level <= getLevel(p)) return;
        setLevel(p, level);
        p.sendSystemMessage(Component.translatable("handvision.unlocked", level));
    }

    // После смерти игрок создаётся заново: переносим уровень со старого на нового.
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        int level = e.getOriginal().getPersistentData().getInt(KEY);
        e.getEntity().getPersistentData().putInt(KEY, level);
    }
}
