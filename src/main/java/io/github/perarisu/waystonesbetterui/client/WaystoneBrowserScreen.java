/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WaystoneManager;
import net.blay09.mods.waystones.menu.WaystoneSelectionMenu;
import net.blay09.mods.waystones.network.message.RemoveWaystoneMessage;
import net.blay09.mods.waystones.network.message.SelectWaystoneMessage;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class WaystoneBrowserScreen extends AbstractContainerScreen<WaystoneSelectionMenu> {
   private static final int ROW_HEIGHT = 36;
   private static final int ROW_FACE = 32;
   private static final int DIMENSION_HEIGHT = 24;
   private static final int TOOL_WIDTH = 24;
   private static final int TAB_HEIGHT = 24;
   private static final int FOOTER = 32;
   private static final int LIST_TOP = OreUiPaint.HEADER + TAB_HEIGHT + 32;
   private static final int MENU_WIDTH = 128;
   private static final int OPTION_HEIGHT = 22;
   private final WaystoneFavoriteStore store;
   private final String profile;
   private final boolean shared;
   private final Set<UUID> forgotten = new HashSet<>();
   private final List<AbstractWidget> content = new ArrayList<>();
   private final List<AbstractWidget> overlay = new ArrayList<>();
   private Set<UUID> favorites;
   private Map<UUID, IWaystone> stones = new LinkedHashMap<>();
   private List<WaystoneBrowserModel.Entry> entries = List.of();
   private List<WaystoneBrowserModel.Entry> filtered = List.of();
   private List<String> dimensions = List.of();
   private List<String> allDimensions = List.of();
   private EditBox search;
   private WaystoneBrowserScreen.ActionButton allTab;
   private WaystoneBrowserScreen.ActionButton favoritesTab;
   private WaystoneBrowserScreen.ActionButton previous;
   private WaystoneBrowserScreen.ActionButton next;
   private WaystoneBrowserScreen.ActionButton clearSearch;
   private WaystoneBrowserScreen.ActionButton confirm;
   private String dimension;
   private String query = "";
   private boolean favoritesOnly;
   private boolean selectionSent;
   private boolean locateSource = true;
   private UUID contextStone;
   private UUID dialogStone;
   private WaystoneBrowserScreen.Dialog dialog;
   private Component toast;
   private long toastUntil;
   private int offset;
   private int dimensionOffset;
   private int rows;
   private int dimensionRows;
   private int mainX;
   private int mainWidth;
   private int destinationWidth;
   private int listTop;
   private int listBottom;
   private int sidebarWidth;
   private int bodyTop;
   private int sidebarBottom;
   private int footerY;
   private int menuX;
   private int menuY;
   private int menuHeight;
   private int dialogX;
   private int dialogY;
   private int dialogWidth;
   private int dialogHeight;
   private int ticks;
   private int dragTarget;
   private float contentScale = 1.0F;
   private int lastExperience;
   private boolean lastCreative;
   private final WaystoneEntryGesture<UUID> entryGesture = new WaystoneEntryGesture<>();
   private final WaystoneEntryGesture<String> dimensionGesture = new WaystoneEntryGesture<>();
   private long nextDragScroll;

   public WaystoneBrowserScreen(WaystoneSelectionMenu menu, Inventory inventory, Component title, boolean shared, WaystoneFavoriteStore store, String profile) {
      super(menu, inventory, title);
      this.shared = shared;
      this.store = store;
      this.profile = profile;
      this.favorites = store.favorites(profile);
   }

   private static Component label(String key, Object... args) {
      return Component.translatable("gui.waystones_better_ui." + key, args);
   }

   protected void init() {
      this.clearGestures();
      this.dragTarget = 0;
      this.imageWidth = Mth.clamp(this.width - 16, 308, 416);
      int fixedHeight = LIST_TOP + 4 + FOOTER;
      this.rows = Mth.clamp((this.height - 8 - fixedHeight) / ROW_HEIGHT, 3, 6);
      this.imageHeight = fixedHeight + this.rows * ROW_HEIGHT;
      this.contentScale = Math.min(1.0F, Math.min((this.width - 8f) / this.imageWidth, (this.height - 8f) / this.imageHeight));
      this.width = Math.round((float)this.width / this.contentScale);
      this.height = Math.round((float)this.height / this.contentScale);
      super.init();
      this.content.clear();
      this.overlay.clear();
      this.contextStone = null;
      this.sidebarWidth = this.imageWidth / 4;
      this.mainX = this.leftPos + this.sidebarWidth + 8;
      this.mainWidth = this.imageWidth - this.sidebarWidth - 16;
      this.bodyTop = this.topPos + OreUiPaint.HEADER + TAB_HEIGHT + 8;
      this.listTop = this.topPos + LIST_TOP;
      this.footerY = this.topPos + this.imageHeight - FOOTER;
      this.listBottom = this.listTop + this.rows * ROW_HEIGHT - 4;
      this.sidebarBottom = this.footerY - 8;
      this.dimensionRows = (this.sidebarBottom - this.bodyTop) / DIMENSION_HEIGHT;
      this.allTab = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(
            this.leftPos + 1, this.topPos + OreUiPaint.HEADER, (this.imageWidth - 2) / 2, TAB_HEIGHT, label("all"), () -> this.changePage(false)
         )
      );
      this.favoritesTab = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(
            this.allTab.getX() + this.allTab.getWidth(),
            this.allTab.getY(),
            this.imageWidth - 2 - this.allTab.getWidth(),
            TAB_HEIGHT,
            label("favorites"),
            () -> this.changePage(true)
         )
      );
      WaystoneBrowserScreen.ActionButton close = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(this.leftPos + this.imageWidth - 25, this.topPos + 2, 22, 22, label("close"), this::onClose)
      );
      close.icon = WaystoneBrowserScreen.Icon.CLOSE;
      this.search = new OreTextField(this.font, this.mainX, this.bodyTop, this.mainWidth, 20, label("search"), true);
      this.search.setMaxLength(128);
      this.search.setValue(this.query);
      this.search.setResponder(value -> {
         this.locateSource = false;
         this.query = value;
         this.offset = 0;
         this.closeContext();
         this.rebuildContent();
      });
      this.addRenderableWidget(this.search);
      this.clearSearch = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(
            this.mainX + this.mainWidth - 18, this.bodyTop + 2, 16, 16, label("clear_search"), () -> {
               this.search.setValue("");
               this.setFocused(this.search);
            }
         )
      );
      this.clearSearch.icon = WaystoneBrowserScreen.Icon.CLOSE;
      this.previous = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(this.leftPos + this.imageWidth - 60, this.footerY + 6, 24, 20, label("previous"), () -> this.move(-this.rows))
      );
      this.previous.icon = WaystoneBrowserScreen.Icon.PREVIOUS;
      this.next = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(this.leftPos + this.imageWidth - 32, this.footerY + 6, 24, 20, label("next"), () -> this.move(this.rows))
      );
      this.next.icon = WaystoneBrowserScreen.Icon.NEXT;
      this.rebuildContent();
      if (this.dialog != null) {
         this.buildDialog();
      }
   }

   private void changePage(boolean favoritesPage) {
      this.locateSource = false;
      this.favoritesOnly = favoritesPage;
      this.dimension = null;
      this.offset = this.dimensionOffset = 0;
      this.closeContext();
      this.rebuildContent();
   }

   private List<WaystoneBrowserModel.Entry> readEntries() {
      Map<UUID, IWaystone> available = new LinkedHashMap<>();
      List<WaystoneBrowserModel.Entry> result = new ArrayList<>();

      for (IWaystone snapshot : this.menu.getWaystones()) {
         UUID id = snapshot.getWaystoneUid();
         IWaystone stone = WaystoneManager.get(null).getWaystoneById(id).orElse(snapshot);
         if (stone.isValid() && !this.forgotten.contains(id) && available.putIfAbsent(id, stone) == null) {
            BlockPos pos = stone.getPos();
            String dim = stone.getDimension().location().toString();
            result.add(
               new WaystoneBrowserModel.Entry(
                  id, dim, waystoneName(stone).getString() + " " + dimensionName(dim).getString(), pos.getX(), pos.getY(), pos.getZ()
               )
            );
         }
      }

      this.stones = available;
      return WaystoneBrowserModel.ordered(result, this.store.order(this.profile));
   }

   private void rebuildContent() {
      this.content.forEach(this::removeWidget);
      this.content.clear();
      this.entries = this.readEntries();
      this.lastExperience = this.minecraft.player.experienceLevel;
      this.lastCreative = this.minecraft.player.getAbilities().instabuild;
      List<WaystoneBrowserModel.Entry> pageEntries = WaystoneBrowserModel.filter(this.entries, this.favorites, this.favoritesOnly, null, "");
      Map<String, Integer> counts = WaystoneBrowserModel.dimensionCounts(pageEntries);
      if (this.locateSource) {
         IWaystone source = this.menu.getWaystoneFrom();
         int sourceIndex = source == null ? -1 : WaystoneBrowserModel.indexOf(pageEntries, source.getWaystoneUid());
         if (sourceIndex >= 0) {
            this.dimension = pageEntries.get(sourceIndex).dimension();
         }
      }

      this.allDimensions = WaystoneBrowserModel.sortedDimensions(
         WaystoneBrowserModel.dimensionCounts(this.entries).keySet(), this.store.dimensionOrder(this.profile), id -> dimensionName(id).getString()
      );
      if (this.dimension != null && !counts.containsKey(this.dimension)) {
         this.dimension = null;
      }

      this.dimensions = new ArrayList<>();
      this.dimensions.add(null);

      for (String id : this.allDimensions) {
         if (counts.containsKey(id)) {
            this.dimensions.add(id);
         }
      }

      if (this.dimensionGesture.active() && !counts.containsKey(this.dimensionGesture.id())) {
         this.dimensionGesture.clear();
      }

      this.dimensionOffset = WaystoneBrowserModel.clampOffset(this.dimensionOffset, this.dimensions.size(), this.dimensionRows);
      if (this.locateSource && this.dimension != null) {
         int sourceCategory = this.dimensions.indexOf(this.dimension);
         if (sourceCategory < this.dimensionOffset || sourceCategory >= this.dimensionOffset + this.dimensionRows) {
            this.dimensionOffset = WaystoneBrowserModel.clampOffset(sourceCategory - this.dimensionRows / 2, this.dimensions.size(), this.dimensionRows);
         }
      }

      for (int row = 0; row < this.dimensionRows && row + this.dimensionOffset < this.dimensions.size(); row++) {
         String idx = this.dimensions.get(row + this.dimensionOffset);
         Component name = idx == null ? label("all_dimensions") : dimensionName(idx);
         WaystoneBrowserScreen.CategoryButton button = new WaystoneBrowserScreen.CategoryButton(
            this.leftPos + 4,
            this.bodyTop + row * DIMENSION_HEIGHT,
            this.categoryWidth(),
            idx,
            name,
            idx == null ? pageEntries.size() : counts.get(idx),
            Objects.equals(idx, this.dimension),
            () -> {
               this.locateSource = false;
               this.dimension = idx;
               this.offset = 0;
               this.closeContext();
               this.rebuildContent();
            }
         );
         this.addContent(button);
      }

      this.filtered = WaystoneBrowserModel.filter(pageEntries, this.favorites, false, this.dimension, this.query);
      if (this.entryGesture.active() && WaystoneBrowserModel.indexOf(this.filtered, this.entryGesture.id()) < 0) {
         this.entryGesture.clear();
      }

      this.offset = WaystoneBrowserModel.clampOffset(this.offset, this.filtered.size(), this.rows);
      if (this.locateSource) {
         IWaystone source = this.menu.getWaystoneFrom();
         if (source == null) {
            this.locateSource = false;
         } else if (WaystoneBrowserModel.indexOf(this.filtered, source.getWaystoneUid()) >= 0) {
            this.offset = WaystoneBrowserModel.revealOffset(this.offset, this.filtered, source.getWaystoneUid(), this.rows);
            this.locateSource = false;
         }
      }

      int rowWidth = this.mainWidth - (this.filtered.size() > this.rows ? 10 : 0);
      this.destinationWidth = rowWidth - 2 * (TOOL_WIDTH + 4);

      for (int row = 0; row < this.rows && row + this.offset < this.filtered.size(); row++) {
         IWaystone stone = this.stones.get(this.filtered.get(row + this.offset).id());
         int y = this.listTop + row * ROW_HEIGHT;
         this.addContent(new WaystoneBrowserScreen.DestinationButton(this.mainX, y, this.destinationWidth, stone));
         WaystoneBrowserScreen.ActionButton star = new WaystoneBrowserScreen.ActionButton(
            this.mainX + this.destinationWidth + 4,
            y,
            TOOL_WIDTH,
            ROW_FACE,
            label(this.favorites.contains(stone.getWaystoneUid()) ? "unfavorite" : "favorite"),
            () -> this.toggleFavorite(stone.getWaystoneUid())
         );
         star.icon = WaystoneBrowserScreen.Icon.STAR;
         star.gold = this.favorites.contains(stone.getWaystoneUid());
         this.addContent(star);
         WaystoneBrowserScreen.ActionButton more = new WaystoneBrowserScreen.ActionButton(
            this.mainX + rowWidth - TOOL_WIDTH, y, TOOL_WIDTH, ROW_FACE, label("more"), () -> this.openContext(stone, y)
         );
         more.icon = WaystoneBrowserScreen.Icon.MORE;
         this.addContent(more);
      }

      this.allTab.selected = !this.favoritesOnly;
      this.favoritesTab.selected = this.favoritesOnly;
      this.allTab.setMessage(label("all_count", this.entries.size()));
      this.favoritesTab.setMessage(label("favorites_count", this.entries.stream().filter(e -> this.favorites.contains(e.id())).count()));
      this.previous.active = this.offset > 0;
      this.next.active = this.offset + this.rows < this.filtered.size();
      this.clearSearch.visible = !this.query.isEmpty();
      if (this.getFocused() != null && !this.children().contains(this.getFocused())) {
         this.setFocused(null);
      }
   }

   private void addContent(AbstractWidget widget) {
      this.content.add(widget);
      this.addRenderableWidget(widget);
   }

   private void clearOverlay() {
      this.overlay.forEach(this::removeWidget);
      this.overlay.clear();
      this.setFocused(null);
   }

   private void closeContext() {
      if (this.contextStone != null) {
         this.contextStone = null;
         this.clearOverlay();
      }
   }

   private boolean mayForget(IWaystone stone) {
      return !this.shared && (!stone.isGlobal() || this.minecraft.player.getAbilities().instabuild);
   }

   private void openContext(IWaystone stone, int rowY) {
      this.closeContext();
      this.contextStone = stone.getWaystoneUid();
      this.menuHeight = (this.mayForget(stone) ? 5 : 4) * OPTION_HEIGHT + 4;
      this.menuX = this.leftPos + this.imageWidth - MENU_WIDTH - 8;
      this.menuY = rowY + ROW_FACE + 2;
      if (this.menuY + this.menuHeight > this.footerY - 2) {
         this.menuY = rowY - this.menuHeight - 2;
      }

      this.menuY = Mth.clamp(this.menuY, this.topPos + OreUiPaint.HEADER, this.footerY - this.menuHeight);
      this.option(0, "edit", () -> {
         this.closeContext();
         WaystoneEditor.open(stone);
      });
      int index = WaystoneBrowserModel.indexOf(this.filtered, stone.getWaystoneUid());
      this.option(1, "move_top", () -> this.reorderToTop(stone)).active = index > 0;
      this.option(2, "move_up", () -> this.reorder(stone, -1)).active = index > 0;
      this.option(3, "move_down", () -> this.reorder(stone, 1)).active = index >= 0 && index + 1 < this.filtered.size();
      if (this.mayForget(stone)) {
         this.option(4, "forget_action", () -> this.openDialog(Dialog.FORGET, stone)).red = true;
      }
      this.setFocused(this.overlay.get(0));
   }

   private ActionButton option(int index, String key, Runnable action) {
      ActionButton button = new ActionButton(this.menuX + 2, this.menuY + 2 + index * OPTION_HEIGHT,
            MENU_WIDTH - 4, OPTION_HEIGHT, label(key), action);
      this.addOverlay(button);
      return button;
   }

   private void reorder(IWaystone stone, int direction) {
      this.applyContextOrder(
         stone, WaystoneBrowserModel.movedOrder(this.store.order(this.profile), this.entries, this.filtered, stone.getWaystoneUid(), direction)
      );
   }

   private void reorderToTop(IWaystone stone) {
      this.applyContextOrder(stone, WaystoneBrowserModel.draggedOrder(this.store.order(this.profile), this.entries, this.filtered, stone.getWaystoneUid(), 0));
   }

   private void applyContextOrder(IWaystone stone, List<UUID> updated) {
      this.locateSource = false;
      int previousMenuY = this.menuY;
      UUID id = stone.getWaystoneUid();
      if (!this.store.setOrder(this.profile, updated)) {
         this.showToast(label("order_save_failed"));
      } else {
         this.closeContext();
         this.rebuildContent();
         int revealed = WaystoneBrowserModel.revealOffset(this.offset, this.filtered, id, this.rows);
         if (revealed != this.offset) {
            this.offset = revealed;
            this.rebuildContent();
         }

         int index = WaystoneBrowserModel.indexOf(this.filtered, id);
         if (index >= this.offset && index < this.offset + this.rows) {
            this.openContext(stone, this.listTop + (index - this.offset) * ROW_HEIGHT);
            int shift = previousMenuY - this.menuY;

            for (AbstractWidget widget : this.overlay) {
               widget.setY(widget.getY() + shift);
            }

            this.menuY = previousMenuY;
         }
      }
   }

   private void openDialog(WaystoneBrowserScreen.Dialog nextDialog, IWaystone stone) {
      this.closeContext();
      this.clearOverlay();
      this.dialog = nextDialog;
      this.dialogStone = stone.getWaystoneUid();
      this.buildDialog();
   }

   private Component dialogDescription() {
      IWaystone stone = this.stones.get(this.dialogStone);
      return label("forget_description", stone == null ? label("unnamed") : waystoneName(stone));
   }

   private void buildDialog() {
      this.clearOverlay();
      this.dialogWidth = Math.min(296, this.imageWidth - 24);
      int lines = this.font.split(this.dialogDescription(), this.dialogWidth - 24).size();
      this.dialogHeight = Math.min(this.imageHeight - 8, OreUiPaint.HEADER + 24 + lines * 12 + OreUiPaint.FOOTER);
      this.dialogX = this.leftPos + (this.imageWidth - this.dialogWidth) / 2;
      this.dialogY = this.topPos + (this.imageHeight - this.dialogHeight) / 2;

      int actionY = this.dialogY + this.dialogHeight - OreUiPaint.FOOTER + 8;
      int buttonWidth = (this.dialogWidth - 28) / 2;
      ActionButton close = new ActionButton(this.dialogX + this.dialogWidth - 25, this.dialogY + 2, 22, 22, label("close"), this::closeDialog);
      close.icon = Icon.CLOSE;
      this.addOverlay(close);
      this.addOverlay(new WaystoneBrowserScreen.ActionButton(this.dialogX + 12, actionY, buttonWidth, 20, label("cancel"), this::closeDialog));
      this.confirm = new WaystoneBrowserScreen.ActionButton(
         this.dialogX + 16 + buttonWidth,
         actionY,
         buttonWidth,
         20,
         label("forget_action"),
         this::confirmDialog
      );
      this.confirm.red = true;
      this.addOverlay(this.confirm);
   }

   private void addOverlay(AbstractWidget widget) {
      this.overlay.add(widget);
      this.addWidget(widget);
   }

   private void closeDialog() {
      this.clearOverlay();
      this.dialog = null;
      this.dialogStone = null;
      this.confirm = null;
   }

   private void confirmDialog() {
      if (this.dialog == null || this.minecraft.player == null || this.minecraft.player.containerMenu != this.menu) {
         return;
      }
      IWaystone stone = this.stones.get(this.dialogStone);
      if (stone != null && this.mayForget(stone)) {
         PlayerWaystoneManager.deactivateWaystone(this.minecraft.player, stone);
         Balm.getNetworking().sendToServer(new RemoveWaystoneMessage(stone.getWaystoneUid()));
         this.forgotten.add(stone.getWaystoneUid());
         if (!this.store.setFavorite(this.profile, stone.getWaystoneUid(), false)) {
            this.showToast(label("save_failed"));
         }
         this.favorites = this.store.favorites(this.profile);
      }
      this.closeDialog();
      this.rebuildContent();
   }

   private void toggleFavorite(UUID id) {
      if (!this.store.setFavorite(this.profile, id, !this.favorites.contains(id))) {
         this.showToast(label("save_failed"));
      } else {
         this.favorites = this.store.favorites(this.profile);
         this.rebuildContent();
      }
   }

   private void showToast(Component message) {
      this.toast = message;
      this.toastUntil = System.currentTimeMillis() + 5000L;
   }

   private void move(int amount) {
      this.locateSource = false;
      this.offset += amount;
      this.closeContext();
      this.rebuildContent();
   }

   protected void containerTick() {
      this.search.tick();
      if (++this.ticks % 20 == 0
         && (
            !this.readEntries().equals(this.entries)
               || this.lastExperience != this.minecraft.player.experienceLevel
               || this.lastCreative != this.minecraft.player.getAbilities().instabuild
         )) {
         this.rebuildContent();
      }

      if (!this.minecraft.isWindowActive()) {
         this.clearGestures();
      }

      this.updateSortGesture();
   }

   public boolean keyPressed(int key, int scanCode, int modifiers) {
      if (this.sortGesture().active()) {
         if (key == 256) {
            this.clearGestures();
         }

         return true;
      } else if (this.dialog == null && this.contextStone == null) {
         if (key == 70 && hasControlDown()) {
            this.setFocused(this.search);
            return true;
         } else if ((this.getFocused() == this.allTab || this.getFocused() == this.favoritesTab)
               && (key == 262 || key == 263 || key == 268 || key == 269)) {
            boolean favoritesPage = key == 269 || (key != 268 && !this.favoritesOnly);
            this.changePage(favoritesPage);
            this.setFocused(favoritesPage ? this.favoritesTab : this.allTab);
            return true;
          } else if (!this.search.isFocused() && (key == 266 || key == 267)) {
             this.move(key == 266 ? -this.rows : this.rows);
             return true;
          } else {
            return this.search.isFocused() && key != 256 && key != 258 ? this.search.keyPressed(key, scanCode, modifiers) : super.keyPressed(key, scanCode, modifiers);
         }
      } else if (key == 256) {
         if (this.dialog != null) {
            this.closeDialog();
         } else {
            this.closeContext();
         }

         return true;
      } else if (key == 258 || key == 264 || key == 265) {
         List<AbstractWidget> focusable = this.overlay.stream().filter(w -> w.active && w.visible).toList();
         if (!focusable.isEmpty()) {
            int index = focusable.indexOf(this.getFocused());
            boolean backwards = key == 265 || (key == 258 && hasShiftDown());
            if (backwards && index < 0) index = 0;
            this.setFocused(focusable.get(Math.floorMod(index + (backwards ? -1 : 1), focusable.size())));
         }

         return true;
      } else if (key != 257 && key != 335) {
         return true;
      } else {
         if (this.getFocused() instanceof ActionButton b && this.overlay.contains(b) && b.active && b.visible) {
            b.onPress();
            return true;
         }

         return true;
      }
   }

   public boolean charTyped(char code, int modifiers) {
      if (this.dialog == null && this.contextStone == null) {
         return super.charTyped(code, modifiers);
      } else {
         return true;
      }
   }

   public boolean mouseScrolled(double x, double y, double amount) {
      x /= (double)this.contentScale;
      y /= (double)this.contentScale;
      if (this.sortGesture().active()) {
         return true;
      } else if (this.dialog == null && this.contextStone == null) {
         if (amount != 0.0
            && y >= (double)this.bodyTop
            && y < (double)this.sidebarBottom
            && x >= this.leftPos + 1
            && x < this.leftPos + this.imageWidth - 1) {
            this.locateSource = false;
            int step = amount > 0.0 ? -1 : 1;
            if (x < this.mainX - 8) {
               this.dimensionOffset += step;
            } else if (y >= (double)this.listTop) {
               this.offset += step;
            }

            this.rebuildContent();
            return true;
         } else {
            return super.mouseScrolled(x, y, amount);
         }
      } else {
         return true;
      }
   }

   public boolean mouseClicked(double x, double y, int button) {
      x /= (double)this.contentScale;
      y /= (double)this.contentScale;
      if (this.sortGesture().active()) {
         return true;
      } else if (this.dialog == null && this.contextStone == null) {
         if (this.search.isFocused() && !this.search.isMouseOver(x, y)) this.setFocused(null);
         if (button == 0 && y >= (double)this.bodyTop && y < (double)this.sidebarBottom) {
            if (this.dimensions.size() > this.dimensionRows && x >= this.mainX - 16 && x < this.mainX - 10) {
               this.dragTarget = 1;
            } else if (this.filtered.size() > this.rows
               && x >= (double)(this.mainX + this.mainWidth - 6)
               && x < (double)(this.mainX + this.mainWidth)
               && y >= (double)this.listTop
               && y < (double)this.listBottom) {
               this.dragTarget = 2;
            }

            if (this.dragTarget != 0) {
               this.dragScrollbar(y);
               return true;
            }
         }

         if (button == 0) {
            WaystoneBrowserScreen.CategoryButton category = this.dimensionAt(x, y);
            if (category != null && category.id != null) {
               this.dimensionGesture.begin(category.id, x, y, Util.getMillis());
               this.nextDragScroll = 0L;
               this.locateSource = false;
               this.setFocused(category);
               return true;
            }

            WaystoneBrowserScreen.DestinationButton destination = this.destinationAt(x, y);
            if (destination != null) {
               if (this.selectionSent) {
                  return true;
               }

               this.entryGesture.begin(destination.stone.getWaystoneUid(), x, y, Util.getMillis());
               this.nextDragScroll = 0L;
               this.locateSource = false;
               this.setFocused(destination.active ? destination : null);
               return true;
            }
         }

         boolean handled = super.mouseClicked(x, y, button);
         // The container assigns focus to the pressed widget after running its action.
         if (this.contextStone != null) {
            this.setFocused(this.overlay.get(0));
         } else if (this.getFocused() == this.clearSearch) {
            this.setFocused(this.search);
         } else if (this.getFocused() != null && !this.children().contains(this.getFocused())) {
            this.setFocused(null);
         }

         return handled;
      } else {
         for (AbstractWidget widget : List.copyOf(this.overlay)) {
            if (widget.mouseClicked(x, y, button)) {
               if (this.overlay.contains(widget)) {
                  this.setFocused(widget);
               }

               return true;
            }
         }

         if (this.contextStone != null) {
            this.closeContext();
         }

         return true;
      }
   }

   public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      x /= (double)this.contentScale;
      y /= (double)this.contentScale;
      dx /= (double)this.contentScale;
      dy /= (double)this.contentScale;
      WaystoneEntryGesture<?> gesture = this.sortGesture();
      if (gesture.active()) {
         if (button == 0) {
            gesture.update(x, y, Util.getMillis());
         }

         return true;
      } else if (this.dialog != null || this.contextStone != null) {
         return true;
      } else if (this.dragTarget != 0 && button == 0) {
         this.dragScrollbar(y);
         return true;
      } else {
         return super.mouseDragged(x, y, button, dx, dy);
      }
   }

   public boolean mouseReleased(double x, double y, int button) {
      x /= (double)this.contentScale;
      y /= (double)this.contentScale;
      if (this.dimensionGesture.active()) {
         if (button != 0) {
            return true;
         } else {
            String id = this.dimensionGesture.id();
            long now = Util.getMillis();
            this.dimensionGesture.update(x, y, now);
            WaystoneBrowserScreen.CategoryButton category = this.dimensionAt(x, y);
            boolean inside = this.dimensionGesture.dragging() ? this.inDimensionList(x, y) : category != null && id.equals(category.id);
            switch (this.dimensionGesture.release(inside, now)) {
               case CLICK:
                  category.playDownSound(this.minecraft.getSoundManager());
                  category.onPress();
                  break;
               case DROP:
                  this.finishDimensionDrag(id, this.dimensionDropGap(y));
            }

            return true;
         }
      } else if (this.entryGesture.active()) {
         if (button != 0) {
            return true;
         } else {
            UUID id = this.entryGesture.id();
            this.entryGesture.update(x, y, Util.getMillis());
            WaystoneBrowserScreen.DestinationButton destination = this.destinationAt(x, y);
            boolean inside = this.entryGesture.dragging() ? this.inEntryList(x, y) : destination != null && destination.stone.getWaystoneUid().equals(id);
            int gap = this.dropGap(y);
            switch (this.entryGesture.release(inside, Util.getMillis())) {
               case CLICK:
                  if (destination != null && destination.active) {
                     destination.playDownSound(this.minecraft.getSoundManager());
                     destination.onPress();
                  }
                  break;
               case DROP:
                  this.finishEntryDrag(id, gap);
            }

            return true;
         }
      } else {
         for (AbstractWidget widget : List.copyOf(this.overlay)) {
            widget.mouseReleased(x, y, button);
         }

         for (GuiEventListener widget : this.children()) {
            if (widget instanceof WaystoneBrowserScreen.ActionButton action) {
               action.pressed = false;
            }
         }

         if (this.dragTarget != 0) {
            this.dragTarget = 0;
            return true;
         } else {
            return super.mouseReleased(x, y, button);
         }
      }
   }

   public void mouseMoved(double x, double y) {
      WaystoneEntryGesture<?> gesture = this.sortGesture();
      if (gesture.active()) {
         gesture.update(x / (double)this.contentScale, y / (double)this.contentScale, Util.getMillis());
      }

      super.mouseMoved(x / (double)this.contentScale, y / (double)this.contentScale);
   }

   private WaystoneBrowserScreen.DestinationButton destinationAt(double x, double y) {
      for (AbstractWidget widget : this.content) {
         if (widget instanceof WaystoneBrowserScreen.DestinationButton destination
            && x >= (double)widget.getX()
            && x < (double)(widget.getX() + widget.getWidth())
            && y >= (double)widget.getY()
            && y < (double)(widget.getY() + widget.getHeight())) {
            return destination;
         }
      }

      return null;
   }

   private WaystoneBrowserScreen.CategoryButton dimensionAt(double x, double y) {
      for (AbstractWidget widget : this.content) {
         if (widget instanceof WaystoneBrowserScreen.CategoryButton category && category.isMouseOver(x, y)) {
            return category;
         }
      }

      return null;
   }

   private boolean inDimensionList(double x, double y) {
      return x >= this.leftPos + 4
         && x < this.leftPos + 4 + this.categoryWidth()
         && y >= (double)this.bodyTop
         && y < (double)this.sidebarBottom;
   }

   private int categoryWidth() {
      return this.sidebarWidth - (this.dimensions.size() > this.dimensionRows ? 16 : 8);
   }

   private int dimensionDropGap(double y) {
      int gap = this.dimensionOffset + (int)Math.floor((y - this.bodyTop + DIMENSION_HEIGHT / 2.0) / DIMENSION_HEIGHT);
      return Math.max(1, Math.min(gap, this.dimensions.size()));
   }

   private boolean inEntryList(double x, double y) {
      return x >= this.mainX && x < this.mainX + this.destinationWidth && y >= this.listTop && y < this.listBottom;
   }

   private int dropGap(double y) {
      return Mth.clamp(this.offset + (int)Math.floor((y - this.listTop + ROW_HEIGHT / 2.0) / ROW_HEIGHT), 0, this.filtered.size());
   }

   private WaystoneEntryGesture<?> sortGesture() {
      return this.dimensionGesture.active() ? this.dimensionGesture : this.entryGesture;
   }

   private void clearGestures() {
      this.entryGesture.clear();
      this.dimensionGesture.clear();
   }

   private void updateSortGesture() {
      WaystoneEntryGesture<?> gesture = this.sortGesture();
      if (gesture.active()) {
         long now = Util.getMillis();
         double x = gesture.x();
         double y = gesture.y();
         gesture.update(x, y, now);
         boolean sidebar = gesture == this.dimensionGesture;
         if (gesture.dragging() && now >= this.nextDragScroll && (sidebar ? this.inDimensionList(x, y) : this.inEntryList(x, y))) {
            int top = sidebar ? this.bodyTop : this.listTop;
            int bottom = sidebar ? this.sidebarBottom : this.listBottom;
            int direction = y < (double)(top + 15) ? -1 : (y >= (double)(bottom - 15) ? 1 : 0);
            int first = sidebar ? this.dimensionOffset : this.offset;
            int target = WaystoneBrowserModel.clampOffset(
               first + direction, sidebar ? this.dimensions.size() : this.filtered.size(), sidebar ? this.dimensionRows : this.rows
            );
            if (target != first) {
               if (sidebar) {
                  this.dimensionOffset = target;
               } else {
                  this.offset = target;
               }

               this.rebuildContent();
            }

            this.nextDragScroll = now + 100L;
         }
      }
   }

   private void finishDimensionDrag(String id, int gap) {
      List<String> saved = this.store.dimensionOrder(this.profile);
      List<String> updated = WaystoneBrowserModel.draggedDimensionOrder(
         saved, this.allDimensions, this.dimensions.subList(1, this.dimensions.size()), id, gap - 1
      );
      if (!saved.equals(updated)) {
         if (!this.store.setDimensionOrder(this.profile, updated)) {
            this.showToast(label("order_save_failed"));
         } else {
            this.rebuildContent();
         }
      }
   }

   private void finishEntryDrag(UUID id, int gap) {
      List<UUID> saved = this.store.order(this.profile);
      List<UUID> updated = WaystoneBrowserModel.draggedOrder(saved, this.entries, this.filtered, id, gap);
      if (!updated.equals(saved)) {
         if (!this.store.setOrder(this.profile, updated)) {
            this.showToast(label("order_save_failed"));
         } else {
            this.rebuildContent();
            int revealed = WaystoneBrowserModel.revealOffset(this.offset, this.filtered, id, this.rows);
            if (revealed != this.offset) {
               this.offset = revealed;
               this.rebuildContent();
            }
         }
      }
   }

   public void onClose() {
      this.clearGestures();
      this.dragTarget = 0;
      super.onClose();
   }

   public void removed() {
      this.clearGestures();
      this.dragTarget = 0;
      super.removed();
   }

   private void dragScrollbar(double y) {
      this.locateSource = false;
      int total = this.dragTarget == 1 ? this.dimensions.size() : this.filtered.size();
      int visible = this.dragTarget == 1 ? this.dimensionRows : this.rows;
      int top = this.dragTarget == 1 ? this.bodyTop : this.listTop;
      int bottom = this.dragTarget == 1 ? this.sidebarBottom : this.listBottom;
      if (total <= visible) return;
      int target = OreUiPaint.scrollOffset(y, top, bottom, total, visible);
      if (this.dragTarget == 1) {
         this.dimensionOffset = target;
      } else {
         this.offset = target;
      }

      this.rebuildContent();
   }

   public float contentScale() {
      return this.contentScale;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int uiX = Math.round((float)mouseX / this.contentScale);
      int uiY = Math.round((float)mouseY / this.contentScale);
      g.pose().pushPose();
      g.pose().scale(this.contentScale, this.contentScale, 1.0F);
      this.renderContents(g, uiX, uiY, partialTick);
      g.pose().popPose();
   }

   private void renderContents(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.updateSortGesture();
      g.fill(0, 0, this.width, this.height, OreUiPaint.SCRIM);
      boolean behindOverlay = this.dialog != null || this.contextStone != null || this.minecraft.screen != this;
      super.render(g, behindOverlay ? -1 : mouseX, behindOverlay ? -1 : mouseY, partialTick);
      this.renderEntryGesture(g);
      this.renderDimensionGesture(g);
      if (this.dialog != null || this.contextStone != null) {
         g.flush();
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 300.0F);
         if (this.dialog != null) {
            this.renderDialog(g);
         } else {
            g.fill(this.menuX, this.menuY + 2, this.menuX + MENU_WIDTH, this.menuY + this.menuHeight + 2, OreUiPaint.BORDER);
            OreUiPaint.frame(g, this.menuX, this.menuY, MENU_WIDTH, this.menuHeight, OreUiPaint.SURFACE);
         }

         for (AbstractWidget widget : this.overlay) {
            widget.render(g, mouseX, mouseY, partialTick);
         }

         g.pose().popPose();
      }

      if (this.toast != null && System.currentTimeMillis() < this.toastUntil) {
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 500.0F);
         int toastWidth = Math.min(this.imageWidth - 16, this.font.width(this.toast) + 24);
         int toastX = this.leftPos + (this.imageWidth - toastWidth) / 2;
         OreUiPaint.frame(g, toastX, this.footerY - 28, toastWidth, 24, OreUiPaint.SHADOW);
         OreUiPaint.centered(g, this.font, this.toast, toastX + 8, this.footerY - 20, toastWidth - 16, OreUiPaint.WARNING, 1);
         g.pose().popPose();
      }
   }

   private void renderEntryGesture(GuiGraphics g) {
      if (this.entryGesture.active()) {
         if (!this.entryGesture.dragging()) {
            for (AbstractWidget widget : this.content) {
               if (widget instanceof WaystoneBrowserScreen.DestinationButton) {
                  WaystoneBrowserScreen.DestinationButton destination = (WaystoneBrowserScreen.DestinationButton)widget;
                  if (destination.stone.getWaystoneUid().equals(this.entryGesture.id())) {
                     int progress = Math.round((float)widget.getWidth() * this.entryGesture.progress(Util.getMillis()));
                     g.fill(widget.getX(), widget.getY() + ROW_FACE - 3, widget.getX() + progress, widget.getY() + ROW_FACE - 1, OreUiPaint.BLUE);
                  }
               }
            }
         } else {
            IWaystone stone = this.stones.get(this.entryGesture.id());
            if (stone != null) {
               g.pose().pushPose();
               g.pose().translate(0.0F, 0.0F, 250.0F);
               boolean inside = this.inEntryList(this.entryGesture.x(), this.entryGesture.y());
               if (inside) {
                  int lineY = Mth.clamp(this.listTop + (this.dropGap(this.entryGesture.y()) - this.offset) * ROW_HEIGHT - 2, this.listTop, this.listBottom - 2);
                  g.fill(this.mainX, lineY, this.mainX + this.destinationWidth, lineY + 2, OreUiPaint.BLUE);
               }

               int x = this.mainX + 4;
               int y = Mth.clamp((int)this.entryGesture.y() - ROW_FACE / 2, this.listTop, this.listBottom - ROW_FACE);
               OreUiPaint.button(g, x, y, this.destinationWidth, ROW_FACE, inside, true, false, true);
               WaystoneIcons.draw(g, WaystoneIcons.resolve(stone), x + 8, y + 7, 16);
               OreUiPaint.text(g, this.font, waystoneName(stone), x + 32, y + 5, this.destinationWidth - 40, inside ? OreUiPaint.INK : OreUiPaint.TEXT, 1);
               OreUiPaint.text(g, this.font, label(inside ? "drop_to_move" : "drop_cancel"), x + 32, y + 17,
                     this.destinationWidth - 40, inside ? OreUiPaint.SECONDARY_INK : OreUiPaint.MUTED, 1);
               g.pose().popPose();
            }
         }
      }
   }

   private void renderDimensionGesture(GuiGraphics g) {
      if (this.dimensionGesture.active()) {
         if (this.dimensionGesture.dragging()) {
            int x = this.leftPos + 4;
            int width = this.categoryWidth();
            boolean inside = this.inDimensionList(this.dimensionGesture.x(), this.dimensionGesture.y());
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 250.0F);
            if (inside) {
               int gap = this.dimensionDropGap(this.dimensionGesture.y());
               int lineY = Mth.clamp(this.bodyTop + (gap - this.dimensionOffset) * DIMENSION_HEIGHT, this.bodyTop, this.sidebarBottom - 2);
               g.fill(x, lineY, x + width, lineY + 2, OreUiPaint.BLUE);
            }

            int y = Mth.clamp((int)this.dimensionGesture.y() - DIMENSION_HEIGHT / 2, this.bodyTop, this.sidebarBottom - DIMENSION_HEIGHT);
            OreUiPaint.button(g, x, y, width, DIMENSION_HEIGHT, inside, true, false, true);
            OreUiPaint.text(g, this.font, dimensionName(this.dimensionGesture.id()), x + 6, y + 7, width - 12, inside ? OreUiPaint.INK : OreUiPaint.TEXT, 1);
            g.pose().popPose();
         } else {
            for (AbstractWidget widget : this.content) {
               if (widget instanceof WaystoneBrowserScreen.CategoryButton category && this.dimensionGesture.id().equals(category.id)) {
                  int progress = Math.round((float)widget.getWidth() * this.dimensionGesture.progress(Util.getMillis()));
                  int y = widget.getY() + widget.getHeight() - 3;
                  g.fill(widget.getX(), y, widget.getX() + progress, y + 2, -5388824);
                  break;
               }
            }
         }
      }
   }

   protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
      OreUiPaint.panel(g, font, label("title"), leftPos, topPos, imageWidth, imageHeight, FOOTER);
      g.fill(leftPos + 1, bodyTop - 8, mainX - 8, footerY, OreUiPaint.SHADOW);
      if (this.filtered.isEmpty()) {
         Component message = label(!this.query.isBlank() ? "no_results" : (this.favoritesOnly ? "no_favorites" : "no_waystones"));
         List<FormattedCharSequence> lines = this.font.split(message, this.mainWidth - 26);
         int y = this.listTop + Math.max(7, (this.listBottom - this.listTop - lines.size() * 13) / 2);

         for (FormattedCharSequence line : lines) {
            g.drawString(this.font, line, this.mainX + (this.mainWidth - this.font.width(line)) / 2, y, 11645621, false);
            y += 13;
         }
      }

      int first = this.filtered.isEmpty() ? 0 : this.offset + 1;
      Component range = label("range", first, Math.min(this.filtered.size(), this.offset + this.rows), this.filtered.size());
      int rangeWidth = font.width(range);
      int rangeX = this.previous.getX() - 8 - rangeWidth;
      OreUiPaint.text(g, font, range, rangeX, footerY + 12, rangeWidth, OreUiPaint.MUTED, 1);
      IWaystone source = this.menu.getWaystoneFrom();
      Component location = source == null ? label("choose") : label("from", waystoneName(source));
      WaystoneEntryGesture<?> gesture = this.sortGesture();
      if (gesture.active()) {
         location = label(gesture.dragging() ? "drag_hint" : "hold_hint");
      } else if (this.dialog == null && this.contextStone == null) {
         WaystoneBrowserScreen.CategoryButton category = this.dimensionAt((double)mouseX, (double)mouseY);
         if (category != null && category.id != null) {
            location = label("dimension_hint");
         } else if (this.destinationAt((double)mouseX, (double)mouseY) != null) {
            location = label("entry_hint");
         }
      }

      int locationX = leftPos + 12;
      OreUiPaint.text(g, font, location, locationX, footerY + 12, rangeX - locationX - 8, OreUiPaint.MUTED, 1);
      OreUiPaint.scrollbar(g, mainX - 16, bodyTop, sidebarBottom, dimensions.size(), dimensionRows, dimensionOffset);
      OreUiPaint.scrollbar(g, mainX + mainWidth - 6, listTop, listBottom, filtered.size(), rows, offset);
   }

   private void renderDialog(GuiGraphics g) {
      g.fill(0, 0, width, height, OreUiPaint.SCRIM);
      OreUiPaint.panel(g, font, label("forget_title"), dialogX, dialogY, dialogWidth, dialogHeight, OreUiPaint.FOOTER);
      int y = dialogY + OreUiPaint.HEADER + 12;
      for (FormattedCharSequence line : font.split(dialogDescription(), dialogWidth - 24)) {
         if (y + font.lineHeight >= dialogY + dialogHeight - OreUiPaint.FOOTER) break;
         g.drawString(font, line, dialogX + 12, y, OreUiPaint.TEXT, false);
         y += 12;
      }
   }

   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
   }

   public static Component waystoneName(IWaystone stone) {
      String alias = WaystoneIcons.alias(stone);
      if (alias != null) return Component.literal(alias);
      String name = stone.getName();
      if (name != null && !name.isBlank()) {
         return I18n.exists(name) ? Component.translatable(name) : Component.literal(name);
      } else {
         return label("unnamed");
      }
   }

   static Component location(IWaystone stone) {
      BlockPos pos = stone.getPos();
      return dimensionName(stone.getDimension().location().toString()).copy()
            .append(" · " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
   }

   public static Component dimensionName(String dimension) {
      ResourceLocation id = ResourceLocation.parse(dimension);
      String path = id.getPath().replace('/', '.');
      if (id.getNamespace().equals("minecraft") && Set.of("overworld", "the_nether", "the_end").contains(id.getPath())) {
         return label("dimension.minecraft." + path);
      } else {
         for (String key : List.of(
            "dimension." + id.getNamespace() + "." + path,
            "dimension." + id.getNamespace() + "." + path + ".name",
            "gui.waystones_better_ui.dimension." + id.getNamespace() + "." + path,
            "biome." + id.getNamespace() + "." + path
         )) {
            if (I18n.exists(key)) {
               return Component.translatable(key);
            }
         }

         return Component.literal(dimension);
      }
   }

   private class ActionButton extends Button {
      boolean selected;
      boolean pressed;
      boolean gold;
      boolean red;
      WaystoneBrowserScreen.Icon icon = WaystoneBrowserScreen.Icon.NONE;

      ActionButton(int x, int y, int width, int height, Component name, Runnable action) {
         super(x, y, width, height, name, button -> action.run(), Button.DEFAULT_NARRATION);
      }

      public boolean mouseClicked(double x, double y, int button) {
         boolean handled = super.mouseClicked(x, y, button);
         this.pressed = handled;
         return handled;
      }

      public boolean mouseReleased(double x, double y, int button) {
         this.pressed = false;
         return super.mouseReleased(x, y, button);
      }

      public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         boolean hover = highlighted();
         if (icon == Icon.CLOSE) {
            OreUiPaint.close(g, getX(), getY(), width, height, hover);
            return;
         }
         int color = selected ? OreUiPaint.INK : OreUiPaint.TEXT;
         if (gold) color = OreUiPaint.GOLD;
         if (red) color = OreUiPaint.WARNING;
         if (!active) color = OreUiPaint.MUTED;
         if (contextStone != null && overlay.contains(this)) {
            if (hover) {
               g.fill(getX(), getY(), getX() + width, getY() + height, OreUiPaint.HOVER);
               g.renderOutline(getX(), getY(), width, height, OreUiPaint.TEXT);
            }
            OreUiPaint.text(g, font, getMessage(), getX() + 8, getY() + 7, width - 16, color, 1);
            return;
         }
         int shift = pressed && active ? 2 : 0;
         OreUiPaint.button(g, getX(), getY(), width, height, selected, hover, pressed, active);
         if (icon == Icon.NONE) {
            OreUiPaint.centered(g, font, getMessage(), getX() + 4, getY() + (height - 10) / 2 + shift, width - 8, color, 1);
            if (selected) g.fill(getX() + 1, getY() + height - 3, getX() + width - 1, getY() + height - 1, OreUiPaint.INK);
         } else {
            renderIcon(g, color, shift);
         }
      }

      boolean highlighted() {
         return active && minecraft.screen == WaystoneBrowserScreen.this && (isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard())
               && (dialog == null && contextStone == null || overlay.contains(this));
      }

      private void renderIcon(GuiGraphics g, int color, int shift) {
         int cx = this.getX() + this.getWidth() / 2;
         int cy = this.getY() + (this.getHeight() - 2) / 2 + shift;
         int c = 0xFF000000 | color;
         if (this.icon == WaystoneBrowserScreen.Icon.STAR) {
            OreUiPaint.star(g, cx - 4, cy - 4, color, this.gold);
         } else if (this.icon == WaystoneBrowserScreen.Icon.MORE) {
            for (int i = -1; i <= 1; i++) {
               g.fill(cx - 1, cy + i * 4 - 1, cx + 1, cy + i * 4 + 1, c);
            }
         } else {
            for (int i = 0; i <= 3; i++) {
               int dx = this.icon == WaystoneBrowserScreen.Icon.PREVIOUS ? i - 2 : 2 - i;
               g.fill(cx + dx, cy - i, cx + dx + 1, cy - i + 1, c);
               g.fill(cx + dx, cy + i, cx + dx + 1, cy + i + 1, c);
            }
         }
      }
   }

   private final class CategoryButton extends WaystoneBrowserScreen.ActionButton {
      private final String id;
      private final int count;

      CategoryButton(int x, int y, int width, String id, Component name, int count, boolean selected, Runnable action) {
         super(x, y, width, DIMENSION_HEIGHT - 2, name, action);
         this.id = id;
         this.selected = selected;
         this.count = count;
      }

      @Override
      public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         boolean hover = highlighted();
         boolean held = pressed || id != null && id.equals(dimensionGesture.id());
         if (selected || hover || held) {
            g.fill(getX(), getY(), getX() + width, getY() + height, selected ? OreUiPaint.SELECTED : OreUiPaint.SURFACE);
            if (selected) g.fill(getX(), getY(), getX() + 3, getY() + height, OreUiPaint.SELECTED_EDGE);
            if (hover) g.renderOutline(getX(), getY(), width, height, OreUiPaint.TEXT);
         }
         Component amount = Component.literal(Integer.toString(count));
         int countWidth = font.width(amount);
         int textY = getY() + 7 + (held ? 1 : 0);
         int available = width - countWidth - 16;
         OreUiPaint.text(g, font, getMessage(), getX() + 6, textY, available, selected ? OreUiPaint.INK : OreUiPaint.TEXT, 1);
         OreUiPaint.text(g, font, amount, getX() + width - countWidth - 6, textY, countWidth,
               selected ? OreUiPaint.SECONDARY_INK : OreUiPaint.MUTED, 1);
         if (hover && font.width(getMessage()) > available) setTooltipForNextRenderPass(getMessage());
      }
   }

   private final class DestinationButton extends WaystoneBrowserScreen.ActionButton {
      private final IWaystone stone;
      private final int cost;
      private final Component status;
      private final boolean current;

      DestinationButton(int x, int y, int width, IWaystone stone) {
         super(
            x,
            y,
            width,
            ROW_FACE,
            WaystoneBrowserScreen.waystoneName(stone),
            () -> {
               if (!WaystoneBrowserScreen.this.selectionSent
                  && WaystoneBrowserScreen.this.minecraft.player != null
                  && WaystoneBrowserScreen.this.minecraft.player.containerMenu == WaystoneBrowserScreen.this.menu) {
                  WaystoneBrowserScreen.this.selectionSent = true;
                  Balm.getNetworking().sendToServer(new SelectWaystoneMessage(stone.getWaystoneUid()));
               }
            }
         );
         this.stone = stone;
         this.cost = PlayerWaystoneManager.predictExperienceLevelCost(
            WaystoneBrowserScreen.this.minecraft.player,
            stone,
            WaystoneBrowserScreen.this.menu.getWarpMode(),
            WaystoneBrowserScreen.this.menu.getWaystoneFrom()
         );
         this.current = WaystoneBrowserScreen.this.menu.getWaystoneFrom() != null
            && stone.getWaystoneUid().equals(WaystoneBrowserScreen.this.menu.getWaystoneFrom().getWaystoneUid());
         boolean allowed = PlayerWaystoneManager.mayTeleportToWaystone(WaystoneBrowserScreen.this.minecraft.player, stone);
         boolean affordable = WaystoneBrowserScreen.this.minecraft.player.getAbilities().instabuild
            || WaystoneBrowserScreen.this.minecraft.player.experienceLevel >= this.cost;
         this.active = !this.current && allowed && affordable;
         this.status = this.current
            ? WaystoneBrowserScreen.label("current")
            : (
               !allowed
                  ? WaystoneBrowserScreen.label("unavailable")
                  : (
                     !affordable
                        ? WaystoneBrowserScreen.label("insufficient_xp", this.cost)
                        : (this.cost > 0 ? WaystoneBrowserScreen.label("xp", this.cost) : WaystoneBrowserScreen.label("free"))
                  )
            );
      }

      @Override
      public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         boolean held = stone.getWaystoneUid().equals(entryGesture.id());
         OreUiPaint.button(g, getX(), getY(), width, height, current, highlighted(), held, active || current);
         int top = getY() + (held && (active || current) ? 2 : 0);
         WaystoneIcons.draw(g, WaystoneIcons.resolve(stone), getX() + 8, top + 7, 16);
         int feeWidth = Math.min(font.width(status), (width - 48) / 2);
         int feeX = getX() + width - 8 - feeWidth;
         int textWidth = width - 48 - feeWidth;
         int textColor = stone.isGlobal() ? OreUiPaint.GOLD : OreUiPaint.TEXT;
         if (!active) textColor = current ? OreUiPaint.INK : OreUiPaint.MUTED;
         BlockPos pos = stone.getPos();
         Component detail = dimension == null ? location(stone) : Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
         OreUiPaint.text(g, font, getMessage(), getX() + 32, top + 5, textWidth, textColor, 1);
         OreUiPaint.text(g, font, detail, getX() + 32, top + 17, textWidth,
               current ? OreUiPaint.SECONDARY_INK : OreUiPaint.MUTED, 1);
         int feeColor = active ? OreUiPaint.BLUE : OreUiPaint.MUTED;
         if (current) feeColor = OreUiPaint.SECONDARY_INK;
         else if (cost > minecraft.player.experienceLevel && !minecraft.player.getAbilities().instabuild) feeColor = OreUiPaint.WARNING;
         OreUiPaint.text(g, font, status, feeX, top + 11, feeWidth, feeColor, 1);
         if (isHovered() && !entryGesture.active() && (font.width(getMessage()) > textWidth
               || font.width(detail) > textWidth || font.width(status) > feeWidth)) {
            setTooltipForNextRenderPass(getMessage().copy().append("\n").append(location(stone)).append("\n").append(status));
         }
      }
   }

   private static enum Dialog {
      FORGET;
   }

   private static enum Icon {
      NONE,
      CLOSE,
      PREVIOUS,
      NEXT,
      STAR,
      MORE;
   }
}
