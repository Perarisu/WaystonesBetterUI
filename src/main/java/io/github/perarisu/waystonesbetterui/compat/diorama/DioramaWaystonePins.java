package io.github.perarisu.waystonesbetterui.compat.diorama;

import dev.diorama.waypoint.Waypoint;
import io.github.perarisu.waystonesbetterui.client.map.MapTravelClient;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.blay09.mods.waystones.api.IWaystone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;

/** Transient, per-screen pins. The native layout supplies projection, visibility, labels and hit boxes. */
public final class DioramaWaystonePins {
    private static final Map<Waypoint, net.minecraft.resources.ResourceLocation> TEXTURES = new java.util.WeakHashMap<>();

    public static net.minecraft.resources.ResourceLocation texture(Waypoint point) { return TEXTURES.get(point); }
    private final Map<UUID, Waypoint> pins = new LinkedHashMap<>();
    private Object level;
    private String dimension;
    private long tick = Long.MIN_VALUE;

    public List<Waypoint> appendTo(List<Waypoint> original, String shownDimension) {
        var clientLevel = Minecraft.getInstance().level;
        if (clientLevel == null) return original;
        long currentTick = clientLevel.getGameTime();
        if (level != clientLevel || !shownDimension.equals(dimension) || tick != currentTick) {
            if (level != clientLevel) pins.clear();
            refresh(shownDimension);
            level = clientLevel;
            dimension = shownDimension;
            tick = currentTick;
        }
        if (pins.isEmpty()) return original;
        // An upstream integration can already have supplied a stone. Its visible copy wins.
        Set<UUID> present = new HashSet<>();
        for (Waypoint point : original) present.add(point.id);
        List<Waypoint> combined = new ArrayList<>(original);
        for (Waypoint point : pins.values()) if (!present.contains(point.id)) combined.add(point);
        return combined;
    }

    private void refresh(String shownDimension) {
        Set<UUID> seen = new HashSet<>();
        for (IWaystone stone : MapTravelClient.targets()) {
            if (!shownDimension.equals(stone.getDimension().location().toString())) continue;
            UUID id = stone.getWaystoneUid();
            if (!seen.add(id)) continue;
            Waypoint pin = pins.computeIfAbsent(id, key -> {
                Waypoint p = new Waypoint();
                p.id = key;
                p.kind = Waypoint.Kind.WAYSTONE;
                p.color = 0xFF36836D;
                return p;
            });
            BlockPos pos = stone.getPos();
            TEXTURES.put(pin, io.github.perarisu.waystonesbetterui.client.WaystoneIcons.resolve(stone));
            pin.x = pos.getX();
            pin.y = pos.getY();
            pin.z = pos.getZ();
            pin.dimension = shownDimension;
            String name = stone.getName();
            pin.name = name == null || name.isBlank() ? I18n.get("gui.waystones_better_ui.unnamed")
                    : I18n.exists(name) ? I18n.get(name) : name;
        }
        pins.keySet().retainAll(seen);
    }
}
