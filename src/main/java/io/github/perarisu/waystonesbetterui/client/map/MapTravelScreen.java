package io.github.perarisu.waystonesbetterui.client.map;

import io.github.perarisu.waystonesbetterui.travel.MapTravelNetwork;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ForgeHooksClient;

public final class MapTravelScreen extends Screen {
    private final UUID requestId = UUID.randomUUID();
    private final UUID destination;
    private final Component dimension;
    private Component status = text("checking");
    private boolean available;
    private Button confirm;
    private int panelWidth;

    MapTravelScreen(UUID destination, Component title, Component dimension) {
        super(title);
        this.destination = destination;
        this.dimension = dimension;
    }

    @Override protected void init() {
        panelWidth = Math.min(width - 16, 288);
        int buttonWidth = (panelWidth - 32) / 2;
        int x = (width - panelWidth) / 2 + 12;
        int y = height / 2 + 28;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(x, y, buttonWidth, 20).build());
        confirm = addRenderableWidget(Button.builder(text("travel"), b -> request(true))
                .bounds(x + buttonWidth + 8, y, buttonWidth, 20).build());
        confirm.active = available;
    }

    void request(boolean confirmTravel) {
        available = false;
        confirm.active = false;
        status = text("checking");
        MapTravelNetwork.request(requestId, destination, confirmTravel);
    }

    void receive(MapTravelNetwork.Reply reply) {
        if (!requestId.equals(reply.requestId())) return;
        if (reply.state() == MapTravelNetwork.State.ARRIVED) {
            minecraft.setScreen(null);
            return;
        }
        available = reply.state() == MapTravelNetwork.State.AVAILABLE;
        confirm.active = available;
        status = reply.message();
        minecraft.getNarrator().sayNow(status);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { ForgeHooksClient.popGuiLayer(minecraft); }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int left = (width - panelWidth) / 2, top = height / 2 - 56;
        g.fill(0, 0, width, height, 0x70000000);
        g.fill(left, top, left + panelWidth, top + 116, 0xff272b2c);
        g.drawString(font, font.substrByWidth(title, panelWidth - 24).getString(), left + 12, top + 12, 0xfffafafa);
        g.drawString(font, font.substrByWidth(dimension, panelWidth - 24).getString(), left + 12, top + 28, 0xffaab6b2);
        g.drawWordWrap(font, status, left + 12, top + 48, panelWidth - 24, 0xffd6d8d7);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static Component text(String key) { return Component.translatable("map.waystones_better_ui." + key); }
}
