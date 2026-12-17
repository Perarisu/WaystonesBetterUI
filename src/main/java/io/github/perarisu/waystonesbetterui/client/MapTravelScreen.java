package io.github.perarisu.waystonesbetterui.client;

import io.github.perarisu.waystonesbetterui.travel.MapTravelNetwork;
import java.util.UUID;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WarpMode;
import net.blay09.mods.waystones.network.message.InventoryButtonMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.ForgeHooksClient;

public final class MapTravelScreen extends WaystonePanel {
    private final UUID requestId = UUID.randomUUID();
    private final IWaystone destination;
    private final Component destinationName;
    private final Component location;
    private final boolean inventoryReturn;
    private Component status = text("checking");
    private boolean available;
    private boolean checking;
    private Button confirm;

    private MapTravelScreen(IWaystone destination, boolean inventoryReturn) {
        super("confirm_travel");
        this.inventoryReturn = inventoryReturn;
        this.destination = destination;
        if (destination == null) {
            var mode = WaystonesConfig.getActive().getInventoryButtonMode();
            destinationName = mode.hasNamedTarget() ? Component.literal(mode.getNamedTarget())
                    : Component.translatable("gui.waystones.inventory.no_waystones_activated");
            location = Component.empty();
        } else {
            destinationName = WaystoneBrowserScreen.waystoneName(destination);
            location = WaystoneBrowserScreen.location(destination);
        }
    }

    static MapTravelScreen inventoryReturn(Player player) {
        IWaystone stone = PlayerWaystoneManager.getInventoryButtonWaystone(player);
        var screen = new MapTravelScreen(stone, true);
        screen.available = stone != null || WaystonesConfig.getActive().getInventoryButtonMode().hasNamedTarget();
        screen.status = text("inventory");
        if (stone != null) {
            int cost = player.getAbilities().instabuild ? 0
                    : PlayerWaystoneManager.predictExperienceLevelCost(player, stone, WarpMode.INVENTORY_BUTTON, null);
            Component fee = cost > 0 ? Component.translatable("gui.waystones_better_ui.xp", cost) : label("free");
            screen.status = Component.translatable("map.waystones_better_ui.quote", text("inventory"), fee);
        }
        return screen;
    }

    public static void open(IWaystone stone) {
        var screen = new MapTravelScreen(stone, false);
        ForgeHooksClient.pushGuiLayer(Minecraft.getInstance(), screen);
        screen.request(false);
    }

    @Override
    protected void init() {
        panel(320, 148);
        confirm = actions(text("travel"), this::travel);
        confirm.active = available;
    }

    private void travel() {
        if (inventoryReturn) {
            Balm.getNetworking().sendToServer(new InventoryButtonMessage());
            onClose();
        } else {
            request(true);
        }
    }

    private void request(boolean confirmTravel) {
        var listener = minecraft.getConnection();
        if (listener == null || !MapTravelNetwork.available(listener.getConnection())) {
            onClose();
            return;
        }
        checking = true;
        available = false;
        confirm.active = false;
        status = text("checking");
        MapTravelNetwork.request(requestId, destination.getWaystoneUid(), confirmTravel);
    }

    public void receive(MapTravelNetwork.Reply reply) {
        if (!requestId.equals(reply.requestId())) return;
        if (reply.state() == MapTravelNetwork.State.ARRIVED) {
            minecraft.setScreen(null);
            return;
        }
        checking = false;
        available = reply.state() == MapTravelNetwork.State.AVAILABLE;
        confirm.active = available;
        status = reply.message();
        minecraft.getNarrator().sayNow(status);
    }

    @Override public boolean isPauseScreen() { return inventoryReturn; }

    @Override public void onClose() {
        if (inventoryReturn) minecraft.setScreen(null);
        else ForgeHooksClient.popGuiLayer(minecraft);
    }

    private Component fittedStatus(int availableWidth) {
        if (available && font.width(status) > availableWidth && status.getContents() instanceof TranslatableContents quote
                && quote.getArgs().length == 2 && quote.getArgs()[0] instanceof Component origin) {
            Object cost = quote.getArgs()[1];
            int reserved = font.width(Component.translatable(quote.getKey(), "", cost));
            return Component.translatable(quote.getKey(), OreUiPaint.fit(font, origin.getString(), availableWidth - reserved, 1), cost);
        }
        return status;
    }

    @Override
    void renderContents(GuiGraphics graphics, int mouseX, int mouseY) {
        var icon = destination == null ? WaystoneIcons.NORMAL : WaystoneIcons.resolve(destination);
        drawPreview(graphics, icon, x + 12, y + 34);
        Component name = destinationName.copy().withStyle(net.minecraft.ChatFormatting.BOLD);
        boolean hasLocation = !location.getString().isEmpty();
        OreUiPaint.text(graphics, font, name, x + 56, y + (hasLocation ? 40 : 48), w - 68, OreUiPaint.TEXT, 1);
        OreUiPaint.text(graphics, font, location, x + 56, y + 56, w - 68, OreUiPaint.MUTED, 1);
        int statusTop = y + 80;
        int bottom = y + h - OreUiPaint.FOOTER;
        graphics.fill(x + 1, statusTop, x + w - 1, bottom, OreUiPaint.SHADOW);
        var lines = font.split(fittedStatus(w - 24), w - 24);
        int lineY = statusTop + (bottom - statusTop - Math.min(2, lines.size()) * 12) / 2 + 2;
        int statusColor = checking ? OreUiPaint.MUTED : available ? OreUiPaint.BLUE : OreUiPaint.WARNING;
        for (var line : lines) {
            if (lineY + font.lineHeight > bottom) break;
            graphics.drawString(font, line, x + 12, lineY, statusColor, false);
            lineY += 12;
        }
        if (mouseX >= x + 12 && mouseX < x + w - 12 && mouseY >= y + 34 && mouseY < bottom) {
            Component full = mouseY >= statusTop ? status : mouseY < y + 54 || !hasLocation ? name : location;
            int availableWidth = full == status ? w - 24 : w - 68;
            if (font.width(full) > availableWidth) tips.offer(full);
        }
    }

    private static Component text(String key) { return Component.translatable("map.waystones_better_ui." + key); }
}
