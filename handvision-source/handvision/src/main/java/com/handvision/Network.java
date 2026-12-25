package com.handvision;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** Сервер сообщает клиенту уровень и таблицу соответствий. */
public final class Network {
    private static final int MAX = 262144;
    private static SimpleChannel channel;

    public record Sync(int level, String mappings) {}

    public static void register() {
        channel = ChannelBuilder.named(ResourceLocation.fromNamespaceAndPath(HandVisionMod.MODID, "main"))
                .simpleChannel();
        channel.messageBuilder(Sync.class)
                .direction(PacketFlow.CLIENTBOUND)
                .encoder((Sync m, FriendlyByteBuf b) -> { b.writeVarInt(m.level()); b.writeUtf(m.mappings(), MAX); })
                .decoder((FriendlyByteBuf b) -> new Sync(b.readVarInt(), b.readUtf(MAX)))
                .consumerMainThread((m, ctx) -> {
                    VisionMappings.load(m.mappings());
                    VisionState.receive(m.level());
                })
                .add();
    }

    public static void sync(ServerPlayer player) {
        channel.send(new Sync(PlayerProgress.getLevel(player), VisionMappings.json()),
                PacketDistributor.PLAYER.with(player));
    }
}
