package io.github.perarisu.waystonesbetterui.client;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import io.github.perarisu.waystonesbetterui.client.WaystoneBrowserModel.Entry;
import io.github.perarisu.waystonesbetterui.client.WaystoneEntryGesture.Release;

public final class WaystoneBrowserRegression {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";
    private static final String END = "minecraft:the_end";
    private static final Entry CAMP = new Entry(new UUID(0, 1), OVERWORLD, "营地 IRON", -32, 64, 8);
    private static final Entry FORT = new Entry(new UUID(0, 2), NETHER, "Iron Fort", 16, 72, -4);
    private static final Entry WATCH = new Entry(new UUID(0, 3), OVERWORLD, "夜间营地", 30, 66, 11);
    private static final UUID REMOVED = new UUID(0, 4);
    private static final List<Entry> ENTRIES = List.of(CAMP, FORT, WATCH);
    private static final Set<UUID> FAVORITES = Set.of(WATCH.id(), CAMP.id());
    private static int assertions;

    public static void main(String[] args) {
        searchAndDimensions();
        dimensionTranslations();
        favoriteOrder();
        scrolling();
        scrollbar();
        gestures();
        System.out.println("Waystone browser model and gestures: " + assertions + " assertions passed");
    }

    private static void searchAndDimensions() {
        Locale previousLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            equal("name, dimension and signed coordinates can be searched together", List.of(CAMP),
                    WaystoneBrowserModel.filter(ENTRIES, FAVORITES, false, null, "  -32\t  iron  营地 overWORLD  "));
        } finally {
            Locale.setDefault(previousLocale);
        }
        equal("every term must match the same stone", List.of(),
                WaystoneBrowserModel.filter(ENTRIES, FAVORITES, false, null, "夜间 -32"));
        equal("dimension filter", List.of(FORT),
                WaystoneBrowserModel.filter(ENTRIES, FAVORITES, false, NETHER, ""));
        equal("favorites and dimension filters intersect", List.of(),
                WaystoneBrowserModel.filter(ENTRIES, FAVORITES, true, NETHER, "iron"));
        Entry duplicate = new Entry(CAMP.id(), OVERWORLD, "later copy", 0, 70, 3);
        equal("blank searches keep first occurrence of each matching UUID", List.of(CAMP, WATCH),
                WaystoneBrowserModel.filter(List.of(CAMP, duplicate, FORT, WATCH), FAVORITES, true, OVERWORLD, " \t "));
        equal("Chinese fragment matches multiple stones", List.of(CAMP, WATCH),
                WaystoneBrowserModel.filter(ENTRIES, FAVORITES, false, null, "营地"));
        equal("dimension totals", Map.of(OVERWORLD, 2, NETHER, 1), WaystoneBrowserModel.dimensionCounts(ENTRIES));

        Set<String> available = Set.of(END, "test:z", NETHER, "test:a", OVERWORLD);
        equal("vanilla dimensions precede others, whose equal labels sort by ID",
                List.of(OVERWORLD, NETHER, END, "test:a", "test:z"),
                WaystoneBrowserModel.sortedDimensions(available, id -> "same label"));
        equal("saved dimensions take precedence, missing and repeated ones are ignored",
                List.of("test:z", END, OVERWORLD, NETHER, "test:a"), WaystoneBrowserModel.sortedDimensions(available,
                        List.of("missing", "test:z", END, "test:z"), id -> id));
    }

    private static void dimensionTranslations() {
        String namespace = "cataclysm_dimension";
        String forge = "cataclysm_forge_of_aeons";
        String biome = "biome.cataclysm_dimension.badlands";
        String direct = "dimension.cataclysm_dimension.cataclysm_forge_of_aeons";
        String custom = "gui.waystones_better_ui." + direct;
        equal("biome alias", biome, DimensionNames.translationKey(namespace, forge, biome::equals).orElseThrow());
        equal("explicit translation wins", direct,
                DimensionNames.translationKey(namespace, forge, Set.of(direct, custom, biome)::contains).orElseThrow());
        equal("pack label wins over alias", custom,
                DimensionNames.translationKey(namespace, forge, Set.of(custom, biome)::contains).orElseThrow());
        equal("no alias across namespaces", true, DimensionNames.translationKey("other", forge, biome::equals).isEmpty());
        equal("unknown path has no alias", true, DimensionNames.translationKey(namespace, "other", biome::equals).isEmpty());
        equal("missing language key falls back to ID", true, DimensionNames.translationKey(namespace, forge, key -> false).isEmpty());
        for (String key : List.of("dimension.pack.deep.caves.name", "dimension_type.pack.deep.caves", "biome.pack.deep.caves")) {
            equal("nested path: " + key, key, DimensionNames.translationKey("pack", "deep/caves", key::equals).orElseThrow());
        }
    }

    private static void favoriteOrder() {
        List<UUID> order = List.of(CAMP.id(), FORT.id(), WATCH.id());
        List<UUID> moved = List.of(WATCH.id(), FORT.id(), CAMP.id());
        List<Entry> visible = WaystoneBrowserModel.filter(ENTRIES, FAVORITES, true, null, "");
        equal("favorite filter preserves destination order", List.of(CAMP, WATCH), visible);
        equal("saved order ignores stale and duplicate IDs, appends newly discovered stones", List.of(WATCH, CAMP, FORT),
                WaystoneBrowserModel.ordered(ENTRIES, List.of(WATCH.id(), REMOVED, WATCH.id())));
        equal("moving a favorite preserves the hidden stone's slot", moved,
                WaystoneBrowserModel.movedOrder(order, ENTRIES, visible, WATCH.id(), -1));
        equal("dragging to the end of favorites preserves the hidden stone's slot", moved,
                WaystoneBrowserModel.draggedOrder(order, ENTRIES, visible, CAMP.id(), visible.size()));
        equal("drop next to the source keeps order", order,
                WaystoneBrowserModel.draggedOrder(order, ENTRIES, visible, CAMP.id(), 1));
        equal("outside drop keeps order", order,
                WaystoneBrowserModel.draggedOrder(order, ENTRIES, visible, WATCH.id(), -1));
        equal("move at the first visible row keeps order", order,
                WaystoneBrowserModel.movedOrder(order, ENTRIES, visible, CAMP.id(), -1));
        equal("stone removed during a drag keeps order", order,
                WaystoneBrowserModel.draggedOrder(order, ENTRIES, visible, REMOVED, 0));
        equal("reordering visible dimensions preserves the hidden dimension", List.of(END, NETHER, OVERWORLD),
                WaystoneBrowserModel.draggedDimensionOrder(List.of(), List.of(OVERWORLD, NETHER, END),
                        List.of(OVERWORLD, END), END, 0));
    }

    private static void scrolling() {
        equal("empty list starts at zero", 0, WaystoneBrowserModel.clampOffset(99, 0, 3));
        equal("revealing a selected stone below the viewport", 1, WaystoneBrowserModel.revealOffset(0, ENTRIES, WATCH.id(), 2));
        equal("revealing a removed stone clamps to the final page", 1, WaystoneBrowserModel.revealOffset(99, ENTRIES, REMOVED, 2));
    }

    private static void scrollbar() {
        equal("no overflow", false, new OreScroll(0, 4, 100, 3, 3, 0).enabled());
        equal("empty list", false, new OreScroll(0, 4, 100, 0, 3, 0).enabled());
        equal("track shorter than thumb", false, new OreScroll(0, 4, 14, 90, 3, 0).enabled());
        OreScroll track = new OreScroll(80, 16, 112, 2001, 3, 711);
        equal("minimum thumb", 12, track.thumbHeight());
        equal("track includes its top left", true, track.contains(80, 16));
        equal("exclusive right edge", false, track.contains(86, 16));
        equal("exclusive lower edge", false, track.contains(80, 112));
        double grip = track.thumbTop() + 11.5;
        OreScroll.Drag drag = track.grab(grip);
        equal("grabbing a rounded thumb never scrolls", 711, drag.offset(grip));
        equal("drag above track", 0, drag.offset(0));
        equal("drag past end", 1998, drag.offset(140));
        equal("track click centers the thumb", 999, track.grab(64).offset(64));
        OreScroll last = new OreScroll(80, 16, 112, 9, 3, 6);
        equal("proportional thumb", 32, last.thumbHeight());
        equal("last row aligns with bottom", 112, last.thumbTop() + last.thumbHeight());
    }

    private static void gestures() {
        WaystoneEntryGesture<UUID> pointer = new WaystoneEntryGesture<>();
        long start = 1_000;
        equal("release before press", Release.NONE, pointer.release(true, start));
        pointer.begin(CAMP.id(), 10, 20, start);
        equal("progress before press time is zero", 0f, pointer.progress(start - 1));
        equal("halfway through hold", .5f, pointer.progress(start + 225));
        pointer.update(16, 20, start + 100);
        equal("six-pixel jitter still counts as a click at 449 ms", Release.CLICK, pointer.release(true, start + 449));
        equal("release clears selection", false, pointer.active());

        pointer.begin(WATCH.id(), 0, 0, start);
        pointer.update(0, 0, start + 450);
        equal("hold starts a drag at 450 ms", true, pointer.dragging());
        pointer.update(20, 40, start + 600);
        equal("long drag reaches full progress", 1f, pointer.progress(start + 600));
        equal("releasing a long drag inside drops the row", Release.DROP, pointer.release(true, start + 600));

        pointer.begin(FORT.id(), 0, 0, start);
        pointer.update(5, 5, start + 20);
        pointer.update(0, 0, start + 500);
        equal("early diagonal movement past tolerance cancels even after returning", Release.NONE,
                pointer.release(true, start + 500));
        pointer.begin(FORT.id(), 0, 0, start);
        equal("hold released outside cancels", Release.NONE, pointer.release(false, start + 900));
        equal("release consumes the gesture once", Release.NONE, pointer.release(true, start + 901));
        pointer.begin(WATCH.id(), 4, 8, start);
        pointer.clear();
        equal("closing the screen clears a pending hold", Release.NONE, pointer.release(true, start + 900));
    }

    private static void equal(String behavior, Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(behavior + ": expected " + expected + ", got " + actual);
        }
        assertions++;
    }
}
