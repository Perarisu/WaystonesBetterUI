package io.github.perarisu.waystonesbetterui.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

final class WaystoneIconIndex {
    private record Entry(ResourceLocation id, String path, String name, String title) {}

    private final List<ResourceLocation> defaults = new ArrayList<>();
    private final List<Entry> entries;

    WaystoneIconIndex(List<ResourceLocation> textures) {
        entries = new ArrayList<>(textures.size());
        for (ResourceLocation id : textures) {
            if (id.getPath().startsWith(WaystoneIcons.DIR)) defaults.add(id);
            String name = filename(id);
            String title = titleOf(id).toLowerCase(Locale.ROOT);
            entries.add(new Entry(id, id.toString(), name, title));
        }
    }

    List<ResourceLocation> search(String query) {
        String term = query.strip().toLowerCase(Locale.ROOT).replace('\\', '/');
        if (term.isEmpty()) return defaults;
        if (term.startsWith("assets/")) {
            term = term.substring("assets/".length()).replaceFirst("/", ":");
        }
        List<ResourceLocation> exact = new ArrayList<>();
        List<ResourceLocation> names = new ArrayList<>();
        List<ResourceLocation> paths = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.name.equals(term) || entry.title.equals(term) || entry.path.equals(term)) {
                exact.add(entry.id);
            } else if (entry.name.contains(term) || entry.title.contains(term)) {
                names.add(entry.id);
            } else if (entry.path.contains(term)) {
                paths.add(entry.id);
            }
        }
        exact.addAll(names);
        exact.addAll(paths);
        return exact;
    }

    private static String filename(ResourceLocation id) {
        String path = id.getPath();
        return path.substring(path.lastIndexOf('/') + 1, path.length() - ".png".length());
    }

    static String titleOf(ResourceLocation id) {
        String name = filename(id);
        String path = id.getPath();
        String namespace = id.getNamespace();
        String kind;
        if (path.startsWith(WaystoneIcons.DIR)) {
            if (namespace.equals("waystones_better_ui")) namespace = "waystones";
            kind = "block";
        } else if (path.startsWith("textures/item/")) {
            kind = "item";
        } else if (path.startsWith("textures/block/")) {
            kind = "block";
        } else if (path.startsWith("textures/mob_effect/")) {
            kind = "effect";
        } else {
            return name;
        }
        String key = kind + "." + namespace + "." + name;
        return I18n.exists(key) ? I18n.get(key) : name;
    }
}
