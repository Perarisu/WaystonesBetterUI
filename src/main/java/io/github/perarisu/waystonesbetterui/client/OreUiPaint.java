/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class OreUiPaint {
   static final int TEXT = 15790320;
   static final int MUTED = 11645621;
   static final int BLUE = 11851252;
   static final int INK = 1583940;
   static final int BORDER = -14803425;
   static final int SURFACE = -12039862;
   static final int SHADOW = -14408667;

   private OreUiPaint() {
   }

   static void frame(GuiGraphics g, int x, int y, int width, int height, int face) {
      g.fill(x, y, x + width, y + height, -14803425);
      g.fill(x + 1, y + 1, x + width - 1, y + height - 1, face);
      g.fill(x + 1, y + 1, x + width - 1, y + 2, -9605778);
      g.fill(x + 1, y + 1, x + 2, y + height - 1, -9605778);
   }

   static void button(GuiGraphics g, int x, int y, int width, int height, boolean blue, boolean hover, boolean pressed, boolean enabled) {
      int face = blue ? (pressed ? -9464883 : (hover ? -5716225 : -7556097)) : (!enabled ? -13553101 : (pressed ? -13553101 : (hover ? -10987430 : -12039862)));
      int light = blue ? -4927233 : (!enabled ? -12039862 : -9605778);
      int offset = pressed && enabled ? 2 : 0;
      g.fill(x, y + offset, x + width, y + height, -14803425);
      g.fill(x + 1, y + 1 + offset, x + width - 1, y + height - 1, face);
      g.fill(x + 1, y + 1 + offset, x + width - 1, y + 2 + offset, light);
      g.fill(x + 1, y + 2 + offset, x + 2, y + height - 3, light);
      g.fill(x + width - 2, y + 2 + offset, x + width - 1, y + height - 3, light);
      if (!pressed || !enabled) {
         g.fill(x + 1, y + height - 3, x + width - 1, y + height - 1, blue ? -12097128 : -14408667);
      }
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
      String label = fit(font, value.getString(), width, scale);
      g.pose().pushPose();
      g.pose().translate((float)x, (float)y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      g.drawString(font, label, 0, 0, color, false);
      g.pose().popPose();
   }

   static void centered(GuiGraphics g, Font font, Component value, int x, int y, int width, int color, float scale) {
      String label = fit(font, value.getString(), width, scale);
      text(
         g,
         font,
         Component.literal(label),
         x + Math.max(0, (width - (int)Math.ceil((double)((float)font.width(label) * scale))) / 2),
         y,
         width,
         color,
         scale
      );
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
