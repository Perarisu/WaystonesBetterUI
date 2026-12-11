package io.github.perarisu.waystonesbetterui.client.map;

import io.github.perarisu.waystonesbetterui.travel.MapTravelNetwork;
import java.util.List;
import java.util.UUID;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.core.WaystoneTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ForgeHooksClient;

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
        if (mc.screen != map || mc.getConnection() == null) return false;
        var target = targets().stream().filter(s -> s.getWaystoneUid().equals(id)).findFirst();
        if (target.isEmpty()) return false;
        String name = target.get().getName();
        Component title = name == null || name.isBlank() ? Component.translatable("gui.waystones_better_ui.unnamed")
                : I18n.exists(name) ? Component.translatable(name) : Component.literal(name);
        var dimension = target.get().getDimension().location();
        String key = dimension.toLanguageKey("gui.waystones_better_ui.dimension");
        Component dimensionName = I18n.exists(key) ? Component.translatable(key) : Component.literal(dimension.toString());
        MapTravelScreen screen = new MapTravelScreen(id, title, dimensionName);
        ForgeHooksClient.pushGuiLayer(mc, screen);
        screen.request(false);
        return true;
    }

    public static void receive(MapTravelNetwork.Reply reply) {
        if (Minecraft.getInstance().screen instanceof MapTravelScreen screen) screen.receive(reply);
    }
}
