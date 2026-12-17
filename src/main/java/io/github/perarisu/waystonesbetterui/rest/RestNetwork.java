package io.github.perarisu.waystonesbetterui.rest;

import io.github.perarisu.waystonesbetterui.client.RestParticles;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class RestNetwork {
    private static final String VERSION = "1";
    static final int MAX_RINGS = 8;
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath("waystones_better_ui", "rest"), () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION), VERSION::equals);

    private RestNetwork() {}

    public record Preferences(int distance, boolean icons, boolean potionParticles) {
        static final Preferences DEFAULT = new Preferences(16, true, false);

        public Preferences {
            distance = Math.max(0, Math.min(distance, 32));
        }
    }

    public record Rings(ResourceLocation dimension, double radius, List<BlockPos> centers) {}

    public static void register() {
        CHANNEL.messageBuilder(Preferences.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((settings, out) -> out.writeByte(settings.distance()).writeBoolean(settings.icons())
                        .writeBoolean(settings.potionParticles()))
                .decoder(in -> new Preferences(in.readUnsignedByte(), in.readBoolean(), in.readBoolean()))
                .consumerMainThread((settings, context) -> {
                    ServerPlayer player = context.get().getSender();
                    if (player != null) RestAtWaystones.preferences(player, settings);
                }).add();
        CHANNEL.messageBuilder(Rings.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((rings, out) -> {
                    out.writeResourceLocation(rings.dimension());
                    out.writeDouble(rings.radius());
                    out.writeCollection(rings.centers(), FriendlyByteBuf::writeBlockPos);
                })
                .decoder(in -> new Rings(in.readResourceLocation(), in.readDouble(),
                        in.readCollection(FriendlyByteBuf.limitValue(java.util.ArrayList::new, MAX_RINGS), FriendlyByteBuf::readBlockPos)))
                .consumerMainThread((rings, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> RestParticles.receive(rings))).add();
    }

    public static boolean configure(Connection connection, Preferences preferences) {
        if (!connection.isMemoryConnection() && !CHANNEL.isRemotePresent(connection)) return false;
        CHANNEL.sendToServer(preferences);
        return true;
    }

    static void send(ServerPlayer player, double radius, List<BlockPos> centers) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Rings(player.level().dimension().location(), radius, centers));
    }
}
