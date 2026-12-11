import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class MapPinChecks {
    private final Object point;
    private final Constructor<?> viewport;
    private final Method layout;
    private final Class<?> overlay;
    private final Class<?> bridge;
    private final double stoneU;
    private final double stoneV;

    private MapPinChecks(Object pin) throws Exception {
        ClassLoader game = pin.getClass().getClassLoader();
        point = pin.getClass().getMethod("waypoint").invoke(pin);
        Class<?> view = game.loadClass("dev.diorama.render.MapViewport$View");
        viewport = view.getConstructor(int.class, int.class, int.class, int.class,
                double.class, double.class, double.class, int.class, boolean.class, boolean.class, float.class);
        overlay = game.loadClass("dev.diorama.waypoint.WaypointOverlay");
        layout = overlay.getMethod("layout", view, List.class, boolean.class);
        bridge = game.loadClass("io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins");
        Class<?> projection = game.loadClass("dev.diorama.Projection");
        double x = point.getClass().getField("x").getInt(point) + 0.5;
        double y = point.getClass().getField("y").getInt(point);
        double z = point.getClass().getField("z").getInt(point) + 0.5;
        stoneU = (double) projection.getMethod("u", double.class, double.class).invoke(null, x, z);
        stoneV = (double) projection.getMethod("v", double.class, double.class, double.class).invoke(null, x, y, z);
    }

    static void verify(Object pin) throws Exception {
        MapPinChecks checks = new MapPinChecks(pin);
        checks.verifyVisibility();
        checks.verifyHitArea(pin);
        checks.verifyColors();
    }

    private void verifyVisibility() throws Exception {
        Class<?> settings = point.getClass().getClassLoader().loadClass("dev.diorama.Settings");
        Object current = settings.getMethod("get").invoke(null);
        for (String setting : List.of("minimapSize", "minimapPixelsPerBlock", "minimapCorner", "minimapShape",
                "minimapLockNorth", "waypointsOnMap", "waypointMapSize", "waypointMinimapSize")) {
            Object value = settings.getField(setting).get(current);
            record("diorama_" + setting, value instanceof Enum<?> option ? option.name() : value);
        }
        expectVisible("center", 0, 0, 2, false, 0, true);
        expectVisible("just inside square edge", 15.75, 0, 2, false, 0, true);
        expectVisible("past right edge", 16.25, 0, 2, false, 0, false);
        expectVisible("past left edge", -16.25, 0, 2, false, 0, false);
        expectVisible("past top edge", 0, -20, 2, false, 0, false);
        expectVisible("zoomed out", 0, -20, 1, false, 0, true);
        expectVisible("square corner", 13, 13, 2, false, 0, true);
        expectVisible("round corner", 13, 13, 2, true, 0, false);
        expectVisible("round interior", 10, 10, 2, true, 0, true);
        expectVisible("rotated outside", 13, 13, 2, false, (float) (Math.PI / 4), false);
        Object far = viewport.newInstance(8, 12, 64, 64, stoneU - 100, stoneV, 2.0, 0, false, false, 0f);
        List<?> pins = (List<?>) layout.invoke(null, far, List.of(point), true);
        require(pins.size() == 1 && (boolean) pins.get(0).getClass().getMethod("clamped").invoke(pins.get(0)),
                "full map keeps distant waystones at the edge");
        record("minimap_projection", "Diorama layout: 64x64, square/round, pan, 2x to 1x zoom, 45 degree rotation, distant full map pin");
    }

    private void expectVisible(String label, double offsetU, double offsetV, double zoom,
                               boolean round, float rotation, boolean expected) throws Exception {
        Object view = viewport.newInstance(8, 12, 64, 64, stoneU - offsetU, stoneV - offsetV, zoom, 0, round, true, rotation);
        List<?> pins = (List<?>) layout.invoke(null, view, List.of(point), false);
        require(pins.size() == (expected ? 1 : 0), label + ": expected visibility " + expected + ", got " + pins);
    }

    private void verifyHitArea(Object pin) throws Exception {
        Class<?> pinType = pin.getClass();
        float x = (float) pinType.getMethod("x").invoke(pin);
        float y = (float) pinType.getMethod("headY").invoke(pin);
        float scale = (float) pinType.getMethod("scale").invoke(pin);
        int size = Math.round((float) pinType.getMethod("size").invoke(pin));
        int side = (int) bridge.getMethod("iconSide", boolean.class, float.class).invoke(null, true, scale);
        require(side == Math.round(40 * scale), "fullscreen waystone must render at 2.5x the original 16 texels");
        Class<?> art = pinType.getClassLoader().loadClass("dev.diorama.render.Pins");
        float head = (float) art.getMethod("headAbove", point.getClass(), int.class).invoke(null, point, size);
        require(head == 22f, "label clearance for the enlarged waystone");
        int left = Math.round(x - side / 2f);
        int top = Math.round(y - side / 2f);
        Method under = overlay.getMethod("under", List.class, double.class, double.class);
        for (double cornerX : new double[] {left + 0.5, left + side - 0.5}) {
            for (double cornerY : new double[] {top + 0.5, top + side - 0.5}) {
                require(under.invoke(null, List.of(pin), cornerX, cornerY) == pin,
                        "missed icon corner " + cornerX + "," + cornerY);
            }
        }
        require(under.invoke(null, List.of(pin), (double) x, y + 0.8 * side) == null, "label below icon should not travel");
        record("map_hit_area", "scale=" + scale + ", side=" + side + ", headAbove=" + head + ", 4 corners hit, label excluded");
    }

    private void verifyColors() throws Exception {
        Class<?> waypoint = point.getClass();
        Object dimension = waypoint.getField("dimension").get(point);
        Object nextScreenPins = bridge.getConstructor().newInstance();
        List<?> nextPoints = (List<?>) bridge.getMethod("appendTo", List.class, String.class)
                .invoke(nextScreenPins, List.of(), dimension);
        Map<UUID, String> colors = new LinkedHashMap<>();
        for (Object next : nextPoints) {
            UUID id = (UUID) waypoint.getField("id").get(next);
            int color = waypoint.getField("color").getInt(next);
            require((color >>> 24) == 255, "opaque waystone outline " + id);
            colors.put(id, String.format("%08X", color));
        }
        UUID id = (UUID) waypoint.getField("id").get(point);
        String color = String.format("%08X", waypoint.getField("color").getInt(point));
        require(color.equals(colors.get(id)), "outline color changed across independently built pin sets");
        require(colors.values().stream().distinct().count() > 1, "expected distinct outline colors on the test stones");
        record("map_outline_colors", colors);
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void record(String key, Object value) throws Exception {
        Files.writeString(Path.of("evidence/events.tsv"), key + "\t" + value + "\n", StandardOpenOption.APPEND);
    }
}
