package io.github.perarisu.waystonesbetterui.compat.diorama;

import dev.diorama.Projection;
import dev.diorama.render.Circle;
import dev.diorama.render.MapViewport;
import dev.diorama.render.Pins;
import dev.diorama.waypoint.Waypoint;
import dev.diorama.waypoint.WaypointOverlay.Pin;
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
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Transient, per-screen pins. The native layout supplies projection, visibility, labels and hit boxes. */
public final class DioramaWaystonePins {
    public static final int MAP_SIDE = 24;
    private static final Map<Waypoint, ResourceLocation> TEXTURES = new WeakHashMap<>();

    public static ResourceLocation texture(Waypoint point) { return TEXTURES.get(point); }
    private final Map<UUID, Waypoint> pins = new LinkedHashMap<>();
    private Object level;
    private String dimension;
    private long tick = Long.MIN_VALUE;

    public static int iconSide(boolean fullscreen, float scale) {
        return Math.max(4, Math.round((fullscreen ? MAP_SIDE : 16) * scale));
    }

    public static int mapExtent(float scale) {
        return iconSide(true, scale) + 2 * WaystoneOutline.PADDING;
    }

    public static ScreenRectangle mapBox(Pin pin) {
        int extent = mapExtent(pin.scale());
        return new ScreenRectangle(Math.round(pin.x() - extent / 2f), Math.round(pin.headY() - extent / 2f),
                extent, extent);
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

    public static void drawLabels(GuiGraphics graphics, MapViewport.View view, List<Pin> pins, Pin hovered) {
        if (view.zoom() < 2 && hovered == null) return;
        Font font = Minecraft.getInstance().font;
        List<ScreenRectangle> occupied = new ArrayList<>(pins.size());
        List<Pin> labels = new ArrayList<>();
        for (Pin pin : pins) {
            boolean ours = texture(pin.waypoint()) != null;
            if (ours) {
                occupied.add(mapBox(pin));
            } else {
                int radius = (int)Math.ceil(Pins.reach(pin.waypoint(), (int)pin.size()) * pin.scale());
                occupied.add(new ScreenRectangle(Math.round(pin.x()) - radius, Math.round(pin.headY()) - radius,
                        radius * 2, radius * 2));
            }
            if (pin.clamped() || (pin != hovered && view.zoom() < 2)) continue;
            if (ours) {
                if (pin == hovered) labels.add(0, pin);
                else labels.add(pin);
            } else if (pin == hovered || !Pins.showsIcon(pin.waypoint())) {
                occupied.add(labelBox(pin, font.width(pin.waypoint().shownName()), 0));
            }
        }
        for (Pin pin : labels) {
            String name = pin.waypoint().shownName();
            int width = font.width(name);
            for (int row = 0; row < 2; row++) {
                ScreenRectangle box = labelBox(pin, width, row);
                if (box.top() < view.y() || box.bottom() > view.y() + view.height()
                        || box.left() < view.x() || box.right() > view.x() + view.width()) continue;
                if (occupied.stream().anyMatch(box::overlaps)) continue;
                graphics.fill(box.left(), box.top(), box.right(), box.bottom(), 0xA0000000);
                graphics.drawString(font, name, box.left() + 2, box.top() + 1, 0xFFFFFFFF, false);
                occupied.add(box);
                break;
            }
        }
    }

    private static ScreenRectangle labelBox(Pin pin, int width, int row) {
        int top = Math.round(pin.y() + 3 * pin.scale()) - 1 + row * 12;
        return new ScreenRectangle(Math.round(pin.x() - width / 2f) - 2, top, width + 4, 10);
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
