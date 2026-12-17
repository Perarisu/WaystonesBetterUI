package io.github.perarisu.waystonesbetterui.client.map;

import io.github.perarisu.waystonesbetterui.client.MapTravelScreen;
import io.github.perarisu.waystonesbetterui.travel.MapTravelNetwork;
import java.util.List;
import java.util.UUID;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.core.WaystoneTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class MapTravelClient {
    private MapTravelClient() {}

    public static List<IWaystone> targets() {
        var player = Minecraft.getInstance().player;
        if (player == null) return List.of();
        return WaystonesAPI.getActivatedWaystones(player).stream()
                .filter(s -> s.isValid() && WaystoneTypes.WAYSTONE.equals(s.getWaystoneType())).toList();
    }

    public static boolean select(UUID id, Screen map) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != map || mc.getConnection() == null
                || !MapTravelNetwork.available(mc.getConnection().getConnection())) return false;
        var target = targets().stream().filter(s -> s.getWaystoneUid().equals(id)).findFirst();
        if (target.isEmpty()) return false;
        MapTravelScreen.open(target.get());
        return true;
    }

    public static void receive(MapTravelNetwork.Reply reply) {
        if (Minecraft.getInstance().screen instanceof MapTravelScreen screen) screen.receive(reply);
    }
}
