package io.github.perarisu.waystonesbetterui.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.WaystoneStyles;
import net.blay09.mods.waystones.core.WaystoneManager;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod.EventBusSubscriber(modid = "waystones_better_ui", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaystoneIcons {
    static final String DIR = "textures/waypoint_icons/";
    static final ResourceLocation NORMAL = builtIn("waystone");
    private static List<ResourceLocation> catalog = List.of(NORMAL);
    private static Set<ResourceLocation> available = Set.of(NORMAL);
    private static WaystoneIconIndex index;
    private static Object connection;
    private static Path file;
    private static JsonObject choices, styles, aliases;
    private static boolean writable, dirty;
    private record Rename(String expectedName, String previousAlias, long expires) {}
    private static final Map<UUID, Rename> pendingRenames = new HashMap<>();

    private WaystoneIcons() {}

    @SubscribeEvent public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimplePreparableReloadListener<List<ResourceLocation>>() {
            @Override
            protected List<ResourceLocation> prepare(ResourceManager manager, ProfilerFiller profiler) {
                // Some mod packs enumerate non-Minecraft filenames. Reject them before the
                // resource manager builds the corresponding .mcmeta locations.
                return manager.listResources("textures", id -> id.getPath().endsWith(".png")
                                && ResourceLocation.isValidPath(id.getPath())
                                && ResourceLocation.isValidNamespace(id.getNamespace()))
                        .keySet().stream().sorted().toList();
            }

            @Override
            protected void apply(List<ResourceLocation> textures, ResourceManager manager, ProfilerFiller profiler) {
                catalog = textures;
                available = Set.copyOf(textures);
                index = null;
            }
        });
    }

    public static List<ResourceLocation> catalog() { return catalog; }
    public static boolean contains(ResourceLocation icon) { return available.contains(icon); }

    static WaystoneIconIndex index() {
        if (index == null) index = new WaystoneIconIndex(catalog);
        return index;
    }

    private static ResourceLocation builtIn(String name) {
        return ResourceLocation.fromNamespaceAndPath("waystones_better_ui", DIR + name + ".png");
    }

    private static void loadProfile() {
        var mc = Minecraft.getInstance();
        if (choices != null && connection == mc.getConnection()) return;
        if (dirty) flush();
        pendingRenames.clear();
        connection = mc.getConnection();
        choices = new JsonObject();
        styles = new JsonObject();
        aliases = new JsonObject();
        dirty = false;
        writable = true;
        file = FMLPaths.CONFIGDIR.get().resolve("waystones_better_ui/icons/" + WaystoneBrowserClient.profile(mc) + ".json");
        if (Files.exists(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                var root = JsonParser.parseReader(reader).getAsJsonObject();
                choices = root.getAsJsonObject("choices");
                styles = root.getAsJsonObject("styles");
                if (root.has("aliases")) aliases = root.getAsJsonObject("aliases");
                if (choices == null || styles == null) throw new IOException("Missing icon maps");
            } catch (IOException | RuntimeException ex) {
                choices = new JsonObject();
                styles = new JsonObject();
                aliases = new JsonObject();
                writable = false;
                LogUtils.getLogger().warn("Could not read waystone icons at {}", file, ex);
            }
        }
    }

    static boolean flush() {
        if (!dirty || !writable) return !dirty;
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "icons-", ".tmp");
            try {
                var root = new JsonObject();
                root.add("choices", choices);
                root.add("styles", styles);
                root.add("aliases", aliases);
                Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(root));
                try { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
                catch (AtomicMoveNotSupportedException ex) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
            } finally { Files.deleteIfExists(temp); }
            dirty = false;
            return true;
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Could not save waystone icons at {}", file, ex); return false;
        }
    }

    static ResourceLocation choice(IWaystone stone) {
        loadProfile();
        var entry = choices.get(stone.getWaystoneUid().toString());
        return entry != null && entry.isJsonPrimitive() ? ResourceLocation.tryParse(entry.getAsString()) : null;
    }

    static String alias(IWaystone stone) {
        loadProfile();
        var entry = aliases.get(stone.getWaystoneUid().toString());
        return entry != null && entry.isJsonPrimitive() && !entry.getAsString().isBlank() ? entry.getAsString() : null;
    }

    static void awaitRename(IWaystone stone, String name, String alias) {
        pendingRenames.put(stone.getWaystoneUid(), new Rename(name, alias, Util.getMillis() + 10_000));
    }

    // Waystones may silently reject a rename if permissions or distance changed in transit.
    static void checkRenames() {
        if (pendingRenames.isEmpty()) return;
        loadProfile();
        pendingRenames.entrySet().removeIf(entry -> {
            Rename rename = entry.getValue();
            if (Util.getMillis() >= rename.expires()) return true;
            var synced = WaystoneManager.get(null).getWaystoneById(entry.getKey()).orElse(null);
            if (synced == null || !rename.expectedName().equals(synced.getName())) return false;
            return !rename.previousAlias().equals(alias(synced)) || save(synced, choice(synced), null);
        });
    }

    static boolean save(IWaystone stone, ResourceLocation icon, String alias) {
        loadProfile();
        if (!writable) return false;
        String key = stone.getWaystoneUid().toString();
        var previousChoice = choices.get(key);
        var previousAlias = aliases.get(key);
        boolean previouslyDirty = dirty;
        if (icon == null) choices.remove(key); else choices.addProperty(key, icon.toString());
        if (alias == null || alias.isBlank()) aliases.remove(key); else aliases.addProperty(key, alias);
        dirty = true;
        if (flush()) return true;
        if (previousChoice == null) choices.remove(key); else choices.add(key, previousChoice);
        if (previousAlias == null) aliases.remove(key); else aliases.add(key, previousAlias);
        dirty = previouslyDirty;
        return false;
    }

    static ResourceLocation material(IWaystone stone) {
        loadProfile();
        var level = Minecraft.getInstance().level;
        String key = stone.getWaystoneUid().toString();
        if (level != null && level.dimension().equals(stone.getDimension()) && level.hasChunkAt(stone.getPos())) {
            var block = level.getBlockState(stone.getPos()).getBlock();
            var style = WaystoneStyles.getStyle(block);
            if (style != null && block.builtInRegistryHolder().key().location().equals(style.getBlockRegistryName())) {
                String name = style.getBlockRegistryName().getPath();
                if (writable && (!styles.has(key) || !name.equals(styles.get(key).getAsString()))) {
                    styles.addProperty(key, name); dirty = true;
                }
                var icon = builtIn(name);
                return contains(icon) ? icon : NORMAL;
            }
        }
        var cached = styles.get(key);
        var icon = cached != null && cached.isJsonPrimitive() ? builtIn(cached.getAsString()) : NORMAL;
        return contains(icon) ? icon : NORMAL;
    }

    public static ResourceLocation resolve(IWaystone stone) {
        var material = material(stone);
        var selected = choice(stone);
        return selected != null && contains(selected) ? selected : material;
    }

    public static void draw(GuiGraphics g, ResourceLocation icon, int x, int y, int size) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(icon, x, y, size, size, 0, 0, 16, 16, 16, 16);
    }
}
