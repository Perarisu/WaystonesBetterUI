package io.github.perarisu.waystonesbetterui.client;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

abstract class WaystonePanel extends Screen {
    int x, y, w, h, actionsY;
    private Button held;

    WaystonePanel(String title) { super(label(title)); }
    static Component label(String key) { return Component.translatable("gui.waystones_better_ui." + key); }

    void panel(int preferredWidth, int preferredHeight) {
        w = Math.min(width - 8, preferredWidth);
        h = Math.min(height - 8, preferredHeight);
        x = (width - w) / 2;
        y = (height - h) / 2;
        actionsY = h - OreUiPaint.FOOTER + 8;
        held = null;
        closeButton(w - 25, 2, 22, label("close"), this::onClose);
    }

    Button closeButton(int dx, int dy, int size, Component caption, Runnable press) {
        return addRenderableWidget(new Button(x + dx, y + dy, size, size, caption, b -> press.run(), narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                OreUiPaint.close(g, getX(), getY(), width, height, isHoveredOrFocused());
            }
        });
    }

    Button action(int dx, int buttonWidth, Component caption, boolean primary, Runnable press) {
        return addRenderableWidget(new Button(x + dx, y + actionsY, buttonWidth, 20, caption, b -> press.run(), narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                boolean down = held == this && active;
                OreUiPaint.button(g, getX(), getY(), width, height, primary, isHoveredOrFocused(), down, active);
                int color = !active ? OreUiPaint.MUTED : primary ? OreUiPaint.INK : OreUiPaint.TEXT;
                OreUiPaint.centered(g, font, getMessage(), getX() + 4, getY() + (down ? 7 : 5), width - 8, color, 1);
            }
        });
    }

    Button icon(int dx, int dy, int size, Component caption, Supplier<ResourceLocation> texture,
                BooleanSupplier selected, Runnable press) {
        return addRenderableWidget(new Button(x + dx, y + dy, size, size, caption, b -> press.run(), narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                boolean down = held == this;
                OreUiPaint.button(g, getX(), getY(), width, height, selected.getAsBoolean(), isHoveredOrFocused(), down, active);
                WaystoneIcons.draw(g, texture.get(), getX() + (width - 16) / 2, getY() + (height - 18) / 2 + (down ? 2 : 0), 16);
            }
        });
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (getFocused() instanceof EditBox edit && !edit.isMouseOver(mx, my)) setFocused(null);
        boolean handled = super.mouseClicked(mx, my, button);
        if (handled && button == 0 && minecraft.screen == this && getFocused() instanceof Button target) held = target;
        return handled;
    }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        held = null;
        return super.mouseReleased(mx, my, button);
    }

    void background(GuiGraphics g) {
        g.fill(0, 0, width, height, OreUiPaint.SCRIM);
        OreUiPaint.panel(g, font, title, x, y, w, h, OreUiPaint.FOOTER);
    }

    @Override public boolean isPauseScreen() { return false; }
}
