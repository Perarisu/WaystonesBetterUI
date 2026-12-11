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
import net.blay09.mods.waystones.core.WaystoneEditPermissions;
import net.blay09.mods.waystones.core.WaystoneManager;
import net.blay09.mods.waystones.menu.WaystoneSelectionMenu;
import net.blay09.mods.waystones.network.message.RequestEditWaystoneMessage;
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
   private static final int ROW_HEIGHT = 31;
   private static final int ROW_FACE = 29;
   private static final int DIMENSION_HEIGHT = 19;
   private static final float SMALL = 0.7777778F;
   private static final float CATEGORY = 0.8888889F;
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
      this.imageWidth = 390;
      this.imageHeight = 306;
      this.contentScale = Math.min(1.0F, Math.min(((float)this.width - 12.0F) / (float)this.imageWidth, ((float)this.height - 12.0F) / (float)this.imageHeight));
      this.width = Math.round((float)this.width / this.contentScale);
      this.height = Math.round((float)this.height / this.contentScale);
      super.init();
      this.content.clear();
      this.overlay.clear();
      this.contextStone = null;
      this.sidebarWidth = this.imageWidth >= 380 ? 98 : 88;
      this.mainX = this.leftPos + 10 + this.sidebarWidth + 8;
      this.mainWidth = this.imageWidth - (this.mainX - this.leftPos) - 10;
      this.bodyTop = this.topPos + 59;
      this.listTop = this.bodyTop + 26;
      this.footerY = this.topPos + this.imageHeight - 27;
      this.rows = Math.max(1, Math.min(6, (this.footerY - 7 - this.listTop + 2) / 31));
      this.listBottom = this.listTop + this.rows * 31 - 2;
      this.sidebarBottom = this.footerY - 6;
      this.dimensionRows = Math.max(1, (this.sidebarBottom - this.bodyTop - 4) / 19);
      this.allTab = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(
            this.leftPos + 10, this.topPos + 30, (this.imageWidth - 20) / 2, 22, label("all"), () -> this.changePage(false)
         )
      );
      this.favoritesTab = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(
            this.allTab.getX() + this.allTab.getWidth(),
            this.allTab.getY(),
            this.imageWidth - 20 - this.allTab.getWidth(),
            22,
            label("favorites"),
            () -> this.changePage(true)
         )
      );
      WaystoneBrowserScreen.ActionButton close = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(this.leftPos + this.imageWidth - 25, this.topPos + 3, 20, 20, label("close"), this::onClose)
      );
      close.icon = WaystoneBrowserScreen.Icon.CLOSE;
      close.plain = true;
      IWaystone source = this.menu.getWaystoneFrom();
      if (source != null && this.mayRename(source)) {
         this.addRenderableWidget(
            new WaystoneBrowserScreen.ActionButton(
               this.leftPos + 10, this.footerY + 4, 29, 18, label("edit"), () -> this.editSource(source)
            )
         );
      }

      this.search = new EditBox(this.font, this.mainX + 17, this.bodyTop + 5, this.mainWidth - 36, 12, label("search"));
      this.search.setBordered(false);
      this.search.setTextColor(15790320);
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
            this.mainX + this.mainWidth - 17, this.bodyTop + 3, 14, 14, label("clear_search"), () -> this.search.setValue("")
         )
      );
      this.clearSearch.icon = WaystoneBrowserScreen.Icon.CLOSE;
      this.clearSearch.plain = true;
      this.previous = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(this.leftPos + this.imageWidth - 51, this.footerY + 4, 18, 18, label("previous"), () -> this.move(-this.rows))
      );
      this.previous.icon = WaystoneBrowserScreen.Icon.PREVIOUS;
      this.next = (WaystoneBrowserScreen.ActionButton)this.addRenderableWidget(
         new WaystoneBrowserScreen.ActionButton(this.leftPos + this.imageWidth - 28, this.footerY + 4, 18, 18, label("next"), () -> this.move(this.rows))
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
            this.leftPos + 11,
            this.bodyTop + 3 + row * 19,
            this.sidebarWidth - 9,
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

      int rowWidth = this.mainWidth - 7;

      for (int row = 0; row < this.rows && row + this.offset < this.filtered.size(); row++) {
         IWaystone stone = this.stones.get(this.filtered.get(row + this.offset).id());
         int y = this.listTop + row * 31;
         this.addContent(new WaystoneBrowserScreen.DestinationButton(this.mainX, y, rowWidth - 39, stone));
         WaystoneBrowserScreen.ActionButton star = new WaystoneBrowserScreen.ActionButton(
            this.mainX + rowWidth - 36,
            y,
            20,
            29,
            label(this.favorites.contains(stone.getWaystoneUid()) ? "unfavorite" : "favorite"),
            () -> this.toggleFavorite(stone.getWaystoneUid())
         );
         star.icon = WaystoneBrowserScreen.Icon.STAR;
         star.gold = this.favorites.contains(stone.getWaystoneUid());
         this.addContent(star);
         WaystoneBrowserScreen.ActionButton more = new WaystoneBrowserScreen.ActionButton(
            this.mainX + rowWidth - 13, y, 13, 29, label("more"), () -> this.openContext(stone, y)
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

   private void editSource(IWaystone source) {
      if (this.minecraft.player != null && this.minecraft.player.containerMenu == this.menu && this.mayRename(source)) {
         Balm.getNetworking().sendToServer(new RequestEditWaystoneMessage(source.getWaystoneUid()));
      }
   }

   private boolean mayRename(IWaystone stone) {
      return PlayerWaystoneManager.mayEditWaystone(this.minecraft.player, this.minecraft.level, stone) == WaystoneEditPermissions.ALLOW;
   }

   private boolean mayForget(IWaystone stone) {
      return !this.shared && (!stone.isGlobal() || this.minecraft.player.getAbilities().instabuild);
   }

   private void openContext(IWaystone stone, int rowY) {
      this.closeContext();
      this.contextStone = stone.getWaystoneUid();
      this.menuHeight = this.mayForget(stone) ? 107 : 81;
      this.menuX = this.leftPos + this.imageWidth - 128;
      this.menuY = rowY + 29 + 2;
      if (this.menuY + this.menuHeight > this.footerY - 2) {
         this.menuY = rowY - this.menuHeight - 2;
      }

      this.menuY = Math.max(this.bodyTop, this.menuY);
      int index = WaystoneBrowserModel.indexOf(this.filtered, stone.getWaystoneUid());
      WaystoneBrowserScreen.ActionButton top = new WaystoneBrowserScreen.ActionButton(
         this.menuX + 4, this.menuY + 4, 110, 21, label("move_top"), () -> this.reorderToTop(stone)
      );
      top.active = index > 0;
      this.addOverlay(top);
      WaystoneBrowserScreen.ActionButton up = new WaystoneBrowserScreen.ActionButton(
         this.menuX + 4, this.menuY + 30, 110, 21, label("move_up"), () -> this.reorder(stone, -1)
      );
      up.active = index > 0;
      this.addOverlay(up);
      WaystoneBrowserScreen.ActionButton down = new WaystoneBrowserScreen.ActionButton(
         this.menuX + 4, this.menuY + 56, 110, 21, label("move_down"), () -> this.reorder(stone, 1)
      );
      down.active = index >= 0 && index + 1 < this.filtered.size();
      this.addOverlay(down);
      if (this.mayForget(stone)) {
         WaystoneBrowserScreen.ActionButton forget = new WaystoneBrowserScreen.ActionButton(
            this.menuX + 4, this.menuY + 82, 110, 21, label("forget_action"), () -> this.openDialog(WaystoneBrowserScreen.Dialog.FORGET, stone)
         );
         forget.red = true;
         this.addOverlay(forget);
      }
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
            this.openContext(stone, this.listTop + (index - this.offset) * 31);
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
      this.dialogWidth = Math.min(246, this.imageWidth - 24);
      int lines = this.font.split(this.dialogDescription(), this.dialogWidth - 24).size();
      this.dialogHeight = 31 + lines * 12 + 10 + 23 + 12;
      this.dialogX = this.leftPos + (this.imageWidth - this.dialogWidth) / 2;
      this.dialogY = this.topPos + (this.imageHeight - this.dialogHeight) / 2;

      int actionY = this.dialogY + this.dialogHeight - 35;
      int buttonWidth = (this.dialogWidth - 28) / 2;
      this.addOverlay(new WaystoneBrowserScreen.ActionButton(this.dialogX + 12, actionY, buttonWidth, 23, label("cancel"), this::closeDialog));
      this.confirm = new WaystoneBrowserScreen.ActionButton(
         this.dialogX + 16 + buttonWidth,
         actionY,
         buttonWidth,
         23,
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
            int delta = !hasShiftDown() && key != 265 ? 1 : -1;
            this.setFocused((GuiEventListener)focusable.get(Math.floorMod(index + delta, focusable.size())));
         }

         return true;
      } else if (key != 257 && key != 335) {
         return true;
      } else {
         if (this.getFocused() instanceof WaystoneBrowserScreen.ActionButton b && b.active) {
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
            && x >= (double)(this.leftPos + 10)
            && x < (double)(this.leftPos + this.imageWidth - 10)) {
            this.locateSource = false;
            int step = amount > 0.0 ? -1 : 1;
            if (x < (double)(this.mainX - 5)) {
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
         if (button == 0 && y >= (double)this.bodyTop && y < (double)this.sidebarBottom) {
            if (this.dimensions.size() > this.dimensionRows && x >= (double)(this.mainX - 12) && x < (double)(this.mainX - 6)) {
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
         if (this.getFocused() != null && !this.children().contains(this.getFocused())) {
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
      return x >= (double)(this.leftPos + 11)
         && x < (double)(this.leftPos + 11 + this.sidebarWidth - 9)
         && y >= (double)this.bodyTop
         && y < (double)this.sidebarBottom;
   }

   private int dimensionDropGap(double y) {
      int gap = this.dimensionOffset + (int)Math.floor((y - (double)this.bodyTop - 3.0 + 9.5) / 19.0);
      return Math.max(1, Math.min(gap, this.dimensions.size()));
   }

   private boolean inEntryList(double x, double y) {
      return x >= (double)this.mainX && x < (double)(this.mainX + this.mainWidth - 46) && y >= (double)this.listTop && y < (double)this.listBottom;
   }

   private int dropGap(double y) {
      return Math.max(0, Math.min(this.filtered.size(), this.offset + (int)Math.floor((y - (double)this.listTop + 15.5) / 31.0)));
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
      int track = bottom - top;
      int thumb = Math.max(14, track * visible / total);
      double position = Math.max(0.0, Math.min(1.0, (y - (double)top - (double)thumb / 2.0) / (double)Math.max(1, track - thumb)));
      int target = (int)Math.round(position * (double)Math.max(0, total - visible));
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
      this.renderBackground(g);
      super.render(g, mouseX, mouseY, partialTick);
      this.renderEntryGesture(g);
      this.renderDimensionGesture(g);
      if (this.dialog != null || this.contextStone != null) {
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 300.0F);
         if (this.dialog != null) {
            this.renderDialog(g);
         } else {
            OreUiPaint.frame(g, this.menuX, this.menuY, 118, this.menuHeight, -12039862);
         }

         for (AbstractWidget widget : this.overlay) {
            widget.render(g, mouseX, mouseY, partialTick);
         }

         g.pose().popPose();
      }

      if (this.toast != null && System.currentTimeMillis() < this.toastUntil) {
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 500.0F);
         g.fill(this.leftPos + 8, this.footerY - 18, this.leftPos + this.imageWidth - 8, this.footerY, -11326677);
         OreUiPaint.text(g, this.font, this.toast, this.leftPos + 13, this.footerY - 13, this.imageWidth - 26, 16758711, 0.7777778F);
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
                     g.fill(widget.getX(), widget.getY() + 29 - 3, widget.getX() + progress, widget.getY() + 29 - 1, -5388824);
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
                  int lineY = Math.max(this.listTop, Math.min(this.listBottom - 2, this.listTop + (this.dropGap(this.entryGesture.y()) - this.offset) * 31 - 1));
                  g.fill(this.mainX, lineY, this.mainX + this.mainWidth - 46, lineY + 2, -5388824);
               }

               int x = this.mainX + 3;
               int y = Math.max(this.listTop + 2, Math.min(this.listBottom - 29 - 2, (int)this.entryGesture.y() - 14));
               OreUiPaint.frame(g, x, y, this.mainWidth - 52, 29, inside ? -5388824 : -12039862);
               OreUiPaint.text(g, this.font, waystoneName(stone), x + 7, y + 5, this.mainWidth - 66, inside ? 1583940 : 15790320, 1.0F);
               OreUiPaint.text(
                  g, this.font, label(inside ? "drop_to_move" : "drop_cancel"), x + 7, y + 18, this.mainWidth - 66, inside ? 4676472 : 11645621, 0.7777778F
               );
               g.pose().popPose();
            }
         }
      }
   }

   private void renderDimensionGesture(GuiGraphics g) {
      if (this.dimensionGesture.active()) {
         if (this.dimensionGesture.dragging()) {
            int x = this.leftPos + 11;
            int width = this.sidebarWidth - 9;
            boolean inside = this.inDimensionList(this.dimensionGesture.x(), this.dimensionGesture.y());
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 250.0F);
            if (inside) {
               int gap = this.dimensionDropGap(this.dimensionGesture.y());
               int lineY = Mth.clamp(this.bodyTop + 2 + (gap - this.dimensionOffset) * 19, this.bodyTop, this.sidebarBottom - 2);
               g.fill(x, lineY, x + width, lineY + 2, -5388824);
            }

            int y = Mth.clamp((int)this.dimensionGesture.y() - 9, this.bodyTop + 2, this.sidebarBottom - 20);
            OreUiPaint.frame(g, x + 2, y, width - 4, 18, inside ? -5388824 : -12039862);
            OreUiPaint.text(g, this.font, dimensionName(this.dimensionGesture.id()), x + 6, y + 5, width - 12, inside ? 1583940 : 15790320, 0.8888889F);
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
      g.fill(this.leftPos, this.topPos + 3, this.leftPos + this.imageWidth, this.topPos + this.imageHeight + 3, -14803425);
      OreUiPaint.frame(g, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, -13553101);
      g.fill(this.leftPos + 2, this.topPos + 2, this.leftPos + this.imageWidth - 2, this.topPos + 25, -12039862);
      g.fill(this.leftPos + 2, this.footerY, this.leftPos + this.imageWidth - 2, this.topPos + this.imageHeight - 2, -12039862);
      g.fill(this.leftPos + 2, this.footerY, this.leftPos + this.imageWidth - 2, this.footerY + 1, -9605778);
      OreUiPaint.centered(g, this.font, label("title"), this.leftPos + 30, this.topPos + 9, this.imageWidth - 60, 15790320, 1.1111112F);
      g.fill(this.leftPos + 10, this.bodyTop, this.mainX - 7, this.sidebarBottom, -14408667);
      g.fill(this.mainX, this.bodyTop, this.mainX + this.mainWidth, this.bodyTop + 20, -14803425);
      g.fill(this.mainX + 1, this.bodyTop + 2, this.mainX + this.mainWidth - 1, this.bodyTop + 19, -13553101);
      if (this.search.isFocused() && this.dialog == null) {
         g.renderOutline(this.mainX - 1, this.bodyTop - 1, this.mainWidth + 2, 22, -986896);
      }

      int sx = this.mainX + 5;
      int sy = this.bodyTop + 6;
      g.renderOutline(sx, sy, 6, 6, -3092012);
      g.fill(sx + 5, sy + 5, sx + 8, sy + 7, -3092012);
      if (this.search.getValue().isEmpty()) {
         // A borderless EditBox can gain focus immediately. Leave room for its blinking caret.
         int caretSpace = this.font.width("_") + 2;
         OreUiPaint.text(g, this.font, this.search.getMessage(), this.search.getX() + caretSpace,
            this.search.getY(), this.search.getWidth() - caretSpace, OreUiPaint.MUTED, 1.0F);
      }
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
      int rangeWidth = OreUiPaint.textWidth(this.font, range, 0.7777778F);
      int rangeX = this.previous.getX() - 6 - rangeWidth;
      OreUiPaint.text(g, this.font, range, rangeX, this.footerY + 10, rangeWidth, 11645621, 0.7777778F);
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

      int locationX = this.leftPos + (source != null && this.mayRename(source) ? 44 : 11);
      OreUiPaint.text(g, this.font, location, locationX, this.footerY + 10, Math.max(0, rangeX - locationX - 8), 11645621, 0.7777778F);
      this.scrollbar(g, this.mainX - 12, this.bodyTop, this.sidebarBottom, this.dimensions.size(), this.dimensionRows, this.dimensionOffset);
      this.scrollbar(g, this.mainX + this.mainWidth - 6, this.listTop, this.listBottom, this.filtered.size(), this.rows, this.offset);
   }

   private void renderDialog(GuiGraphics g) {
      g.fill(this.leftPos + 1, this.topPos + 1, this.leftPos + this.imageWidth - 1, this.topPos + this.imageHeight - 1, -1728053248);
      OreUiPaint.frame(g, this.dialogX, this.dialogY, this.dialogWidth, this.dialogHeight, -12039862);
      OreUiPaint.text(
         g,
         this.font,
         label("forget_title"),
         this.dialogX + 12,
         this.dialogY + 12,
         this.dialogWidth - 24,
         15790320,
         1.0F
      );
      int y = this.dialogY + 31;

      for (FormattedCharSequence line : this.font.split(this.dialogDescription(), this.dialogWidth - 24)) {
         g.drawString(this.font, line, this.dialogX + 12, y, 11645621, false);
         y += 12;
      }

   }

   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
   }

   private void scrollbar(GuiGraphics g, int x, int top, int bottom, int total, int visible, int first) {
      if (total > visible) {
         int height = bottom - top;
         int thumb = Math.max(14, height * visible / total);
         int y = top + (height - thumb) * first / (total - visible);
         g.fill(x, top, x + 6, bottom, -14803425);
         g.fill(x + 2, top, x + 4, bottom, -12039862);
         OreUiPaint.frame(g, x, y, 6, thumb, -3092012);
      }
   }

   private static Component waystoneName(IWaystone stone) {
      String name = stone.getName();
      if (name != null && !name.isBlank()) {
         return I18n.exists(name) ? Component.translatable(name) : Component.literal(name);
      } else {
         return label("unnamed");
      }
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
      boolean plain;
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
         boolean hover = this.isHoveredOrFocused()
            && (
               WaystoneBrowserScreen.this.dialog == null && WaystoneBrowserScreen.this.contextStone == null
                  || WaystoneBrowserScreen.this.overlay.contains(this)
            );
         if (!this.plain) {
            OreUiPaint.button(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.selected, hover, this.pressed, this.active);
         } else if (hover) {
            g.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), -10987430);
         }

         int color = !this.active
            ? 8224384
            : (
               this.gold
                  ? 16769397
                  : (
                     this.red
                        ? 16030619
                        : (
                           this.selected
                              ? 1583940
                              : (this.icon != WaystoneBrowserScreen.Icon.STAR && this.icon != WaystoneBrowserScreen.Icon.MORE ? 15790320 : 11645621)
                        )
                  )
            );
         int shift = this.pressed && this.active ? 2 : 0;
         if (this.icon == WaystoneBrowserScreen.Icon.NONE) {
            float scale = this.getHeight() < 21 ? 0.8888889F : 1.0F;
            OreUiPaint.centered(
               g,
               WaystoneBrowserScreen.this.font,
               this.getMessage(),
               this.getX() + 4,
               this.getY() + (this.getHeight() - (int)(9.0F * scale)) / 2 - 1 + shift,
               this.getWidth() - 8,
               color,
               scale
            );
         } else {
            this.renderIcon(g, color, shift);
         }

         if (this.isFocused() && WaystoneBrowserScreen.this.dialog == null && WaystoneBrowserScreen.this.contextStone == null) {
            g.renderOutline(this.getX() - 1, this.getY() - 1, this.getWidth() + 2, this.getHeight() + 2, -986896);
         }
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
         } else if (this.icon == WaystoneBrowserScreen.Icon.CLOSE) {
            for (int i = -3; i <= 3; i++) {
               g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
               g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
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
         super(x, y, width, 18, name, action);
         this.id = id;
         this.selected = selected;
         this.count = count;
      }

      @Override
      public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         boolean hover = this.isHoveredOrFocused() && WaystoneBrowserScreen.this.dialog == null && WaystoneBrowserScreen.this.contextStone == null;
         boolean held = this.pressed || this.id != null && this.id.equals(WaystoneBrowserScreen.this.dimensionGesture.id());
         OreUiPaint.button(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.selected, hover, held, true);
         Component amount = Component.literal(Integer.toString(this.count));
         int countWidth = OreUiPaint.textWidth(WaystoneBrowserScreen.this.font, amount, 0.7777778F);
         int shift = held ? 2 : 0;
         OreUiPaint.text(
            g,
            WaystoneBrowserScreen.this.font,
            this.getMessage(),
            this.getX() + 4,
            this.getY() + 5 + shift,
            this.getWidth() - countWidth - 13,
            this.selected ? 1583940 : 15790320,
            0.8888889F
         );
         OreUiPaint.text(
            g,
            WaystoneBrowserScreen.this.font,
            amount,
            this.getX() + this.getWidth() - countWidth - 4,
            this.getY() + 6 + shift,
            countWidth,
            this.selected ? 4676472 : 11645621,
            0.7777778F
         );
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
            29,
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
         boolean hover = this.isHoveredOrFocused() && WaystoneBrowserScreen.this.dialog == null && WaystoneBrowserScreen.this.contextStone == null;
         boolean held = this.stone.getWaystoneUid().equals(WaystoneBrowserScreen.this.entryGesture.id());
         OreUiPaint.button(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.current, hover, held, this.active || this.current);
         int shift = held && this.active ? 2 : 0;
         OreUiPaint.text(
            g,
            WaystoneBrowserScreen.this.font,
            WaystoneBrowserScreen.waystoneName(this.stone),
            this.getX() + 7,
            this.getY() + 4 + shift,
            this.getWidth() - 14,
            this.current ? 1583940 : (!this.active ? 11645621 : (this.stone.isGlobal() ? 16769397 : 15790320)),
            1.0F
         );
         int feeWidth = Math.min(OreUiPaint.textWidth(WaystoneBrowserScreen.this.font, this.status, 0.7777778F), (this.getWidth() - 14) * 46 / 100);
         int feeX = this.getX() + this.getWidth() - 7 - feeWidth;
         BlockPos pos = this.stone.getPos();
         String place = WaystoneBrowserScreen.this.dimension == null
            ? WaystoneBrowserScreen.dimensionName(this.stone.getDimension().location().toString()).getString() + " · "
            : "";
         Component detail = Component.literal(place + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
         OreUiPaint.text(
            g,
            WaystoneBrowserScreen.this.font,
            detail,
            this.getX() + 7,
            this.getY() + 17 + shift,
            Math.max(0, feeX - this.getX() - 14),
            this.current ? 4676472 : 11645621,
            0.7777778F
         );
         OreUiPaint.text(
            g,
            WaystoneBrowserScreen.this.font,
            this.status,
            feeX,
            this.getY() + 17 + shift,
            feeWidth,
            this.current
               ? 4676472
               : (
                  this.active
                     ? 11851252
                     : (
                        this.cost > WaystoneBrowserScreen.this.minecraft.player.experienceLevel
                              && !WaystoneBrowserScreen.this.minecraft.player.getAbilities().instabuild
                           ? 16018797
                           : 11645621
                     )
               ),
            0.7777778F
         );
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
