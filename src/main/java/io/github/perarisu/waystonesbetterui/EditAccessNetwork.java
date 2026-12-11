package io.github.perarisu.waystonesbetterui;

import io.github.perarisu.waystonesbetterui.client.WaystoneEditor;
import java.util.UUID;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WaystoneEditPermissions;
import net.blay09.mods.waystones.core.WaystoneManager;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Waystones omits the owner UUID from its list packets. Ask only for permission to edit this nearby stone. */
public final class EditAccessNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath("waystones_better_ui", "edit_access"), () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));

    private record Query(UUID request, UUID stone) {}
    private record Reply(UUID request, boolean allowed) {}

    private EditAccessNetwork() {}

    static void register() {
        CHANNEL.messageBuilder(Query.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((query, out) -> out.writeUUID(query.request()).writeUUID(query.stone()))
                .decoder(in -> new Query(in.readUUID(), in.readUUID()))
                .consumerMainThread((query, context) -> {
                    ServerPlayer player = context.get().getSender();
                    if (player == null) return;
                    boolean allowed = WaystoneManager.get(player.server).getWaystoneById(query.stone())
                            .filter(stone -> stone.isValid() && stone.getDimension().equals(player.serverLevel().dimension()))
                            .filter(stone -> player.distanceToSqr(Vec3.atCenterOf(stone.getPos())) <= 64)
                            .filter(stone -> PlayerWaystoneManager.mayEditWaystone(player, player.serverLevel(), stone)
                                    == WaystoneEditPermissions.ALLOW)
                            .isPresent();
                    CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Reply(query.request(), allowed));
                }).add();
        CHANNEL.messageBuilder(Reply.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((reply, out) -> out.writeUUID(reply.request()).writeBoolean(reply.allowed()))
                .decoder(in -> new Reply(in.readUUID(), in.readBoolean()))
                .consumerMainThread((reply, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> WaystoneEditor.receiveAccess(reply.request(), reply.allowed()))).add();
    }

    public static boolean request(Connection connection, UUID request, UUID stone) {
        if (!CHANNEL.isRemotePresent(connection)) return false;
        CHANNEL.sendToServer(new Query(request, stone));
        return true;
    }
}
