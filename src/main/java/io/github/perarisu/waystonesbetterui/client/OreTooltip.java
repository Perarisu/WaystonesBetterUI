package io.github.perarisu.waystonesbetterui.client;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

final class OreTooltip {
    private Component pending;
    private AbstractWidget anchor;
    private Object previous;
    private long start;

    void offer(Component text) {
        offer(null, text);
    }

    void offer(AbstractWidget widget, Component text) {
        anchor = widget;
        pending = text;
    }

    void render(GuiGraphics graphics, Font font, int width, int height, int mouseX, int mouseY, boolean enabled) {
        Component message = pending;
        pending = null;
        if (!enabled || message == null) {
            previous = anchor = null;
            return;
        }
        Object target = anchor == null ? message.getString() : anchor;
        if (!target.equals(previous)) {
            previous = target;
            start = Util.getMillis();
        }
        if (Util.getMillis() - start < 500) return;
        int pivot = anchor == null ? mouseX : anchor.getX() + anchor.getWidth() / 2;
        int above = anchor == null ? mouseY : anchor.getY();
        int below = anchor == null ? mouseY : above + anchor.getHeight();
        int wrap = Math.min(width - 24, 176);
        var lines = font.split(message, wrap);
        if (lines.size() > 4) lines = font.split(message, width - 24);
        int boxWidth = Math.max(32, lines.stream().mapToInt(font::width).max().orElse(0) + 16);
        int boxHeight = lines.size() * 12 + 8;
        int left = Mth.clamp(pivot - boxWidth / 2, 4, width - boxWidth - 4);
        boolean upwards = above - boxHeight >= 10;
        int top = upwards ? above - boxHeight - 6 : Math.min(below + 6, height - boxHeight - 4);
        int arrow = Mth.clamp(pivot, left + 6, left + boxWidth - 6);
        graphics.flush();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0, 0, 600);
            OreUiPaint.frame(graphics, left, top, boxWidth, boxHeight, OreUiPaint.INSET_BLUE);
            for (int step = 0; step < 4; step++) {
                int edge = upwards ? top + boxHeight - 1 + step : top - step;
                graphics.fill(arrow - 4 + step, edge, arrow + 4 - step, edge + 1, OreUiPaint.BORDER);
                if (step < 3) graphics.fill(arrow - 3 + step, edge, arrow + 3 - step, edge + 1, OreUiPaint.INSET_BLUE);
            }
            for (int row = 0; row < lines.size(); row++) {
                graphics.drawString(font, lines.get(row), left + 8, top + 6 + row * 12, OreUiPaint.TEXT, false);
            }
        } finally {
            graphics.pose().popPose();
        }
    }
}
