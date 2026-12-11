package io.github.perarisu.waystonesbetterui.client;

import io.github.perarisu.waystonesbetterui.travel.MapTravelNetwork;
import java.util.UUID;
import net.blay09.mods.waystones.api.IWaystone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.client.ForgeHooksClient;

public final class MapTravelScreen extends WaystonePanel {
    private final UUID requestId = UUID.randomUUID();
    private final IWaystone destination;
    private final Component destinationName;
    private final Component location;
    private Component status = text("checking");
    private boolean available;
    private Button confirm;

    private MapTravelScreen(IWaystone destination) {
        super("confirm_travel");
        this.destination = destination;
        destinationName = WaystoneBrowserScreen.waystoneName(destination);
        var position = destination.getPos();
        location = WaystoneBrowserScreen.dimensionName(destination.getDimension().location().toString()).copy()
                .append(" · " + position.getX() + ", " + position.getY() + ", " + position.getZ());
    }

    public static void open(IWaystone stone) {
        var screen = new MapTravelScreen(stone);
        ForgeHooksClient.pushGuiLayer(Minecraft.getInstance(), screen);
        screen.request(false);
    }

    @Override
    protected void init() {
        panel(316, 124);
        action(w - 21, 3, 17, 16, Component.literal("×"), false, this::onClose);
        int buttonWidth = (w - 28) / 2;
        action(10, h - 24, buttonWidth, 18, label("cancel"), false, this::onClose);
        confirm = action(w - buttonWidth - 10, h - 24, buttonWidth, 18, text("travel"), true, () -> request(true));
        confirm.active = available;
    }

    private void request(boolean confirmTravel) {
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
        available = reply.state() == MapTravelNetwork.State.AVAILABLE;
        confirm.active = available;
        status = reply.message();
        minecraft.getNarrator().sayNow(status);
    }

    @Override public void onClose() { ForgeHooksClient.popGuiLayer(minecraft); }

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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        background(graphics);
        WaystoneIcons.draw(graphics, WaystoneIcons.resolve(destination), x + 12, y + 31, 32);
        OreUiPaint.text(graphics, font, destinationName, x + 52, y + 36, w - 64, OreUiPaint.TEXT, 1.1f);
        OreUiPaint.text(graphics, font, location, x + 52, y + 51, w - 64, OreUiPaint.MUTED, 0.9f);
        graphics.drawWordWrap(font, fittedStatus(w - 24), x + 12, y + 70, w - 24, available ? OreUiPaint.BLUE : OreUiPaint.TEXT);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (mouseX >= x + 12 && mouseX < x + w - 12 && mouseY >= y + 31 && mouseY < y + 92) {
            if (mouseY < y + 48 && OreUiPaint.textWidth(font, destinationName, 1.1f) > w - 64) {
                graphics.renderTooltip(font, destinationName, mouseX, mouseY);
            } else if (mouseY >= y + 68 && font.width(status) > w - 24) {
                graphics.renderTooltip(font, font.split(status, w - 24), mouseX, mouseY);
            }
        }
    }

    private static Component text(String key) { return Component.translatable("map.waystones_better_ui." + key); }
}
