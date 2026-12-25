package com.handvision;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/** Все условия получения уровней (только на сервере). */
public class ProgressHandler {
    private record Ignition(ServerPlayer player, ServerLevel level, BlockPos pos) {}
    private final List<Ignition> pending = new ArrayList<>();

    private static boolean done(ServerPlayer p, String id) {
        AdvancementHolder a = p.server.getAdvancements().get(ResourceLocation.parse(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (done(p, "minecraft:story/smelt_iron")) PlayerProgress.unlock(p, 2);
        if (done(p, "minecraft:end/kill_dragon")) PlayerProgress.unlock(p, 5);
        Network.sync(p);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Network.sync(p);
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Network.sync(p);
    }

    @SubscribeEvent
    public void onAdvancement(AdvancementEvent.AdvancementEarnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        String id = e.getAdvancement().id().toString();
        if (id.equals("minecraft:story/smelt_iron")) PlayerProgress.unlock(p, 2);
        if (id.equals("minecraft:end/kill_dragon")) PlayerProgress.unlock(p, 5);
    }

    @SubscribeEvent
    public void onCraft(PlayerEvent.ItemCraftedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getCrafting().is(Items.ENDER_EYE)) {
            PlayerProgress.unlock(p, 4);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof EnderDragon && e.getSource().getEntity() instanceof ServerPlayer p) {
            PlayerProgress.unlock(p, 5);
        }
    }

    // Портал: запоминаем щелчок огнивом и в конце тика смотрим, появился ли портал.
    @SubscribeEvent
    public void onIgnite(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getFace() == null) return;
        ItemStack stack = e.getItemStack();
        if (!stack.is(Items.FLINT_AND_STEEL) && !stack.is(Items.FIRE_CHARGE)) return;
        ServerLevel level = p.serverLevel();
        BlockPos pos = e.getPos().relative(e.getFace());
        if (!hasPortal(level, pos)) pending.add(new Ignition(p, level, pos));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent.Post e) {
        for (Ignition i : pending) {
            if (hasPortal(i.level(), i.pos())) PlayerProgress.unlock(i.player(), 3);
        }
        pending.clear();
    }

    private static boolean hasPortal(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (level.getBlockState(p).is(Blocks.NETHER_PORTAL)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("handvision")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("level")
                        .then(Commands.argument("value", IntegerArgumentType.integer(1, 5))
                                .executes(c -> {
                                    PlayerProgress.setLevel(c.getSource().getPlayerOrException(),
                                            IntegerArgumentType.getInteger(c, "value"));
                                    return 1;
                                })))
                .then(Commands.literal("reload")
                        .executes(c -> {
                            VisionMappings.loadFromFile();
                            c.getSource().getServer().getPlayerList().getPlayers().forEach(Network::sync);
                            return 1;
                        })));
    }
}
