/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class OreUiPaint {
   static final int TEXT = 0xFFF0F0F0;
   static final int MUTED = 0xFFB1B2B5;
   static final int BLUE = 0xFFB4D5F4;
   static final int INK = 0xFF182B44;
   static final int SECONDARY_INK = 0xFF374969;
   static final int BORDER = 0xFF1E1E1F;
   static final int SURFACE = 0xFF48494A;
   static final int BODY = 0xFF313233;
   static final int SHADOW = 0xFF242425;
   static final int HOVER = 0xFF58585A;
   static final int HIGHLIGHT = 0xFF6D6D6E;
   static final int SELECTED = 0xFF8CB3FF;
   static final int SELECTED_EDGE = 0xFF476998;
   static final int WARNING = 0xFFF49B9B;
   static final int GOLD = 0xFFFFE175;
   static final int HEADER = 28;
   static final int FOOTER = 36;
   static final int SCRIM = 0x90000000;

   private OreUiPaint() {
   }

   static void frame(GuiGraphics g, int x, int y, int width, int height, int face) {
      g.fill(x, y, x + width, y + height, BORDER);
      g.fill(x + 1, y + 1, x + width - 1, y + height - 1, face);
      g.fill(x + 1, y + 1, x + width - 1, y + 2, HIGHLIGHT);
   }

   static void panel(GuiGraphics g, Font font, Component title, int x, int y, int width, int height, int footer) {
      int right = x + width - 1;
      int bottom = y + height;
      g.fill(x, y, right + 1, bottom + 2, BORDER);
      g.fill(x + 1, y + 1, right, y + HEADER - 2, SURFACE);
      g.fill(x + 1, y + 1, right, y + 2, HIGHLIGHT);
      g.fill(x + 1, y + HEADER, right, bottom - footer, BODY);
      g.fill(x + 1, bottom - footer, right, bottom - 1, SURFACE);
      g.fill(x + 1, bottom - footer, right, bottom - footer + 1, HIGHLIGHT);
      centered(g, font, title.copy().withStyle(net.minecraft.ChatFormatting.BOLD), x + HEADER, y + 9,
              width - 2 * HEADER, TEXT, 1);
   }

   static void button(GuiGraphics g, int x, int y, int width, int height, boolean blue, boolean hover, boolean pressed, boolean enabled) {
      if (!enabled) {
         g.fill(x, y, x + width, y + height, BORDER);
         g.fill(x + 1, y + 1, x + width - 1, y + height - 1, BODY);
         return;
      }
      int face = blue ? SELECTED : SURFACE;
      if (hover) face = blue ? 0xFFA8C6FF : HOVER;
      if (pressed) face = blue ? 0xFF6F93CD : BODY;
      int top = y + (pressed ? 2 : 0);
      int bottom = y + height;
      int faceBottom = bottom - (pressed ? 1 : 3);
      g.fill(x, top, x + width, bottom, BORDER);
      g.fill(x + 1, top + 1, x + width - 1, faceBottom, face);
      g.renderOutline(x + 1, top + 1, width - 2, faceBottom - top - 1, blue ? 0xFFB4D0FF : HIGHLIGHT);
      if (!pressed) g.fill(x + 1, faceBottom, x + width - 1, bottom - 1, blue ? SELECTED_EDGE : SHADOW);
      if (hover) g.renderOutline(x - 1, top - 1, width + 2, bottom - top + 2, TEXT);
   }

   static void close(GuiGraphics g, int x, int y, int width, int height, boolean hover) {
      if (hover) g.fill(x, y, x + width, y + height, HOVER);
      int centerX = x + width / 2;
      int centerY = y + height / 2;
      for (int step = -3; step <= 3; step++) {
         g.fill(centerX + step - 1, centerY + step, centerX + step + 1, centerY + step + 1, TEXT);
         g.fill(centerX + step - 1, centerY - step, centerX + step + 1, centerY - step + 1, TEXT);
      }
   }

   static void scrollbar(GuiGraphics g, int x, int top, int bottom, int total, int visible, int first) {
      if (total <= visible) return;
      int height = bottom - top;
      int thumb = Math.max(14, height * visible / total);
      int y = top + (height - thumb) * first / (total - visible);
      g.fill(x + 1, top, x + 5, bottom, BORDER);
      g.fill(x, y, x + 6, y + thumb, BORDER);
      g.fill(x + 1, y + 1, x + 5, y + thumb - 1, MUTED);
      g.fill(x + 1, y + 1, x + 5, y + 2, TEXT);
   }

   static int scrollOffset(double mouseY, int top, int bottom, int total, int visible) {
      int track = bottom - top;
      int thumb = Math.max(14, track * visible / total);
      double position = (mouseY - top - thumb / 2.0) / Math.max(1, track - thumb);
      return (int)Math.round(Math.max(0, Math.min(1, position)) * (total - visible));
   }

   static String fit(Font font, String text, int width, float scale) {
      int available = Math.max(0, (int)((float)width / scale));
      if (font.width(text) <= available) {
         return text;
      } else {
         return font.width("…") > available ? "" : font.plainSubstrByWidth(text, available - font.width("…")) + "…";
      }
   }

   static int textWidth(Font font, Component text, float scale) {
      return (int)Math.ceil((double)((float)font.width(text) * scale));
   }

   static void text(GuiGraphics g, Font font, Component value, int x, int y, int width, int color, float scale) {
      if (width <= 0) return;
      Component label = value;
      if (textWidth(font, value, scale) > width) {
         label = Component.literal(fit(font, value.getString(), width, scale));
      }
      g.pose().pushPose();
      g.pose().translate((float)x, (float)y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      g.drawString(font, label, 0, 0, color, false);
      g.pose().popPose();
   }

   static void centered(GuiGraphics g, Font font, Component value, int x, int y, int width, int color, float scale) {
      int padding = Math.max(0, (width - textWidth(font, value, scale)) / 2);
      text(g, font, value, x + padding, y, width, color, scale);
   }

   static void star(GuiGraphics g, int x, int y, int color, boolean filled) {
      String[] pixels = new String[]{"000010000", "000111000", "111111111", "011111110", "001111100", "001111100", "011101110", "011000110", "010000010"};

      for (int row = 0; row < pixels.length; row++) {
         for (int col = 0; col < 9; col++) {
            if (pixels[row].charAt(col) == '1') {
               boolean edge = row == 0
                  || row == 8
                  || col == 0
                  || col == 8
                  || pixels[row - 1].charAt(col) == '0'
                  || pixels[row + 1].charAt(col) == '0'
                  || pixels[row].charAt(col - 1) == '0'
                  || pixels[row].charAt(col + 1) == '0';
               if (filled || edge) {
                  g.fill(x + col, y + row, x + col + 1, y + row + 1, 0xFF000000 | color);
               }
            }
         }
      }
   }
}
