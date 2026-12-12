/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import io.github.perarisu.waystonesbetterui.client.OreButton.Kind;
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
import net.minecraft.client.gui.components.EditBox;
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
   private static final int LIST_TOP = OreUiPaint.HEADER + TAB_HEIGHT + 8 + OreUiPaint.CONTROL + 6;
   private static final int OPTION_HEIGHT = 20;
   private final OreButton.Press press = new OreButton.Press(this);
   private final OreTooltip tips = new OreTooltip();
   private final Map<UUID, OreButton> moreButtons = new LinkedHashMap<>();
   private final WaystoneFavoriteStore store;
   private final String profile;
   private final boolean shared;
   private final Set<UUID> forgotten = new HashSet<>();
   private final List<AbstractWidget> content = new ArrayList<>();
   private final List<OreButton> overlay = new ArrayList<>();
   private Set<UUID> favorites;
   private Map<UUID, IWaystone> stones = new LinkedHashMap<>();
   private List<WaystoneBrowserModel.Entry> entries = List.of();
   private List<WaystoneBrowserModel.Entry> filtered = List.of();
   private List<String> dimensions = List.of();
   private List<String> allDimensions = List.of();
   private EditBox search;
   private OreButton allTab;
   private OreButton favoritesTab;
   private OreButton previous;
   private OreButton next;
   private OreButton clearSearch;
   private Page otherPage = new Page(null, 0, 0);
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
   private int menuWidth;
   private int menuHeight;
   private int dialogX;
   private int dialogY;
   private int dialogWidth;
   private int dialogHeight;
   private List<FormattedCharSequence> dialogLines = List.of();
   private int dialogOffset;
   private int dialogRows;
   private int ticks;
   private OreScroll.Drag scrollbarDrag;
   private boolean draggingDimensions;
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
      this.imageWidth = Mth.clamp(this.width - 16, 304, 448);
      int fixedHeight = LIST_TOP + 4 + FOOTER;
      int capacity = Mth.clamp((this.height - 8 - fixedHeight) / ROW_HEIGHT, 3, 6);
      this.rows = Mth.clamp(menu.getWaystones().size(), 3, capacity);
      this.imageHeight = fixedHeight + this.rows * ROW_HEIGHT;
      this.contentScale = Math.min(1.0F, Math.min(Math.max(1, this.width - 8) / (float) this.imageWidth,
            Math.max(1, this.height - 8) / (float) this.imageHeight));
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
      int half = imageWidth / 2;
      int tabTop = topPos + OreUiPaint.HEADER;
      allTab = addRenderableWidget(new OreButton(press, Kind.TAB, leftPos + 1, tabTop, half, TAB_HEIGHT,
            label("all"), () -> changePage(false)));
      favoritesTab = addRenderableWidget(new OreButton(press, Kind.TAB, leftPos + half, tabTop, imageWidth - half - 1,
            TAB_HEIGHT, label("favorites"), () -> changePage(true)));
      addRenderableWidget(new OreButton(press, Kind.CLOSE, leftPos + imageWidth - 20, topPos + 4, 16, 16, label("close"), this::onClose));
      this.search = new OreTextField(this.font, this.mainX, this.bodyTop, this.mainWidth, OreUiPaint.CONTROL, label("search"), true);
      this.search.setMaxLength(128);
      this.search.setValue(this.query);
      this.search.setResponder(value -> {
         this.locateSource = false;
         this.query = value;
         this.offset = 0;
         this.otherPage = new Page(otherPage.dimension(), otherPage.dimensionOffset(), 0);
         this.closeContext();
         this.rebuildContent();
      });
      this.addRenderableWidget(this.search);
      clearSearch = addRenderableWidget(new OreButton(press, Kind.CLOSE, mainX + mainWidth - 18, bodyTop + 3,
            16, 16, label("clear_search"), () -> {
               search.setValue("");
               setFocused(search);
            }));
      previous = addRenderableWidget(new OreButton(press, Kind.PREVIOUS, leftPos + imageWidth - 52, footerY + 6,
            20, 20, label("previous"), () -> move(-rows)));
      next = addRenderableWidget(new OreButton(press, Kind.NEXT, leftPos + imageWidth - 28, footerY + 6,
            20, 20, label("next"), () -> move(rows)));
      this.rebuildContent();
      if (this.dialog != null) {
         this.buildDialog();
      }
   }

   private record Page(String dimension, int dimensionOffset, int offset) {}

   private void changePage(boolean favoritesPage) {
      if (favoritesPage == favoritesOnly) return;
      Page current = new Page(dimension, dimensionOffset, offset);
      this.locateSource = false;
      this.favoritesOnly = favoritesPage;
      this.dimension = otherPage.dimension();
      this.dimensionOffset = otherPage.dimensionOffset();
      this.offset = otherPage.offset();
      this.otherPage = current;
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
      this.moreButtons.clear();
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
         int rowTop = listTop + row * ROW_HEIGHT;
         int toolTop = rowTop + (ROW_FACE - TOOL_WIDTH) / 2;
         UUID id = stone.getWaystoneUid();
         this.addContent(new DestinationButton(mainX, rowTop, destinationWidth, stone));
         OreButton star = new OreButton(press, Kind.STAR, mainX + destinationWidth + 4, toolTop, TOOL_WIDTH, TOOL_WIDTH,
               label(favorites.contains(id) ? "unfavorite" : "favorite"), () -> toggleFavorite(id));
         star.selected = favorites.contains(id);
         this.addContent(star);
         OreButton more = new OreButton(press, Kind.MORE, mainX + rowWidth - TOOL_WIDTH, toolTop, TOOL_WIDTH, TOOL_WIDTH,
               label("more"), () -> openContext(stone));
         more.selected = id.equals(contextStone);
         moreButtons.put(id, more);
         this.addContent(more);
      }

      this.allTab.selected = !this.favoritesOnly;
      this.favoritesTab.selected = this.favoritesOnly;
      this.allTab.setMessage(label("all_count", this.entries.size()));
      this.favoritesTab.setMessage(label("favorites_count", this.entries.stream().filter(e -> this.favorites.contains(e.id())).count()));
      this.previous.active = this.offset > 0;
      this.next.active = this.offset + this.rows < this.filtered.size();
      this.previous.visible = this.next.visible = this.filtered.size() > this.rows;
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
      this.press.cancel();
      this.overlay.forEach(this::removeWidget);
      this.overlay.clear();
      this.setFocused(null);
   }

   private void closeContext() {
      if (this.contextStone != null) {
         OreButton trigger = moreButtons.get(contextStone);
         this.contextStone = null;
         this.clearOverlay();
         if (trigger != null) trigger.selected = false;
         setFocused(trigger);
      }
   }

   private boolean mayForget(IWaystone stone) {
      return !this.shared && (!stone.isGlobal() || this.minecraft.player.getAbilities().instabuild);
   }

   private void openContext(IWaystone stone) {
      this.closeContext();
      OreButton trigger = moreButtons.get(stone.getWaystoneUid());
      if (trigger == null) return;
      trigger.selected = true;
      this.contextStone = stone.getWaystoneUid();
      this.option("edit", () -> {
         this.closeContext();
         WaystoneEditor.open(stone);
      });
      int index = WaystoneBrowserModel.indexOf(this.filtered, stone.getWaystoneUid());
      this.option("move_top", () -> this.reorderToTop(stone)).active = index > 0;
      this.option("move_up", () -> this.reorder(stone, -1)).active = index > 0;
      this.option("move_down", () -> this.reorder(stone, 1)).active = index >= 0 && index + 1 < this.filtered.size();
      if (this.mayForget(stone)) {
         this.option("forget_action", () -> this.openDialog(Dialog.FORGET, stone));
      }
      menuHeight = overlay.size() * OPTION_HEIGHT + 2;
      int widest = overlay.stream().mapToInt(item -> font.width(item.getMessage())).max().orElse(0);
      menuWidth = Mth.clamp(widest + 26, 128, trigger.getX() - leftPos - 8);
      menuX = trigger.getX() + trigger.getWidth() - menuWidth;
      int below = trigger.getY() + trigger.getHeight() + 2;
      int above = trigger.getY() - menuHeight - 2;
      if (below + menuHeight <= footerY - 2) {
         menuY = below;
      } else if (above >= listTop) {
         menuY = above;
      } else {
         menuX = trigger.getX() - menuWidth - 2;
         menuY = Mth.clamp(trigger.getY(), listTop, footerY - menuHeight - 2);
      }
      for (int row = 0; row < overlay.size(); row++) {
         OreButton item = overlay.get(row);
         item.setX(menuX + 1);
         item.setY(menuY + 1 + row * OPTION_HEIGHT);
         item.setWidth(menuWidth - 2);
      }
      this.setFocused(this.overlay.get(0));
   }

   private OreButton option(String key, Runnable action) {
      OreButton button = new OreButton(press, key.equals("forget_action") ? Kind.REMOVE : Kind.COMMAND,
            0, 0, 0, OPTION_HEIGHT, label(key), action);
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
      int focusedAction = overlay.indexOf(getFocused());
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
            this.openContext(stone);
            if (focusedAction >= 0 && focusedAction < overlay.size() && overlay.get(focusedAction).active) {
               setFocused(overlay.get(focusedAction));
            }
         }
      }
   }

   private void openDialog(WaystoneBrowserScreen.Dialog nextDialog, IWaystone stone) {
      this.closeContext();
      this.dialog = nextDialog;
      this.dialogStone = stone.getWaystoneUid();
      this.dialogOffset = 0;
      this.buildDialog();
   }

   private Component dialogDescription() {
      IWaystone stone = this.stones.get(this.dialogStone);
      return label("forget_description", stone == null ? label("unnamed") : waystoneName(stone));
   }

   private void buildDialog() {
      this.clearOverlay();
      this.dialogWidth = Math.min(320, this.imageWidth - 16);
      this.dialogLines = font.split(dialogDescription(), dialogWidth - 24);
      int fixed = OreUiPaint.HEADER + 24 + OreUiPaint.FOOTER;
      this.dialogRows = Math.min(dialogLines.size(), (imageHeight - 8 - fixed) / 12);
      if (dialogRows < dialogLines.size()) dialogLines = font.split(dialogDescription(), dialogWidth - 36);
      dialogOffset = Mth.clamp(dialogOffset, 0, dialogLines.size() - dialogRows);
      this.dialogHeight = fixed + dialogRows * 12;
      this.dialogX = this.leftPos + (this.imageWidth - this.dialogWidth) / 2;
      this.dialogY = this.topPos + (this.imageHeight - this.dialogHeight) / 2;

      int actionY = dialogY + dialogHeight - (OreUiPaint.FOOTER + OreUiPaint.CONTROL) / 2;
      int buttonWidth = (this.dialogWidth - 28) / 2;
      addOverlay(new OreButton(press, Kind.CLOSE, dialogX + dialogWidth - 20, dialogY + 4, 16, 16, label("close"), this::closeDialog));
      OreButton cancel = new OreButton(press, Kind.SECONDARY, dialogX + 12, actionY, buttonWidth, OreUiPaint.CONTROL,
            label("cancel"), this::closeDialog);
      addOverlay(cancel);
      addOverlay(new OreButton(press, Kind.DANGER, dialogX + 16 + buttonWidth, actionY, buttonWidth,
            OreUiPaint.CONTROL, label("forget_action"), this::confirmDialog));
      setFocused(cancel);
   }

   private void addOverlay(OreButton widget) {
      this.overlay.add(widget);
      this.addWidget(widget);
   }

   private void closeDialog() {
      this.clearOverlay();
      setFocused(moreButtons.get(dialogStone));
      this.dialog = null;
      this.dialogStone = null;
      this.dialogLines = List.of();
      this.scrollbarDrag = null;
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
      this.toastUntil = Util.getMillis() + 3000L;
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
         this.closeContext();
         this.rebuildContent();
         if (dialog != null && !stones.containsKey(dialogStone)) closeDialog();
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
         } else if (getFocused() instanceof OreButton trigger && trigger.kind == Kind.MORE && (key == 264 || key == 265)) {
            trigger.onPress();
            if (key == 265) focusOverlay(269);
            return true;
         } else if ((this.getFocused() == this.allTab || this.getFocused() == this.favoritesTab)
               && (key >= 262 && key <= 265 || key == 268 || key == 269)) {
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
      } else if (key == 258 && contextStone != null) {
         closeContext();
         super.keyPressed(key, scanCode, modifiers);
         return true;
      } else if (dialog != null && (key == 266 || key == 267)) {
         scrollDialog(key == 266 ? -dialogRows : dialogRows);
         return true;
      } else if (key == 258 || key == 264 || key == 265 || key == 268 || key == 269
            || dialog != null && (key == 262 || key == 263)) {
         focusOverlay(key);
         return true;
      } else {
         if (overlay.contains(getFocused())) getFocused().keyPressed(key, scanCode, modifiers);
         return true;
      }
   }

   private void focusOverlay(int key) {
      List<OreButton> available = overlay.stream().filter(OreButton::isActive).toList();
      if (available.isEmpty()) return;
      int index = available.indexOf(getFocused());
      boolean backwards = key == 265 || key == 263 || key == 258 && hasShiftDown();
      if (backwards && index < 0) index = 0;
      int target = key == 268 ? 0 : key == 269 ? available.size() - 1
            : Math.floorMod(index + (backwards ? -1 : 1), available.size());
      setFocused(available.get(target));
   }

   private OreScroll dialogTrack() {
      int top = dialogY + OreUiPaint.HEADER + 12;
      return new OreScroll(dialogX + dialogWidth - 16, top, top + 12 * dialogRows, dialogLines.size(), dialogRows, dialogOffset);
   }

   private void scrollDialog(int amount) {
      dialogOffset = Mth.clamp(dialogOffset + amount, 0, dialogLines.size() - dialogRows);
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
      if (this.sortGesture().active() || scrollbarDrag != null) {
         return true;
      } else if (dialog != null) {
         scrollDialog(-(int) Math.signum(amount));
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
         if (button == 0) {
            this.draggingDimensions = this.dimensionTrack().contains(x, y);
            OreScroll track = this.draggingDimensions ? this.dimensionTrack() : this.destinationTrack();
            if (track.contains(x, y)) {
               this.scrollbarDrag = track.grab(y);
               this.setFocused(null);
               this.dragScrollbar(y);
               return true;
            }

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

         return super.mouseClicked(x, y, button);
      } else {
         if (button == 0 && dialog != null && dialogTrack().contains(x, y)) {
            scrollbarDrag = dialogTrack().grab(y);
            dialogOffset = scrollbarDrag.offset(y);
            return true;
         }
         for (OreButton widget : overlay) {
            if (widget.mouseClicked(x, y, button)) {
               this.setFocused(widget);
               return true;
            }
         }

         if (this.contextStone != null && (x < menuX || x >= menuX + menuWidth || y < menuY || y >= menuY + menuHeight)) {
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
         if (dialog != null && scrollbarDrag != null && button == 0) dialogOffset = scrollbarDrag.offset(y);
         return true;
      } else if (this.scrollbarDrag != null && button == 0) {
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
         if (press.release(x, y, button)) return true;
         if (this.scrollbarDrag != null && button == 0) {
            this.scrollbarDrag = null;
            return true;
         }
         return dialog != null || contextStone != null || super.mouseReleased(x, y, button);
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
      this.press.cancel();
      this.scrollbarDrag = null;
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
      super.onClose();
   }

   public void removed() {
      this.clearGestures();
      super.removed();
   }

   private OreScroll dimensionTrack() {
      return new OreScroll(mainX - 16, bodyTop, sidebarBottom, dimensions.size(), dimensionRows, dimensionOffset);
   }

   private OreScroll destinationTrack() {
      return new OreScroll(mainX + mainWidth - OreScroll.WIDTH, listTop, listBottom, filtered.size(), rows, offset);
   }

   private void dragScrollbar(double y) {
      this.locateSource = false;
      int target = this.scrollbarDrag.offset(y);
      if (target == (this.draggingDimensions ? this.dimensionOffset : this.offset)) return;
      if (this.draggingDimensions) {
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
      int uiX = Mth.floor(mouseX / this.contentScale);
      int uiY = Mth.floor(mouseY / this.contentScale);
      g.pose().pushPose();
      try {
         g.pose().scale(this.contentScale, this.contentScale, 1.0F);
         this.renderContents(g, uiX, uiY, partialTick);
      } finally {
         g.pose().popPose();
      }
   }

   private void renderContents(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.updateSortGesture();
      if (minecraft.screen == this && dialog == null) g.fill(0, 0, width, height, OreUiPaint.SCRIM);
      boolean behindOverlay = this.dialog != null || this.contextStone != null || this.minecraft.screen != this;
      super.render(g, behindOverlay ? -1 : mouseX, behindOverlay ? -1 : mouseY, partialTick);
      this.renderEntryGesture(g);
      this.renderDimensionGesture(g);
      if (!behindOverlay) {
         var target = minecraft.getLastInputType().isKeyboard() ? getFocused() : getChildAt(mouseX, mouseY).orElse(null);
         if (target instanceof OreButton button && button.highlighted() && !button.down()
               && (button.kind == Kind.STAR || button.kind == Kind.MORE || button.kind == Kind.PREVIOUS || button.kind == Kind.NEXT)) {
            tips.offer(button, button.getMessage());
         }
      }
      tips.render(g, font, width, height, mouseX, mouseY, !behindOverlay && !sortGesture().active() && scrollbarDrag == null);
      if (this.dialog != null || this.contextStone != null) {
         g.flush();
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 300.0F);
         if (this.dialog != null) {
            this.renderDialog(g, mouseX, mouseY);
         } else {
            OreUiPaint.menu(g, menuX, menuY, menuWidth, menuHeight, OPTION_HEIGHT);
         }

         for (AbstractWidget widget : this.overlay) {
            widget.render(g, mouseX, mouseY, partialTick);
         }

         g.pose().popPose();
      }

      if (this.toast != null && Util.getMillis() < this.toastUntil && minecraft.screen == this) {
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 500.0F);
         int toastWidth = Math.min(this.imageWidth - 16, this.font.width(this.toast) + 24);
         int toastX = this.leftPos + (this.imageWidth - toastWidth) / 2;
         OreUiPaint.frame(g, toastX, this.footerY - 28, toastWidth, 24, OreUiPaint.SHADOW);
         OreUiPaint.centered(g, this.font, this.toast, toastX + 8, this.footerY - 20, toastWidth - 16, OreUiPaint.WARNING, 1);
         g.pose().popPose();
      }
   }

   private static void drawDestinationIcon(GuiGraphics graphics, IWaystone stone, int left, int top, boolean blue) {
      OreUiPaint.iconSlot(graphics, left + 5, top + 4, 22, blue);
      WaystoneIcons.draw(graphics, WaystoneIcons.resolve(stone), left + 8, top + 7, 16);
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
               OreUiPaint.raised(g, x, y, this.destinationWidth, ROW_FACE,
                     inside ? OreUiPaint.Tone.PRIMARY : OreUiPaint.Tone.NEUTRAL, true, false, true);
               drawDestinationIcon(g, stone, x, y, inside);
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
            OreUiPaint.raised(g, x, y, width, DIMENSION_HEIGHT,
                  inside ? OreUiPaint.Tone.PRIMARY : OreUiPaint.Tone.NEUTRAL, true, false, true);
            OreUiPaint.text(g, this.font, dimensionName(this.dimensionGesture.id()), x + 6, y + 7, width - 12, inside ? OreUiPaint.INK : OreUiPaint.TEXT, 1);
            g.pose().popPose();
         } else {
            for (AbstractWidget widget : this.content) {
               if (widget instanceof WaystoneBrowserScreen.CategoryButton category && this.dimensionGesture.id().equals(category.id)) {
                  int progress = Math.round((float)widget.getWidth() * this.dimensionGesture.progress(Util.getMillis()));
                  int y = widget.getY() + widget.getHeight() - 3;
                  g.fill(widget.getX(), y, widget.getX() + progress, y + 2, OreUiPaint.BLUE);
                  break;
               }
            }
         }
      }
   }

   protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
      OreUiPaint.panel(g, font, label(shared ? "shared_title" : "title"), leftPos, topPos, imageWidth, imageHeight, FOOTER);
      g.fill(leftPos + 1, bodyTop - 8, mainX - 8, footerY, OreUiPaint.SHADOW);
      if (this.filtered.isEmpty()) {
         boolean emptyFavorites = favoritesOnly && query.isBlank();
         Component message = label(!this.query.isBlank() ? "no_results" : (emptyFavorites ? "no_favorites" : "no_waystones"));
         List<FormattedCharSequence> lines = this.font.split(message, this.mainWidth - 26);
         int y = this.listTop + Math.max(7, (this.listBottom - this.listTop - lines.size() * 13) / 2);
         if (emptyFavorites) {
            OreUiPaint.star(g, mainX + mainWidth / 2 - 4, y - 10, OreUiPaint.MUTED, false);
            y += 8;
         }

         for (FormattedCharSequence line : lines) {
            g.drawString(this.font, line, this.mainX + (this.mainWidth - this.font.width(line)) / 2, y, OreUiPaint.MUTED, false);
            y += 13;
         }
      }

      int rangeX = leftPos + imageWidth - 4;
      if (previous.visible) {
         Component range = label("range", offset + 1, Math.min(filtered.size(), offset + rows), filtered.size());
         int rangeWidth = font.width(range);
         rangeX = previous.getX() - 8 - rangeWidth;
         OreUiPaint.text(g, font, range, rangeX, footerY + 12, rangeWidth, OreUiPaint.MUTED, 1);
      }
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
      OreScroll sidebar = dimensionTrack();
      OreScroll destinations = destinationTrack();
      OreUiPaint.scrollbar(g, sidebar, scrollbarDrag != null ? draggingDimensions : sidebar.contains(mouseX, mouseY));
      OreUiPaint.scrollbar(g, destinations, scrollbarDrag != null ? !draggingDimensions : destinations.contains(mouseX, mouseY));
   }

   private void renderDialog(GuiGraphics g, int mouseX, int mouseY) {
      g.fill(0, 0, width, height, OreUiPaint.SCRIM);
      OreUiPaint.panel(g, font, label("forget_title"), dialogX, dialogY, dialogWidth, dialogHeight, OreUiPaint.FOOTER);
      OreScroll track = dialogTrack();
      for (int row = 0; row < dialogRows; row++) {
         g.drawString(font, dialogLines.get(dialogOffset + row), dialogX + 12, track.top() + row * 12, OreUiPaint.TEXT, false);
      }
      OreUiPaint.scrollbar(g, track, scrollbarDrag != null || track.contains(mouseX, mouseY));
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

   private final class CategoryButton extends OreButton {
      private final String id;
      private final int count;

      CategoryButton(int x, int y, int width, String id, Component name, int count, boolean selected, Runnable action) {
         super(WaystoneBrowserScreen.this.press, Kind.SECONDARY, x, y, width, DIMENSION_HEIGHT, name, action);
         this.id = id;
         this.selected = selected;
         this.count = count;
      }

      @Override
      public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         boolean hover = highlighted();
         boolean held = down() || id != null && id.equals(dimensionGesture.id());
         if (selected || hover || held) {
            int face = selected ? hover ? OreUiPaint.SELECTED_EDGE : OreUiPaint.INSET_BLUE : OreUiPaint.SURFACE;
            g.fill(getX(), getY(), getX() + width, getY() + height, face);
            if (selected) g.fill(getX(), getY(), getX() + 3, getY() + height, OreUiPaint.SELECTED);
         }
         Component amount = Component.literal(Integer.toString(count));
         int countWidth = font.width(amount);
         int textY = getY() + 7 + (held ? 1 : 0);
         int available = width - countWidth - 16;
         OreUiPaint.text(g, font, getMessage(), getX() + 7, textY, available, OreUiPaint.TEXT, 1);
         OreUiPaint.text(g, font, amount, getX() + width - countWidth - 6, textY, countWidth,
               selected ? OreUiPaint.BLUE : OreUiPaint.MUTED, 1);
         if (hover && font.width(getMessage()) > available) tips.offer(this, getMessage());
      }
   }

   private final class DestinationButton extends OreButton {
      private final IWaystone stone;
      private final int cost;
      private final Component status;
      private final boolean current;

      DestinationButton(int x, int y, int width, IWaystone stone) {
         super(
            WaystoneBrowserScreen.this.press,
            Kind.SECONDARY,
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
         if (current) {
            g.fill(getX(), getY(), getX() + width, getY() + height, OreUiPaint.INSET_BLUE);
            g.fill(getX(), getY(), getX() + 3, getY() + height, OreUiPaint.SELECTED);
         } else {
            OreUiPaint.raised(g, getX(), getY(), width, height, OreUiPaint.Tone.NEUTRAL, highlighted(), held && active, active);
         }
         int top = getY() + (current ? 1 : held && active ? 2 : 0);
         drawDestinationIcon(g, stone, getX(), top, current);
         int feeWidth = Math.min(font.width(status), (width - 48) * 3 / 5);
         int feeX = getX() + width - 8 - feeWidth;
         int textWidth = width - 48 - feeWidth;
         int textColor = stone.isGlobal() ? OreUiPaint.GOLD : OreUiPaint.TEXT;
         if (!active) textColor = current ? OreUiPaint.TEXT : OreUiPaint.MUTED;
         BlockPos pos = stone.getPos();
         Component detail = dimension == null ? location(stone) : Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
         OreUiPaint.text(g, font, getMessage(), getX() + 32, top + 5, textWidth, textColor, 1);
         int detailWidth = width - 40;
         OreUiPaint.text(g, font, detail, getX() + 32, top + 17, detailWidth,
               current ? OreUiPaint.BLUE : OreUiPaint.MUTED, 1);
         int feeColor = active || current ? OreUiPaint.BLUE : OreUiPaint.MUTED;
         if (!current && cost > minecraft.player.experienceLevel && !minecraft.player.getAbilities().instabuild) feeColor = OreUiPaint.WARNING;
         OreUiPaint.text(g, font, status, feeX, top + 5, feeWidth, feeColor, 1);
         if ((isHovered() || highlighted()) && !entryGesture.active() && (font.width(getMessage()) > textWidth
               || font.width(detail) > detailWidth || font.width(status) > feeWidth)) {
            tips.offer(this, getMessage().copy().append("\n").append(location(stone)).append("\n").append(status));
         }
      }
   }

   private static enum Dialog {
      FORGET;
   }

}
