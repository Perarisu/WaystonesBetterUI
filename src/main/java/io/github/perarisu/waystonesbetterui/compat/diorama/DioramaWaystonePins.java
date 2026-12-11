package io.github.perarisu.waystonesbetterui.compat.diorama;

import dev.diorama.Projection;
import dev.diorama.render.Circle;
import dev.diorama.render.MapViewport;
import dev.diorama.waypoint.Waypoint;
import io.github.perarisu.waystonesbetterui.client.WaystoneBrowserScreen;
import io.github.perarisu.waystonesbetterui.client.WaystoneIcons;
import io.github.perarisu.waystonesbetterui.client.map.MapTravelClient;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.blay09.mods.waystones.api.IWaystone;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Transient, per-screen pins. The native layout supplies projection, visibility, labels and hit boxes. */
public final class DioramaWaystonePins {
    public static final int MAP_SIDE = 40;
    private static final Map<Waypoint, ResourceLocation> TEXTURES = new WeakHashMap<>();

    public static ResourceLocation texture(Waypoint point) { return TEXTURES.get(point); }
    private final Map<UUID, Waypoint> pins = new LinkedHashMap<>();
    private Object level;
    private String dimension;
    private long tick = Long.MIN_VALUE;

    public static int iconSide(boolean fullscreen, float scale) {
        return Math.max(4, Math.round((fullscreen ? MAP_SIDE : 16) * scale));
    }

    public static boolean inside(MapViewport.View view, Waypoint point) {
        double projectedU = Projection.u(point.x + 0.5, point.z + 0.5);
        double projectedV = Projection.v(point.x + 0.5, point.y, point.z + 0.5);
        float screenX = view.screenX(projectedU, projectedV);
        float screenY = view.screenY(projectedU, projectedV);
        if (view.round()) return Circle.in(view).contains(screenX, screenY);
        return screenX >= view.x() && screenX < view.x() + view.width()
                && screenY >= view.y() && screenY < view.y() + view.height();
    }

    public static int outlineColor(UUID id) {
        int hash = id.hashCode() * 0x9E3779B9;
        float hue = (hash >>> 8) / 16777216f;
        return 0xFF000000 | Mth.hsvToRgb(hue, 0.62f, 1f);
    }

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
        Set<UUID> present = new HashSet<>();
        List<Waypoint> combined = new ArrayList<>(original.size() + pins.size());
        for (Waypoint point : original) {
            if (point.kind == Waypoint.Kind.WAYSTONE && pins.containsKey(point.id)) {
                if (present.add(point.id)) {
                    Waypoint managed = pins.get(point.id);
                    managed.showOnMap = point.showOnMap;
                    managed.showOnMinimap = point.showOnMinimap;
                    combined.add(managed);
                }
            } else {
                present.add(point.id);
                combined.add(point);
            }
        }
        for (Waypoint point : pins.values()) {
            if (present.contains(point.id)) continue;
            point.showOnMap = true;
            point.showOnMinimap = true;
            combined.add(point);
        }
        return combined;
    }

    private void refresh(String shownDimension) {
        Set<UUID> seen = new HashSet<>();
        for (IWaystone stone : MapTravelClient.targets()) {
            if (!shownDimension.equals(stone.getDimension().location().toString())) continue;
            UUID id = stone.getWaystoneUid();
            if (!seen.add(id)) continue;
            Waypoint pin = pins.computeIfAbsent(id, key -> {
                Waypoint point = new Waypoint();
                point.id = key;
                point.kind = Waypoint.Kind.WAYSTONE;
                point.color = outlineColor(key);
                return point;
            });
            BlockPos pos = stone.getPos();
            TEXTURES.put(pin, WaystoneIcons.resolve(stone));
            pin.x = pos.getX();
            pin.y = pos.getY();
            pin.z = pos.getZ();
            pin.dimension = shownDimension;
            pin.name = WaystoneBrowserScreen.waystoneName(stone).getString();
        }
        pins.keySet().retainAll(seen);
    }
}
