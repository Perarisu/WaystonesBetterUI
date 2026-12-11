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
    private final IWaystone stone;
    private final Consumer<ResourceLocation> accept;
    private ResourceLocation selected;
    private EditBox search;
    private String query = "";
    private int offset, columns, rows;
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
        panel(316, 205);
        cells.clear();
        columns = Math.max(1, (w - 24) / 24);
        rows = Math.max(1, (h - 104) / 24);
        search = new EditBox(font, x + 12, y + 53, w - 24, 16, label("search_icons"));
        search.setMaxLength(512);
        search.setHint(label("search_icons"));
        search.setValue(query);
        addRenderableWidget(search);
        setInitialFocus(search);
        search.setResponder(value -> {
            query = value;
            offset = 0;
            filter();
        });
        filter();
        action(10, h - 24, Math.min(100, w / 3), 18, label("icon_default"), false, () -> {
            selected = null;
            grid();
        });
        action(w - 104, h - 24, 44, 18, label("cancel"), false, this::onClose);
        action(w - 55, h - 24, 45, 18, label("use_icon"), true, () -> {
            accept.accept(selected);
            onClose();
        });
    }

    @Override public void tick() {
        search.tick();
        if (index != WaystoneIcons.index()) filter();
    }

    private void filter() {
        index = WaystoneIcons.index();
        matches = index.search(query);
        offset = Mth.clamp(offset, 0, maxOffset());
        grid();
    }

    private int maxOffset() {
        return Math.max(0, (matches.size() + columns - 1) / columns - rows);
    }

    private void grid() {
        cells.forEach(this::removeWidget);
        cells.clear();
        int start = offset * columns;
        int count = Math.min(columns * rows, matches.size() - start);
        for (int cell = 0; cell < count; cell++) {
            ResourceLocation id = matches.get(start + cell);
            Component title = Component.literal(WaystoneIconIndex.titleOf(id));
            Button button = icon(12 + cell % columns * 24, 76 + cell / columns * 24, 22,
                    title, () -> id, id.equals(selected), () -> {
                        selected = id;
                        grid();
                    });
            button.setTooltip(Tooltip.create(title.copy().append("\n").append(id.toString())));
            cells.add(button);
        }
    }

    @Override public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx >= x + 10 && mx < x + w - 10 && my >= y + 74 && my < y + h - 30) {
            int next = Mth.clamp(offset - (int) Math.signum(delta), 0, maxOffset());
            if (next != offset) {
                offset = next;
                grid();
            }
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override public void onClose() { ForgeHooksClient.popGuiLayer(minecraft); }

    @Override public void render(GuiGraphics graphics, int mx, int my, float dt) {
        background(graphics);
        ResourceLocation id = selected != null && WaystoneIcons.contains(selected) ? selected : WaystoneIcons.material(stone);
        WaystoneIcons.draw(graphics, id, x + 12, y + 30, 16);
        OreUiPaint.text(graphics, font, Component.literal(WaystoneIconIndex.titleOf(id)), x + 36, y + 27, w - 48, OreUiPaint.TEXT, 1);
        OreUiPaint.text(graphics, font, Component.literal(id.toString()), x + 36, y + 40, w - 48, OreUiPaint.MUTED, .78f);
        if (matches.isEmpty()) {
            OreUiPaint.centered(graphics, font, label("no_icons"), x + 12, y + 82, w - 24, OreUiPaint.MUTED, 1);
        } else if (maxOffset() > 0) {
            int track = rows * 24 - 2;
            int thumb = Math.max(6, track * rows / (rows + maxOffset()));
            int top = y + 76 + offset * (track - thumb) / maxOffset();
            graphics.fill(x + w - 10, top, x + w - 8, top + thumb, 0xffb1b2b5);
        }
        super.render(graphics, mx, my, dt);
    }
}
