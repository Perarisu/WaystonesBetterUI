package io.github.perarisu.waystonesbetterui.travel;

import io.github.perarisu.waystonesbetterui.client.map.MapTravelClient;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class MapTravelNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("waystones_better_ui", "map_travel"), () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION), VERSION::equals);

    private MapTravelNetwork() {}

    public enum State { AVAILABLE, BLOCKED, ARRIVED }

    public record Request(UUID requestId, UUID destination, boolean confirm) {
        private void write(FriendlyByteBuf out) {
            out.writeUUID(requestId);
            out.writeUUID(destination);
            out.writeBoolean(confirm);
        }

        private static Request read(FriendlyByteBuf in) {
            return new Request(in.readUUID(), in.readUUID(), in.readBoolean());
        }
    }

    public record Reply(UUID requestId, State state, Component message) {
        private void write(FriendlyByteBuf out) {
            out.writeUUID(requestId);
            out.writeEnum(state);
            out.writeComponent(message);
        }

        private static Reply read(FriendlyByteBuf in) {
            return new Reply(in.readUUID(), in.readEnum(State.class), in.readComponent());
        }
    }

    public static void register() {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Request::write).decoder(Request::read)
                .consumerMainThread((request, context) -> {
                    ServerPlayer player = context.get().getSender();
                    if (player != null) MapTravelService.handle(player, request);
                }).add();
        CHANNEL.messageBuilder(Reply.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Reply::write).decoder(Reply::read)
                .consumerMainThread((reply, context) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MapTravelClient.receive(reply));
                }).add();
    }

    public static boolean available(Connection connection) {
        return connection.isConnected() && (connection.isMemoryConnection() || CHANNEL.isRemotePresent(connection));
    }

    public static void request(UUID requestId, UUID target, boolean confirm) {
        CHANNEL.sendToServer(new Request(requestId, target, confirm));
    }

    static void respond(ServerPlayer player, Reply reply) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), reply);
    }
}
