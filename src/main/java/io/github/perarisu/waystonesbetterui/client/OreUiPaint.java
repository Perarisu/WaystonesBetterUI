/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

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
   static final int SELECTED_HOVER = 0xFFA8C6FF;
   static final int SELECTED_EDGE = 0xFF476998;
   static final int WARNING = 0xFFF49B9B;
   static final int GOLD = 0xFFFFE175;
   static final int INSET_BLUE = 0xFF35475F;
   private static final int SLOT_BLUE = 0xFF29394E;
   static final int DIM = 0xFF8C8D90;
   static final int HEADER = 24;
   static final int FOOTER = 36;
   static final int CONTROL = 22;
   static final int PADDING = 12;
   static final int SCRIM = 0xA6000000;

   enum Tone {
      NEUTRAL(SURFACE, HOVER, BODY, SHADOW, TEXT),
      PRIMARY(SELECTED, SELECTED_HOVER, 0xFF739BCC, SELECTED_EDGE, INK),
      DANGER(0xFF9F434C, 0xFFB24D55, 0xFF80333D, 0xFF632831, TEXT);

      final int face, hover, down, edge, text;

      Tone(int face, int hover, int down, int edge, int text) {
         this.face = face;
         this.hover = hover;
         this.down = down;
         this.edge = edge;
         this.text = text;
      }
   }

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
      g.fill(x, y, right + 1, bottom + 1, BORDER);
      g.fill(x + 1, y + 1, right, y + HEADER - 2, SURFACE);
      g.fill(x + 1, y + 1, right, y + 2, HIGHLIGHT);
      g.fill(x + 1, y + HEADER - 2, right, y + HEADER - 1, BODY);
      g.fill(x + 1, y + HEADER, right, bottom - footer, BODY);
      g.fill(x + 1, bottom - footer, right, bottom - 1, SURFACE);
      g.fill(x + 1, bottom - footer, right, bottom - footer + 1, HIGHLIGHT);
      g.fill(x + 1, bottom - 2, right, bottom - 1, SHADOW);
      centered(g, font, title.copy().withStyle(net.minecraft.ChatFormatting.BOLD), x + HEADER, y + (HEADER - font.lineHeight) / 2,
              width - 2 * HEADER, TEXT, 1);
   }

   private static int glint(int color) {
      int red = (color >> 16 & 255) * 4 / 5 + 51;
      int green = (color >> 8 & 255) * 4 / 5 + 51;
      int blue = (color & 255) * 4 / 5 + 51;
      return 0xFF000000 | red << 16 | green << 8 | blue;
   }

   static void raised(GuiGraphics graphics, int left, int top, int width, int height, Tone tone,
                      boolean hover, boolean pressed, boolean enabled) {
      int right = left + width;
      int bottom = top + height;
      int faceTop = top + (pressed ? 2 : 0);
      int faceBottom = bottom - (pressed ? 1 : 3);
      int face = !enabled ? BODY : pressed ? tone.down : hover ? tone.hover : tone.face;
      graphics.fill(left, faceTop, right, bottom, BORDER);
      graphics.fill(left + 1, faceTop + 1, right - 1, faceBottom, face);
      if (enabled) graphics.renderOutline(left + 1, faceTop + 1, width - 2, faceBottom - faceTop - 1, glint(face));
      if (!pressed) graphics.fill(left + 1, faceBottom, right - 1, bottom - 1, enabled ? tone.edge : SHADOW);
   }

   static void bevel(GuiGraphics graphics, int left, int top, int width, int height, boolean selected,
                     boolean hover, boolean pressed, boolean enabled) {
      Tone tone = selected ? Tone.PRIMARY : Tone.NEUTRAL;
      int face = !enabled ? BODY : pressed ? tone.down : hover ? tone.hover : tone.face;
      int light = enabled ? glint(face) : SURFACE;
      int dark = enabled ? tone.edge : SHADOW;
      bevel(graphics, left, top, width, height, face, pressed ? dark : light, pressed ? light : dark);
   }

   static void iconSlot(GuiGraphics graphics, int left, int top, int size, boolean blue) {
      int face = blue ? SLOT_BLUE : BODY;
      bevel(graphics, left, top, size, size, face, blue ? INK : SHADOW, glint(face));
   }

   private static void bevel(GuiGraphics graphics, int left, int top, int width, int height, int face,
                             int upperLeft, int lowerRight) {
      int right = left + width;
      int bottom = top + height;
      graphics.fill(left, top, right, bottom, BORDER);
      graphics.fill(left + 1, top + 1, right - 1, bottom - 1, face);
      graphics.fill(left + 1, top + 1, right - 2, top + 2, upperLeft);
      graphics.fill(left + 1, top + 2, left + 2, bottom - 2, upperLeft);
      graphics.fill(right - 2, top + 2, right - 1, bottom - 1, lowerRight);
      graphics.fill(left + 2, bottom - 2, right - 2, bottom - 1, lowerRight);
   }

   static void tab(GuiGraphics graphics, int left, int top, int width, int height, boolean selected, boolean hover, boolean pressed) {
      if (!selected) {
         raised(graphics, left, top, width, height, Tone.NEUTRAL, hover, pressed, true);
         return;
      }
      graphics.fill(left, top + 2, left + width, top + height, BORDER);
      graphics.fill(left + 1, top + 3, left + width - 1, top + height - 1, hover ? SELECTED_HOVER : SELECTED);
      int middle = left + width / 2;
      graphics.fill(middle - 11, top + height - 3, middle + 11, top + height - 2, INK);
   }

   static void menu(GuiGraphics graphics, int left, int top, int width, int height, int rowHeight) {
      graphics.fill(left, top, left + width, top + height, BORDER);
      graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, HIGHLIGHT);
      for (int row = top + 1; row < top + height - 1; row += rowHeight) {
         graphics.fill(left + 2, row + (row == top + 1 ? 1 : 0), left + width - 2, row + rowHeight - 1, BODY);
      }
   }

   static void field(GuiGraphics graphics, int left, int top, int width, int height, boolean hover, boolean focused, boolean invalid) {
      int right = left + width;
      int bottom = top + height;
      graphics.fill(left, top, right, bottom, invalid ? WARNING : focused ? SELECTED : BORDER);
      graphics.fill(left + 1, top + 1, right - 1, bottom - 1, invalid ? Tone.DANGER.edge : BORDER);
      graphics.fill(left + 1, top + 3, right - 1, bottom - 1, focused ? INSET_BLUE : hover ? BODY : SHADOW);
   }

   static void toggle(GuiGraphics graphics, int left, int top, boolean selected, boolean hover, boolean enabled) {
      graphics.fill(left, top, left + 28, top + 15, BORDER);
      graphics.fill(left + 1, top + 1, left + 27, top + 14, selected ? enabled ? SELECTED_EDGE : INSET_BLUE : SHADOW);
      bevel(graphics, left + (selected ? 13 : 0), top, 15, 15, selected, hover, false, enabled);
      if (selected) graphics.fill(left + 6, top + 5, left + 7, top + 10, enabled ? TEXT : DIM);
      else graphics.renderOutline(left + 19, top + 5, 5, 5, enabled ? MUTED : DIM);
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

   static void scrollbar(GuiGraphics graphics, OreScroll track, boolean highlighted) {
      if (!track.enabled()) return;
      int left = track.left();
      int right = left + OreScroll.WIDTH;
      int top = track.thumbTop();
      int bottom = top + track.thumbHeight();
      graphics.fill(left + 2, track.top(), right - 2, track.bottom(), BORDER);
      graphics.fill(left, top, right, bottom, BORDER);
      graphics.fill(left + 1, top + 1, right - 1, bottom - 1, highlighted ? SELECTED : MUTED);
      graphics.fill(left + 1, top + 1, right - 1, top + 2, highlighted ? BLUE : TEXT);
      graphics.fill(left + 1, bottom - 2, right - 1, bottom - 1, highlighted ? SELECTED_EDGE : HIGHLIGHT);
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
      FormattedText label = value;
      if (textWidth(font, value, scale) > width) {
         int remaining = (int)(width / scale) - font.width("…");
         if (remaining < 0) return;
         label = FormattedText.composite(font.substrByWidth(value, remaining), Component.literal("…"));
      }
      g.pose().pushPose();
      g.pose().translate((float)x, (float)y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      g.drawString(font, Language.getInstance().getVisualOrder(label), 0, 0, color, false);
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
