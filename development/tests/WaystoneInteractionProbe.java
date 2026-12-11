import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Java 17 agent for a disposable Forge 47.4.28 quick-play world, using SRG names from MC 1.20.1. */
public final class WaystoneInteractionProbe {
    static final String SCREEN = "io.github.perarisu.waystonesbetterui.client.WaystoneBrowserScreen";
    static final String MC = "net.minecraft.";
    static final String WS = "net.blay09.mods.waystones.";
    static final Path OUTPUT = Path.of("evidence");
    static Object client, server, player, serverPlayer;
    static ClassLoader gameLoader;

    public static void premain(String ignored, Instrumentation instrumentation) {
        Thread runner = new Thread(() -> run(instrumentation), "Waystones interaction test");
        runner.setDaemon(true);
        runner.start();
    }

    private static void run(Instrumentation instrumentation) {
        try {
            while (!Files.exists(Path.of("probe.request"))) Thread.sleep(200);
            Class<?> minecraft = Arrays.stream(instrumentation.getAllLoadedClasses())
                .filter(c -> c.getName().equals(MC + "client.Minecraft")).findFirst().orElseThrow();
            gameLoader = minecraft.getClassLoader();
            client = invoke(minecraft, "m_91087_");
            Files.createDirectory(OUTPUT);
            on(client, () -> {
                player = field(client, "f_91074_");
                server = invoke(client, "m_91092_");
                require(player != null && server != null, "joined integrated server");
                return null;
            });
            UUID uuid = (UUID) on(client, () -> invoke(player, "m_20148_"));
            serverPlayer = on(server, () -> invoke(invoke(server, "m_6846_"), "m_11259_", uuid));
            require(serverPlayer != null, "matching integrated server player");
            testModList();
            if (!Files.exists(Path.of("baseline-only"))) testWaystones();
            Files.writeString(Path.of("probe.result"), "passed\n");
            on(client, () -> invoke(client, "m_91395_"));
        } catch (Throwable t) {
            t.printStackTrace();
            try { Files.writeString(Path.of("probe.result"), "FAILED " + t + "\n"); }
            catch (Exception io) { io.printStackTrace(); }
        }
    }

    private static void testModList() throws Exception {
        Object list = on(client, () -> {
            Object widget = type("net.minecraftforge.client.gui.ModListScreen")
                .getConstructor(type(MC + "client.gui.screens.Screen")).newInstance(new Object[]{null});
            invoke(client, "m_91152_", widget);
            return widget;
        });
        forgeQuery(list, "Better UI", "short");
        if (!Files.exists(Path.of("baseline-only"))) forgeQuery(list, "传送石碑", "chinese");
        forgeQuery(list, "Waystones – Better UI", "full");
        screenshot("forge-better-ui");
        on(client, () -> invoke(client, "m_91152_", (Object)null));
    }

    private static void forgeQuery(Object list, String query, String label) throws Exception {
        on(client, () -> {
            Object search = field(list, "search");
            invoke(search, "m_94144_", "");
            enterText(list, search, query);
            return null;
        });
        await("Forge search for " + query, client, () -> {
            if (!query.equals(field(list, "lastFilterText"))) return false;
            for (Object row : (List<?>) invoke(field(list, "modList"), "m_6702_")) {
                Object info = invoke(row, "getInfo");
                if ("waystones_better_ui".equals(invoke(info, "getModId"))) {
                    record("forge_search_" + label, query + " -> waystones_better_ui, " + invoke(info, "getDisplayName") + " (" + invoke(info, "getVersion") + ")");
                    return true;
                }
            }
            return false;
        });
    }

    private static void testWaystones() throws Exception {
        on(server, () -> { setupStones(); return null; });
        openAndTravel(0, 26, "Amber Camp", "Pine Ridge", "Pine", "waystone");
        on(server, () -> { moveByStone(42); return null; });
        openAndTravel(42, 55, "Violet Dock", "Coral Gate", "Coral", "sharestone");
    }

    private static void setupStones() throws Exception {
        // This level has a single bedrock layer. Provide solid landings and daylight for the test coordinates.
        command("fill -5 63 4 60 63 12 minecraft:smooth_stone");
        command("time set noon");
        command("gamerule doDaylightCycle false");
        command("difficulty peaceful");
        command("experience add @a 40 levels");
        invoke(serverPlayer, "m_8999_", invoke(server, "m_129783_"), 0.5, 64.0, 10.2, 180f, 12f);
        stone(0, "waystone", "Amber Camp", true);
        stone(12, "waystone", "Mountain Pass", true);
        stone(26, "waystone", "Pine Ridge", true);
        stone(42, "sharestone", "Violet Dock", false);
        stone(55, "sharestone", "Coral Gate", false);
        invoke(type(WS + "core.WaystoneSyncManager"), "sendActivatedWaystones", serverPlayer);
    }

    private static void command(String command) throws Exception {
        invoke(invoke(server, "m_129892_"), "m_230957_", invoke(server, "m_129893_"), command);
    }

    private static void moveByStone(int x) throws Exception {
        invoke(serverPlayer, "m_8999_", invoke(server, "m_129783_"), x + 0.5, 64.0, 10.2, 180f, 12f);
    }

    private static Object pos(int x) throws Exception {
        return type(MC + "core.BlockPos").getConstructor(int.class, int.class, int.class).newInstance(x, 64, 8);
    }

    private static void stone(int x, String fieldName, String name, boolean activate) throws Exception {
        Object level = invoke(server, "m_129783_");
        Object position = pos(x), block = field(type(WS + "block.ModBlocks"), fieldName);
        Object state = invoke(block, "m_49966_");
        invoke(level, "m_46597_", position, state);
        invoke(block, "m_6402_", level, position, state, serverPlayer, field(type(MC + "world.item.ItemStack"), "f_41583_"));
        Object entity = invoke(level, "m_7702_", position);
        Object stone = invoke(entity, "getWaystone");
        if (type(WS + "core.WaystoneProxy").isInstance(stone)) stone = invoke(stone, "getBackingWaystone");
        invoke(stone, "setName", name);
        invoke(invoke(type(WS + "core.WaystoneManager"), "get", server), "updateWaystone", stone);
        if (activate) invoke(type(WS + "core.PlayerWaystoneManager"), "activateWaystone", serverPlayer, stone);
        invoke(type(WS + "core.WaystoneSyncManager"), "sendWaystoneUpdateToAll", server, stone);
        record("setup_" + x, name + " " + invoke(stone, "getWaystoneUid"));
    }

    private static void openAndTravel(int from, int to, String source, String destination, String query, String label) throws Exception {
        await("close enough to " + source, client, () -> Math.abs((double) invoke(player, "m_20185_") - (from + 0.5)) < 2
            && invoke(field(client, "f_91073_"), "m_7702_", pos(from)) != null);
        on(client, () -> {
            Object pos = pos(from), hit = type(MC + "world.phys.BlockHitResult")
                .getConstructor(type(MC + "world.phys.Vec3"), type(MC + "core.Direction"), type(MC + "core.BlockPos"), boolean.class)
                .newInstance(invoke(type(MC + "world.phys.Vec3"), "m_82512_", pos), field(type(MC + "core.Direction"), "SOUTH"), pos, false);
            Object result = invoke(field(client, "f_91072_"), "m_233732_", player, field(type(MC + "world.InteractionHand"), "MAIN_HAND"), hit);
            record(label + "_use", String.valueOf(result));
            return null;
        });
        await("open " + label + " list", client, () -> field(client, "f_91080_") != null
            && field(client, "f_91080_").getClass().getName().equals(SCREEN));
        Object screen = on(client, () -> field(client, "f_91080_"));
        on(server, () -> {
            Object menu = field(serverPlayer, "f_36096_");
            require(type(WS + "menu.WaystoneSelectionMenu").isInstance(menu), "native menu " + menu);
            checkEqual(source, invoke(invoke(menu, "getWaystoneFrom"), "getName"), "native origin");
            record(label + "_server_menu", menu.getClass().getName() + " " + invoke(menu, "getWarpMode"));
            return null;
        });
        List<String> before = on(client, () -> visibleDestinations(screen));
        require(before.size() >= 2 && before.contains(destination), "unfiltered routes " + before);
        record(label + "_original_rows", before);
        screenshot(label + "-list");
        Object box = on(client, () -> children(screen).stream().filter(w -> w.getClass().getName().equals(MC + "client.gui.components.EditBox"))
            .findFirst().orElseThrow(() -> new AssertionError("missing search field")));
        on(client, () -> { enterText(screen, box, query); return null; });
        await("filter " + destination, client, () -> {
            if (!query.equals(invoke(box, "m_94155_"))) return false;
            return visibleDestinations(screen).equals(List.of(destination)) && button(screen, destination) != null;
        });
        record(label + "_filtered_rows", query + " -> " + destination);
        screenshot(label + "-filtered");
        on(client, () -> {
            click(screen, button(screen, destination));
            record(label + "_clicked", destination);
            return null;
        });
        await("server arrival near " + destination, server, () -> {
            double x = (double) invoke(serverPlayer, "m_20185_"), z = (double) invoke(serverPlayer, "m_20189_");
            if (Math.abs(x - (to + 0.5)) > 3 || Math.abs(z - 8.5) > 3) return false;
            record(label + "_server_arrival", x + "," + invoke(serverPlayer, "m_20186_") + "," + z);
            return true;
        });
        await("client arrival near " + destination, client, () -> {
            double x = (double) invoke(player, "m_20185_"), z = (double) invoke(player, "m_20189_");
            if (field(client, "f_91080_") != null || Math.abs(x - (to + 0.5)) > 3 || Math.abs(z - 8.5) > 3) return false;
            record(label + "_client_arrival", x + "," + invoke(player, "m_20186_") + "," + z);
            return true;
        });
    }

    private static List<String> visibleDestinations(Object screen) throws Exception {
        List<String> names = new ArrayList<>();
        for (Object widget : children(screen)) {
            if (widget.getClass().getName().equals(SCREEN + "$DestinationButton")
                    && Boolean.TRUE.equals(field(widget, "f_93624_"))) {
                names.add((String) invoke(invoke(widget, "m_6035_"), "getString"));
            }
        }
        return names;
    }

    private static Object button(Object screen, String label) throws Exception {
        for (Object widget : children(screen)) {
            if (!type(MC + "client.gui.components.AbstractWidget").isInstance(widget)) continue;
            if (Boolean.FALSE.equals(field(widget, "f_93624_")) || Boolean.FALSE.equals(field(widget, "f_93623_"))) continue;
            if (label.equals(invoke(invoke(widget, "m_6035_"), "getString"))) return widget;
        }
        return null;
    }

    private static List<?> children(Object screen) throws Exception { return (List<?>) invoke(screen, "m_6702_"); }

    private static void enterText(Object screen, Object box, String query) throws Exception {
        click(screen, box);
        for (char c : query.toCharArray()) invoke(screen, "m_5534_", c, 0);
        checkEqual(query, invoke(box, "m_94155_"), "typed search value");
    }

    private static void click(Object screen, Object widget) throws Exception {
        double scale = screen.getClass().getName().equals(SCREEN) ? (float) invoke(screen, "contentScale") : 1.0;
        double x = ((int) invoke(widget, "m_252754_") + (int) invoke(widget, "m_5711_") / 2.0) * scale;
        double y = ((int) invoke(widget, "m_252907_") + (int) invoke(widget, "m_93694_") / 2.0) * scale;
        require(Boolean.TRUE.equals(invoke(screen, "m_6375_", x, y, 0)), "widget handled a left-click at " + x + "," + y);
        invoke(screen, "m_6348_", x, y, 0);
    }

    private static void screenshot(String name) throws Exception {
        // Wait for first-join recipe notifications to clear naturally. Keep a still-visible toast in the screenshot.
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (on(client, () -> {
            Object toasts = invoke(client, "m_91300_");
            return !((Collection<?>) field(toasts, "f_94915_")).isEmpty()
                || !((Collection<?>) field(toasts, "f_94916_")).isEmpty();
        }) && System.nanoTime() < limit) Thread.sleep(250);
        Thread.sleep(450);
        on(client, () -> {
            Object target = invoke(client, "m_91385_");
            try (AutoCloseable image = (AutoCloseable) invoke(type(MC + "client.Screenshot"), "m_92279_", target)) {
                invoke(image, "m_85066_", OUTPUT.resolve(name + ".png"));
            }
            return null;
        });
    }

    private static <T> T on(Object owner, Callable<T> task) throws Exception {
        FutureTask<T> future = new FutureTask<>(task);
        ((Executor) owner).execute(future);
        return future.get(60, TimeUnit.SECONDS);
    }

    private static void await(String condition, Object owner, Callable<Boolean> predicate) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        do {
            if (on(owner, predicate)) return;
            Thread.sleep(125);
        } while (System.nanoTime() < deadline);
        Object active = on(client, () -> field(client, "f_91080_"));
        throw new AssertionError("Timed out waiting for " + condition + ", current screen " + active);
    }

    private static void record(String key, Object value) throws Exception {
        Files.writeString(OUTPUT.resolve("events.tsv"), key + "\t" + value + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static void require(boolean valid, String message) { if (!valid) throw new AssertionError(message); }

    private static void checkEqual(Object expected, Object actual, String label) {
        require(expected.equals(actual), label + ", expected " + expected + ", got " + actual);
    }

    private static Class<?> type(String name) throws ClassNotFoundException { return Class.forName(name, false, gameLoader); }

    private static Object field(Object target, String name) throws Exception {
        Class<?> owner = target instanceof Class<?> cls ? cls : target.getClass();
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.trySetAccessible();
                return f.get(target instanceof Class<?> ? null : target);
            } catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(owner + "." + name);
    }

    private static Object invoke(Object target, String name, Object... args) throws Exception {
        Class<?> owner = target instanceof Class<?> cls ? cls : target.getClass();
        for (Method method : owner.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != args.length) continue;
            if (target instanceof Class<?> && !Modifier.isStatic(method.getModifiers())) continue;
            try {
                method.trySetAccessible();
                return method.invoke(target instanceof Class<?> ? null : target, args);
            } catch (IllegalArgumentException ignored) { }
            catch (InvocationTargetException e) { throw new IllegalStateException(owner + "." + name, e.getCause()); }
        }
        throw new NoSuchMethodException(owner + "." + name + " " + Arrays.toString(args));
    }
}
