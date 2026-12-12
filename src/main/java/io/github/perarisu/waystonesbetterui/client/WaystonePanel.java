package io.github.perarisu.waystonesbetterui.client;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

abstract class WaystonePanel extends Screen {
    private final OreButton.Press press = new OreButton.Press(this);
    int x, y, w, h, actionsY;
    private float contentScale = 1;
    private int logicalWidth, logicalHeight;
    private List<FormattedCharSequence> tooltipLines;
    private ClientTooltipPositioner tooltipPositioner;

    WaystonePanel(String title) { super(label(title)); }
    static Component label(String key) { return Component.translatable("gui.waystones_better_ui." + key); }

    void panel(int preferredWidth, int preferredHeight) {
        // Forced Unicode can round the GUI scale up past Minecraft's usual 320 x 240 minimum.
        contentScale = Math.min(1f, Math.min(Math.max(1, width) / 320f, Math.max(1, height) / 240f));
        logicalWidth = Math.round(Math.max(1, width) / contentScale);
        logicalHeight = Math.round(Math.max(1, height) / contentScale);
        w = Math.min(logicalWidth - 16, preferredWidth);
        h = Math.min(logicalHeight - 16, preferredHeight);
        x = (logicalWidth - w) / 2;
        y = (logicalHeight - h) / 2;
        actionsY = h - (OreUiPaint.FOOTER + OreUiPaint.CONTROL) / 2;
        press.cancel();
        tooltipLines = null;
        closeButton(w - 20, 4, 16, label("close"), this::onClose);
    }

    public float contentScale() { return contentScale; }

    Button closeButton(int dx, int dy, int size, Component caption, Runnable press) {
        return addRenderableWidget(new OreButton(this.press, OreButton.Kind.CLOSE, x + dx, y + dy, size, size, caption, press));
    }

    Button actions(Component caption, Runnable submit) {
        int half = (w - 2 * OreUiPaint.PADDING - 4) / 2;
        action(OreUiPaint.PADDING, half, label("cancel"), false, this::onClose);
        return action(w - OreUiPaint.PADDING - half, half, caption, true, submit);
    }

    Button action(int dx, int buttonWidth, Component caption, boolean primary, Runnable press) {
        return addRenderableWidget(new OreButton(this.press, primary ? OreButton.Kind.PRIMARY : OreButton.Kind.SECONDARY,
                x + dx, y + actionsY, buttonWidth, OreUiPaint.CONTROL, caption, press));
    }

    Button icon(int dx, int dy, int size, Component caption, Supplier<ResourceLocation> texture,
                BooleanSupplier isSelected, Runnable press) {
        return addRenderableWidget(new OreButton(this.press, OreButton.Kind.TILE, x + dx, y + dy, size, size, caption, press) {
            @Override public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                selected = isSelected.getAsBoolean();
                super.renderWidget(graphics, mouseX, mouseY, partialTick);
            }

            @Override void renderIcon(GuiGraphics graphics, int centerX, int centerY, int color) {
                int side = size >= 36 ? 32 : 16;
                WaystoneIcons.draw(graphics, texture.get(), centerX - side / 2, centerY - side / 2, side);
                if (selected) graphics.fill(centerX - 4, getY() + height - 4, centerX + 4, getY() + height - 3, OreUiPaint.INK);
            }
        });
    }

    @Override public final boolean mouseClicked(double mx, double my, int button) {
        return panelClicked(mx / contentScale, my / contentScale, button);
    }

    boolean panelClicked(double mx, double my, int button) {
        if (getFocused() instanceof EditBox edit && !edit.isMouseOver(mx, my)) setFocused(null);
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (press.release(mx / contentScale, my / contentScale, button)) return true;
        return super.mouseReleased(mx / contentScale, my / contentScale, button);
    }

    @Override public final void mouseMoved(double mx, double my) {
        super.mouseMoved(mx / contentScale, my / contentScale);
    }

    @Override public final boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return panelDragged(mx / contentScale, my / contentScale, button, dx / contentScale, dy / contentScale);
    }

    boolean panelDragged(double mx, double my, int button, double dx, double dy) {
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override public final boolean mouseScrolled(double mx, double my, double delta) {
        return panelScrolled(mx / contentScale, my / contentScale, delta);
    }

    boolean panelScrolled(double mx, double my, double delta) {
        return super.mouseScrolled(mx, my, delta);
    }

    // Screen.renderWithTooltip normally draws after the panel transform has been popped.
    @Override public void setTooltipForNextRenderPass(List<FormattedCharSequence> lines,
                                                      ClientTooltipPositioner positioner, boolean replace) {
        if (contentScale == 1) {
            super.setTooltipForNextRenderPass(lines, positioner, replace);
        } else if (tooltipLines == null || replace) {
            tooltipLines = lines;
            tooltipPositioner = positioner;
        }
    }

    @Override public final void render(GuiGraphics g, int mouseX, int mouseY, float dt) {
        int mx = (int) Math.floor(mouseX / contentScale);
        int my = (int) Math.floor(mouseY / contentScale);
        if (!minecraft.isWindowActive() || minecraft.screen != this) press.cancel();
        if (minecraft.screen != this) mx = my = -1;
        if (minecraft.screen == this) g.fill(0, 0, width, height, OreUiPaint.SCRIM);
        g.pose().pushPose();
        try {
            g.pose().scale(contentScale, contentScale, 1);
            OreUiPaint.panel(g, font, title, x, y, w, h, OreUiPaint.FOOTER);
            renderContents(g, mx, my);
            super.render(g, mx, my, dt);
            if (tooltipLines != null) {
                g.renderTooltip(font, tooltipLines, (screenWidth, screenHeight, px, py, tw, th) ->
                        tooltipPositioner.positionTooltip(logicalWidth, logicalHeight, px, py, tw, th), mx, my);
                tooltipLines = null;
            }
        } finally {
            g.pose().popPose();
        }
    }

    abstract void renderContents(GuiGraphics g, int mx, int my);

    @Override public boolean isPauseScreen() { return false; }
}
