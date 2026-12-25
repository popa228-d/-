package com.handvision;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Уровень хранится в данных игрока на сервере и переживает смерть. */
public final class PlayerProgress {
    private static final String KEY = "handvision_level";

    public static int getLevel(ServerPlayer p) {
        int v = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(KEY);
        return Math.max(1, Math.min(5, v));
    }

    public static void setLevel(ServerPlayer p, int level) {
        CompoundTag saved = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        saved.putInt(KEY, level);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
        Network.sync(p);
    }

    public static void unlock(ServerPlayer p, int level) {
        if (level <= getLevel(p)) return;
        setLevel(p, level);
        p.sendSystemMessage(Component.translatable("handvision.unlocked", level));
    }
}
