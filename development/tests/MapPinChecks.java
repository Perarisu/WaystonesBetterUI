import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;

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
        List<?> knownPoints = checks.knownPoints();
        checks.verifyColors(knownPoints);
        checks.verifyHitArea(pin, knownPoints);
    }

    static void verifyRenderedIcons(List<?> pins, String screenshot, boolean radar) throws Exception {
        BufferedImage normal = ImageIO.read(Path.of("evidence", screenshot + ".png").toFile());
        BufferedImage frame = radar ? ImageIO.read(Path.of("evidence", screenshot + "-no-radar.png").toFile()) : normal;
        for (Object pin : pins) {
            MapPinChecks checks = new MapPinChecks(pin);
            String key = screenshot;
            if (pins.size() > 1) {
                String icon = checks.bridge.getMethod("texture", checks.point.getClass()).invoke(null, checks.point).toString();
                key += "_" + icon.substring(icon.lastIndexOf('/') + 1, icon.lastIndexOf('.'));
            }
            checks.verifyOutline(pin, key, normal, frame);
        }
        if (pins.size() > 1) record(screenshot + "_pixels", pins.size() + " material icons verified on one frame");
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

    private void verifyHitArea(Object pin, List<?> knownPoints) throws Exception {
        Class<?> pinType = pin.getClass();
        float x = (float) pinType.getMethod("x").invoke(pin);
        float y = (float) pinType.getMethod("headY").invoke(pin);
        float scale = (float) pinType.getMethod("scale").invoke(pin);
        int size = Math.round((float) pinType.getMethod("size").invoke(pin));
        int side = (int) bridge.getMethod("iconSide", boolean.class, float.class).invoke(null, true, scale);
        require(side == Math.round(24 * scale), "fullscreen waystone must render at 60% of the previous 40 GUI pixels");
        Method iconSide = bridge.getMethod("iconSide", boolean.class, float.class);
        for (float setting : new float[] {0.25f, 0.5f, 2f / 3, 1f, 1.5f, 2f}) {
            require((int) iconSide.invoke(null, true, setting) == Math.round(24 * setting), "map scale " + setting);
            require((int) iconSide.invoke(null, false, setting) == Math.round(16 * setting), "minimap scale " + setting);
        }
        Class<?> art = pinType.getClassLoader().loadClass("dev.diorama.render.Pins");
        float head = (float) art.getMethod("headAbove", point.getClass(), int.class).invoke(null, point, size);
        int extent = side + 4;
        require(Math.abs(head * scale - extent / 2f) < 0.001, "label clearance includes the two outside pixels");
        int left = Math.round(x - extent / 2f);
        int top = Math.round(y - extent / 2f);
        Method under = overlay.getMethod("under", List.class, double.class, double.class);
        var id = point.getClass().getField("id");
        Object other = knownPoints.get(0);
        if (id.get(other).equals(id.get(point))) other = knownPoints.get(1);
        require(!id.get(other).equals(id.get(point)) && bridge.getMethod("texture", point.getClass()).invoke(null, other) != null,
                "overlap fixture needs two distinct managed waystones");
        Object stacked = pinType.getConstructor(point.getClass(), float.class, float.class, float.class, float.class, boolean.class)
                .newInstance(other, x, pinType.getMethod("y").invoke(pin), (float) size, scale, pinType.getMethod("clamped").invoke(pin));
        verifyTopmost(under, pin, stacked, x, y);
        for (double cornerX : new double[] {left + 0.5, left + extent - 0.5}) {
            for (double cornerY : new double[] {top + 0.5, top + extent - 0.5}) {
                require(under.invoke(null, List.of(pin), cornerX, cornerY) == pin,
                        "missed icon corner " + cornerX + "," + cornerY);
                verifyTopmost(under, pin, stacked, cornerX, cornerY);
            }
        }
        for (double outsideX : new double[] {left - 0.1, left + extent}) {
            require(under.invoke(null, List.of(pin), outsideX, (double) y) == null, "outside horizontal edge " + outsideX);
        }
        for (double outsideY : new double[] {top - 0.1, top + extent, top + extent + 3.0}) {
            require(under.invoke(null, List.of(pin), (double) x, outsideY) == null, "outside vertical edge or label " + outsideY);
        }
        record("map_hit_area", "scale=" + scale + ", side=" + side + ", extent=" + extent + ", 4 outer corners hit, edges and label excluded");
        record("map_overlap", "center and four corners select the last drawn of two managed pins in both orders");
    }

    private static void verifyTopmost(Method under, Object first, Object second, double x, double y) throws Exception {
        require(under.invoke(null, List.of(first, second), x, y) == second, "top pin missed at " + x + "," + y);
        require(under.invoke(null, List.of(second, first), x, y) == first, "reversed top pin missed at " + x + "," + y);
    }

    private List<?> knownPoints() throws Exception {
        Class<?> waypoint = point.getClass();
        Object dimension = waypoint.getField("dimension").get(point);
        Object nextScreenPins = bridge.getConstructor().newInstance();
        return (List<?>) bridge.getMethod("appendTo", List.class, String.class)
                .invoke(nextScreenPins, List.of(), dimension);
    }

    private void verifyColors(List<?> nextPoints) throws Exception {
        Class<?> waypoint = point.getClass();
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

    private void verifyOutline(Object pin, String key, BufferedImage normal, BufferedImage frame) throws Exception {
        float scale = (float) pin.getClass().getMethod("scale").invoke(pin);
        int side = Math.round(24 * scale);
        int extent = side + 4;
        int left = Math.round((float) pin.getClass().getMethod("x").invoke(pin) - extent / 2f);
        int top = Math.round((float) pin.getClass().getMethod("headY").invoke(pin) - extent / 2f);
        int color = point.getClass().getField("color").getInt(point);
        ClassLoader game = bridge.getClassLoader();
        Class<?> resource = game.loadClass("net.minecraft.resources.ResourceLocation");
        Object icon = bridge.getMethod("texture", point.getClass()).invoke(null, point);
        Class<?> outline = game.loadClass(bridge.getPackageName() + ".WaystoneOutline");
        var shape = game.loadClass(outline.getName() + "$Shape").getDeclaredConstructor(resource, int.class);
        shape.setAccessible(true);
        var atlases = outline.getDeclaredField("ATLASES");
        atlases.setAccessible(true);
        Map<?, ?> rendered = (Map<?, ?>) atlases.get(null);
        Object entry = rendered.get(shape.newInstance(icon, side));
        require(entry instanceof Optional<?> mask && mask.isPresent(), "missing rendered outline for " + icon);
        Object client = WaystoneInteractionProbe.client;
        Object window = client.getClass().getMethod("m_91268_").invoke(client);
        int gui = (int) Math.round((double) window.getClass().getMethod("m_85449_").invoke(window));
        Object textures = client.getClass().getMethod("m_91097_").invoke(client);
        Object texture = textures.getClass().getMethod("m_118506_", resource).invoke(textures, ((Optional<?>) entry).orElseThrow());
        Class<?> dynamic = game.loadClass("net.minecraft.client.renderer.texture.DynamicTexture");
        require(dynamic.isInstance(texture), "registered mask must be a dynamic texture");
        Object pixels = dynamic.getMethod("m_117991_").invoke(texture);
        require(pixels != null, "missing native mask pixels");
        require((int) pixels.getClass().getMethod("m_84982_").invoke(pixels) == extent * 2
                && (int) pixels.getClass().getMethod("m_85084_").invoke(pixels) == extent, "aligned icon and mask with two-pixel margins");
        Object resources = client.getClass().getMethod("m_91098_").invoke(client);
        Method open = game.loadClass("net.minecraft.server.packs.resources.ResourceProvider").getMethod("m_215595_", resource);
        BufferedImage source;
        try (InputStream stream = (InputStream) open.invoke(resources, icon)) {
            source = ImageIO.read(stream);
        }
        require(source != null, "failed to decode source icon " + icon);
        Method readPixel = pixels.getClass().getMethod("m_84985_", int.class, int.class);
        int inner = 0, outer = 0;
        int opaque = 0, opaqueEdges = 0, blended = 0;
        int verified = 0, covered = 0;
        for (int row = 0; row < extent; row++) {
            for (int column = 0; column < extent; column++) {
                int x = column - 2, y = row - 2;
                int original = sample(source, side, x, y);
                int alpha = original >>> 24;
                int artwork = toArgb((int) readPixel.invoke(pixels, column, row));
                require(artwork == original || (alpha == 0 && (artwork >>> 24) == 0),
                        "atlas artwork differs from source at " + column + "," + row);
                int expected = expandedEdge(source, side, x, y) ? 255 : 0;
                int actual = (int) readPixel.invoke(pixels, extent + column, row) >>> 24;
                require(actual == expected, "mask alpha at " + column + "," + row + " expected " + expected + ", got " + actual);
                if (expected != 0) {
                    if (alpha >= 26) inner++;
                    else outer++;
                }
                // Without an underlay, a translucent texel also contains unknown terrain in the screenshot.
                if (expected == 0 && alpha < 255) continue;
                boolean translucent = alpha > 0 && alpha < 255;
                if (alpha == 255) {
                    opaque++;
                    if (expected == 255) opaqueEdges++;
                }
                if (translucent) blended++;
                int rgb = artworkOverOutline(original, color);
                covered += checkFrame(frame, normal, (left + column) * gui, (top + row) * gui, gui, rgb, translucent);
                verified++;
            }
        }
        require(inner > 0 && outer > 0 && opaqueEdges > 0,
                "expected intact opaque artwork over the inner mask and a visible outer stroke");
        record(key + "_pixels", icon + ", " + side + "px icon, inner=" + inner + ", outer=" + outer + ", artwork=" + opaque
                + ", opaque edges=" + opaqueEdges + ", blended=" + blended + ", verified " + verified * gui * gui
                + " framebuffer pixels, radar=" + (frame != normal) + ", changed under foreground=" + covered);
    }

    private static int toArgb(int nativeAbgr) {
        return (nativeAbgr & 0xFF00FF00) | ((nativeAbgr & 255) << 16) | ((nativeAbgr >>> 16) & 255);
    }

    private static int artworkOverOutline(int original, int color) {
        int alpha = original >>> 24;
        int result = 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int foreground = original >>> shift & 255;
            int background = color >>> shift & 255;
            int channel = (foreground * alpha + background * (255 - alpha) + 127) / 255;
            result |= channel << shift;
        }
        return result;
    }

    private static int checkFrame(BufferedImage frame, BufferedImage normal, int x, int y, int gui, int expected, boolean blended) {
        int covered = 0;
        for (int row = y; row < y + gui; row++) {
            for (int col = x; col < x + gui; col++) {
                int actual = frame.getRGB(col, row);
                // A GPU may round blended channels by one level. Opaque stroke and artwork must match exactly.
                for (int shift = 0; shift < 24; shift += 8) {
                    if (Math.abs((actual >> shift & 255) - (expected >> shift & 255)) > (blended ? 1 : 0)) {
                        throw new AssertionError(String.format("frame at %d,%d expected %08X, got %08X", col, row, expected, actual));
                    }
                }
                if (normal.getRGB(col, row) != actual) covered++;
            }
        }
        return covered;
    }

    // Expand the previous one-pixel ring in all directions, independently of the production fill algorithm.
    private static boolean expandedEdge(BufferedImage source, int side, int x, int y) {
        for (int row = y - 1; row <= y + 1; row++) {
            for (int col = x - 1; col <= x + 1; col++) {
                if (edgePixel(source, side, col, row)) return true;
            }
        }
        return false;
    }

    private static boolean edgePixel(BufferedImage source, int side, int x, int y) {
        if (occupied(source, side, x, y)) return false;
        for (int row = y - 1; row <= y + 1; row++) {
            for (int column = x - 1; column <= x + 1; column++) {
                if (occupied(source, side, column, row)) return true;
            }
        }
        return false;
    }

    private static boolean occupied(BufferedImage source, int side, int x, int y) {
        return (sample(source, side, x, y) >>> 24) >= 26;
    }

    private static int sample(BufferedImage source, int side, int x, int y) {
        if (x < 0 || y < 0 || x >= side || y >= side) return 0;
        int sourceX = (int) ((x + 0.5) * source.getWidth() / side);
        int sourceY = (int) ((y + 0.5) * source.getHeight() / side);
        return source.getRGB(sourceX, sourceY);
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static void record(String key, Object value) throws Exception {
        Files.writeString(Path.of("evidence/events.tsv"), key + "\t" + value + "\n", StandardOpenOption.APPEND);
    }
}
