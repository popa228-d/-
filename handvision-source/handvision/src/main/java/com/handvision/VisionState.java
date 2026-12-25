package com.handvision;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** Что игрок видит прямо сейчас. Читается потоками отрисовки, поэтому volatile. */
public final class VisionState {
    public static volatile int level = 0; // 0 = сервер ещё не прислал данные
    public static volatile boolean restricted = false;
    public static volatile Set<Block> blocks = Set.of();
    public static volatile Set<EntityType<?>> entities = Set.of();
    public static volatile Set<Item> items = Set.of();
    public static long levelChangedAt = 0;

    public static void receive(int newLevel) {
        if (level != 0 && newLevel > level) levelChangedAt = System.currentTimeMillis();
        level = newLevel;
    }

    public static boolean hides(BlockState state) {
        return restricted && !state.isAir() && !blocks.contains(state.getBlock());
    }

    public static void reset() {
        level = 0;
        restricted = false;
        blocks = Set.of();
        entities = Set.of();
        items = Set.of();
        levelChangedAt = 0;
    }
}
