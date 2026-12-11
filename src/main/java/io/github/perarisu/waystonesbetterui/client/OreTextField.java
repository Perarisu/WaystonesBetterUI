package io.github.perarisu.waystonesbetterui.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

final class OreTextField extends EditBox {
    private final Font font;
    private final int left, top, boxWidth, boxHeight;
    private final boolean search;

    OreTextField(Font font, int left, int top, int width, int height, Component caption, boolean search) {
        super(font, left + (search ? 18 : 4), top + (height - 8) / 2,
                width - (search ? 38 : 8), 9, caption);
        this.font = font;
        this.left = left;
        this.top = top;
        this.boxWidth = width;
        this.boxHeight = height;
        this.search = search;
        setBordered(false);
        setTextColor(OreUiPaint.TEXT);
    }

    @Override public boolean isMouseOver(double x, double y) {
        return active && visible && x >= left && x < left + boxWidth - (search ? 18 : 0)
                && y >= top && y < top + boxHeight;
    }

    @Override protected boolean clicked(double x, double y) { return isMouseOver(x, y); }

    @Override public void onClick(double x, double y) {
        super.onClick(Mth.clamp(x, getX(), getX() + getWidth()), y);
    }

    @Override public void renderWidget(GuiGraphics graphics, int mx, int my, float partialTick) {
        int right = left + boxWidth;
        int bottom = top + boxHeight;
        graphics.fill(left, top, right, bottom, OreUiPaint.BORDER);
        graphics.fill(left + 1, top + 2, right - 1, bottom - 1, OreUiPaint.SHADOW);
        graphics.fill(left, bottom - 1, right, bottom, OreUiPaint.HIGHLIGHT);
        if (isFocused() || isMouseOver(mx, my)) {
            graphics.renderOutline(left, top, boxWidth, boxHeight, isFocused() ? OreUiPaint.TEXT : OreUiPaint.MUTED);
        }
        if (search) {
            int iconX = left + 5;
            int iconY = getY();
            graphics.renderOutline(iconX, iconY, 6, 6, OreUiPaint.MUTED);
            graphics.fill(iconX + 5, iconY + 5, iconX + 7, iconY + 7, OreUiPaint.MUTED);
            graphics.fill(iconX + 6, iconY + 6, iconX + 8, iconY + 8, OreUiPaint.MUTED);
            if (getValue().isEmpty()) {
                int caret = isFocused() ? font.width("_") + 2 : 0;
                OreUiPaint.text(graphics, font, getMessage(), getX() + caret, getY(), getWidth() - caret, OreUiPaint.MUTED, 1);
            }
        }
        super.renderWidget(graphics, mx, my, partialTick);
    }
}
