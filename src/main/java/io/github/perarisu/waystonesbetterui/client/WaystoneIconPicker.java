package io.github.perarisu.waystonesbetterui.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.blay09.mods.waystones.api.IWaystone;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.ForgeHooksClient;

final class WaystoneIconPicker extends WaystonePanel {
    private static final int GRID_Y = 100;
    private static final int STRIDE = 28;
    private final IWaystone stone;
    private final Consumer<ResourceLocation> accept;
    private ResourceLocation selected;
    private ResourceLocation displayed;
    private EditBox search;
    private String query = "";
    private int offset, columns, rows;
    private int gridLeft;
    private OreScroll.Drag scrollbarDrag;
    private Button clear;
    private final List<Button> cells = new ArrayList<>();
    private WaystoneIconIndex index;
    private List<ResourceLocation> matches = List.of();

    WaystoneIconPicker(IWaystone stone, ResourceLocation selected, Consumer<ResourceLocation> accept) {
        super("pick_icon");
        this.stone = stone;
        this.selected = selected;
        this.accept = accept;
    }

    @Override protected void init() {
        panel(344, 252);
        cells.clear();
        scrollbarDrag = null;
        columns = Math.max(1, (w - 32) / STRIDE);
        gridLeft = 12 + (w - 32 - columns * STRIDE) / 2;
        rows = Math.max(1, (h - OreUiPaint.FOOTER - GRID_Y - 4) / STRIDE);
        search = new OreTextField(font, x + 12, y + 70, w - 24, OreUiPaint.CONTROL, label("search_icons"), true);
        search.setMaxLength(512);
        search.setValue(query);
        addRenderableWidget(search);
        setInitialFocus(search);
        clear = closeButton(w - 30, 73, 16, label("clear_search"), () -> {
            search.setValue("");
            setFocused(search);
        });
        search.setResponder(value -> {
            query = value;
            offset = 0;
            filter();
        });
        filter();
        int actionWidth = Mth.clamp(Math.max(font.width(label("cancel")), font.width(label("use_icon"))) + 16, 64, 80);
        int resetWidth = Math.min(w - 36 - actionWidth * 2, Math.max(92, font.width(label("icon_default")) + 16));
        action(12, resetWidth, label("icon_default"), false, () -> {
            selected = null;
            offset = 0;
            search.setValue("");
        });
        action(w - 16 - actionWidth * 2, actionWidth, label("cancel"), false, this::onClose);
        action(w - 12 - actionWidth, actionWidth, label("use_icon"), true, () -> {
            accept.accept(selected);
            onClose();
        });
    }

    @Override public void tick() {
        search.tick();
        if (index != WaystoneIcons.index()) filter();
    }

    private void filter() {
        scrollbarDrag = null;
        clear.visible = !query.isEmpty();
        index = WaystoneIcons.index();
        matches = index.search(query);
        offset = Mth.clamp(offset, 0, maxOffset());
        grid();
    }

    private int totalRows() { return (matches.size() + columns - 1) / columns; }
    private int maxOffset() { return Math.max(0, totalRows() - rows); }
    private int gridBottom() { return y + GRID_Y + rows * STRIDE - 4; }

    private OreScroll track() {
        return new OreScroll(x + w - 16, y + GRID_Y, gridBottom(), totalRows(), rows, offset);
    }

    private ResourceLocation preview() {
        return selected != null && WaystoneIcons.contains(selected) ? selected : WaystoneIcons.material(stone);
    }

    private void grid() {
        if (cells.contains(getFocused())) setFocused(null);
        cells.forEach(this::removeWidget);
        cells.clear();
        int start = offset * columns;
        int count = Math.min(columns * rows, matches.size() - start);
        for (int cell = 0; cell < count; cell++) {
            ResourceLocation id = matches.get(start + cell);
            Component title = Component.literal(WaystoneIconIndex.titleOf(id));
            Button button = icon(gridLeft + cell % columns * STRIDE, GRID_Y + cell / columns * STRIDE, 24,
                    title, () -> id, () -> id.equals(displayed), () -> selected = id);
            button.setTooltip(Tooltip.create(title.copy().append("\n").append(id.toString())));
            cells.add(button);
        }
    }

    private void scrollTo(int row) {
        int next = Mth.clamp(row, 0, maxOffset());
        if (next != offset) {
            offset = next;
            grid();
        }
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (search.isFocused() && key == 264 && !cells.isEmpty()) {
            setFocused(cells.get(0));
            return true;
        }
        int cell = cells.indexOf(getFocused());
        if (cell < 0 || key < 262 || key > 269) return super.keyPressed(key, scanCode, modifiers);
        int current = offset * columns + cell;
        if (current < columns && key == 265) {
            setFocused(search);
            return true;
        }
        int target = switch (key) {
            case 262 -> current + 1;
            case 263 -> current - 1;
            case 264 -> current + columns;
            case 265 -> current - columns;
            case 266 -> current - rows * columns;
            case 267 -> current + rows * columns;
            case 268 -> 0;
            default -> matches.size() - 1;
        };
        target = Mth.clamp(target, 0, matches.size() - 1);
        int row = target / columns;
        scrollTo(Mth.clamp(offset, row - rows + 1, row));
        setFocused(cells.get(target - offset * columns));
        return true;
    }

    @Override boolean panelClicked(double mx, double my, int button) {
        OreScroll track = track();
        if (button == 0 && track.contains(mx, my)) {
            scrollbarDrag = track.grab(my);
            setFocused(null);
            scrollTo(scrollbarDrag.offset(my));
            return true;
        }
        return super.panelClicked(mx, my, button);
    }

    @Override boolean panelDragged(double mx, double my, int button, double dx, double dy) {
        if (scrollbarDrag != null && button == 0) {
            scrollTo(scrollbarDrag.offset(my));
            return true;
        }
        return super.panelDragged(mx, my, button, dx, dy);
    }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0) scrollbarDrag = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override boolean panelScrolled(double mx, double my, double delta) {
        if (scrollbarDrag != null) return true;
        if (mx >= x + 8 && mx < x + w - 8 && my >= y + GRID_Y - 4 && my < gridBottom() + 4) {
            scrollTo(offset - (int) Math.signum(delta));
            return true;
        }
        return super.panelScrolled(mx, my, delta);
    }

    @Override public void onClose() { ForgeHooksClient.popGuiLayer(minecraft); }

    @Override void renderContents(GuiGraphics graphics, int mx, int my) {
        ResourceLocation id = preview();
        displayed = id;
        WaystoneIcons.draw(graphics, id, x + 12, y + 30, 32);
        Component title = Component.literal(WaystoneIconIndex.titleOf(id));
        Component path = Component.literal(id.toString());
        OreUiPaint.text(graphics, font, title, x + 52, y + 34, w - 64, OreUiPaint.TEXT, 1);
        OreUiPaint.text(graphics, font, path, x + 52, y + 48, w - 64, OreUiPaint.MUTED, 1);
        if (matches.isEmpty()) {
            OreUiPaint.centered(graphics, font, label("no_icons"), x + 12, (y + GRID_Y + gridBottom()) / 2 - 4, w - 24, OreUiPaint.MUTED, 1);
        }
        OreScroll track = track();
        OreUiPaint.scrollbar(graphics, track, scrollbarDrag != null || track.contains(mx, my));
        if (mx >= x + 12 && mx < x + w - 12 && my >= y + 30 && my < y + 62
                && (font.width(path) > w - 64 || font.width(title) > w - 64)) {
            setTooltipForNextRenderPass(font.split(title.copy().append("\n").append(path), w - 24));
        }
    }
}
