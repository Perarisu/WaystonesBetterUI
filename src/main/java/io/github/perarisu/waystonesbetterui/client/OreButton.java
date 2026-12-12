package io.github.perarisu.waystonesbetterui.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

class OreButton extends Button {
    enum Kind {
        SECONDARY, PRIMARY, DANGER, CLOSE, TAB, COMMAND, REMOVE, STAR, MORE, PREVIOUS, NEXT, TILE
    }

    static final class Press {
        private final Screen owner;
        private OreButton target;

        Press(Screen owner) {
            this.owner = owner;
        }

        void cancel() {
            target = null;
            owner.setDragging(false);
        }

        boolean release(double mouseX, double mouseY, int button) {
            if (button != 0 || target == null) return false;
            OreButton pressed = target;
            cancel();
            if (owner == Minecraft.getInstance().screen && owner.getFocused() == pressed && pressed.isMouseOver(mouseX, mouseY)) {
                pressed.onPress();
            }
            return true;
        }
    }

    private final Press press;
    final Kind kind;
    boolean selected;

    OreButton(Press press, Kind kind, int left, int top, int width, int height, Component caption, Runnable action) {
        super(left, top, width, height, caption, button -> action.run(), DEFAULT_NARRATION);
        this.press = press;
        this.kind = kind;
    }

    @Override public void onClick(double mouseX, double mouseY) {
        press.target = this;
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (press.target != null) return true;
        return super.keyPressed(key, scanCode, modifiers);
    }

    boolean highlighted() {
        Minecraft game = Minecraft.getInstance();
        return active && game.screen == press.owner && (isHovered() || isFocused() && game.getLastInputType().isKeyboard());
    }

    boolean down() {
        return active && press.target == this && isHovered();
    }

    @Override public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        boolean hover = highlighted();
        boolean pressed = down();
        int left = getX();
        int top = getY();
        int baseline = top + (height - font.lineHeight) / 2;
        switch (kind) {
            case CLOSE -> OreUiPaint.close(graphics, left, top, width, height, hover);
            case COMMAND, REMOVE -> {
                if (hover) graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, OreUiPaint.SHADOW);
                int color = !active ? OreUiPaint.DIM : kind == Kind.REMOVE ? OreUiPaint.WARNING : OreUiPaint.TEXT;
                OreUiPaint.text(graphics, font, getMessage(), left + 12, baseline, width - 24, color, 1);
            }
            case TAB -> {
                OreUiPaint.tab(graphics, left, top, width, height, selected, hover, pressed);
                OreUiPaint.centered(graphics, font, getMessage(), left + 4, baseline + (selected || pressed ? 1 : -1),
                        width - 8, selected ? OreUiPaint.INK : OreUiPaint.TEXT, 1);
            }
            case SECONDARY, PRIMARY, DANGER -> {
                OreUiPaint.Tone tone = kind == Kind.PRIMARY ? OreUiPaint.Tone.PRIMARY
                        : kind == Kind.DANGER ? OreUiPaint.Tone.DANGER : OreUiPaint.Tone.NEUTRAL;
                OreUiPaint.raised(graphics, left, top, width, height, tone, hover, pressed, active);
                OreUiPaint.centered(graphics, font, getMessage(), left + 4, baseline + (pressed ? 1 : -1),
                        width - 8, active ? tone.text : OreUiPaint.DIM, 1);
            }
            default -> {
                OreUiPaint.bevel(graphics, left, top, width, height, kind == Kind.TILE && selected,
                        hover, pressed || kind == Kind.MORE && selected, active);
                renderIcon(graphics, left + width / 2, top + height / 2, active ? OreUiPaint.TEXT : OreUiPaint.DIM);
            }
        }
    }

    void renderIcon(GuiGraphics graphics, int centerX, int centerY, int color) {
        if (kind == Kind.STAR) {
            OreUiPaint.star(graphics, centerX - 4, centerY - 4, selected ? OreUiPaint.GOLD : color, selected);
        } else if (kind == Kind.MORE) {
            for (int step = -1; step <= 1; step++) {
                int middle = centerY + step * 4;
                graphics.fill(centerX - 1, middle - 1, centerX + 1, middle + 1, color);
            }
        } else {
            for (int step = -3; step <= 3; step++) {
                int shift = (kind == Kind.PREVIOUS ? -1 : 1) * (2 - Math.abs(step));
                graphics.fill(centerX + shift - 1, centerY + step, centerX + shift + 1, centerY + step + 1, color);
            }
        }
    }
}
