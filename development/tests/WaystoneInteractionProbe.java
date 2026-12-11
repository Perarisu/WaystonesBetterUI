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
            if (Files.exists(Path.of("test-map-and-rest"))) {
                testMapTravel();
                testRest();
            }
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
        // Packs may generate structures above the flat preset. Clear headroom for every landing.
        command("forceload add -5 4 60 12");
        command("fill -5 64 4 60 75 12 minecraft:air");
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
        if (label.equals("waystone") && Files.exists(Path.of("test-map-and-rest"))) {
            on(client, () -> {
                click(screen, labeled(screen, "more"));
                click(screen, labeled(screen, "edit"));
                Object editor = activeScreen();
                require(editor.getClass().getSimpleName().equals("WaystoneEditor"), "row editor");
                Object tile = labeled(editor, "pick_icon");
                Object input = field(editor, "name");
                require((int)invoke(tile, "m_5711_")==20 && (int)invoke(tile, "m_93694_")==20, "20 square");
                checkEqual((int)invoke(tile, "m_252907_")+20,(int)invoke(input, "m_252907_")+(int)invoke(input, "m_93694_"), "label and input span");
                click(editor, labeled(editor, "cancel"));
                require(activeScreen()==screen, "restore browser"); record("list_edit", "row menu, 20x20 frame spans label and field");
                return null;
            });
        }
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

    private static Object activeScreen() throws Exception { return field(client, "f_91080_"); }

    private static Object openMap() throws Exception {
        on(client, () -> {
            require(activeScreen() == null, "free player input before map key");
            Object mapping = field(type("dev.diorama.DioramaClient"), "OPEN_MAP");
            String bound = (String) invoke(mapping, "m_90865_");
            checkEqual("key.keyboard.m", bound, "default fullscreen key in the new profile");
            int key = (int) invoke(field(mapping, "f_90816_"), "m_84873_");
            int scan = (int) invoke(type("org.lwjgl.glfw.GLFW"), "glfwGetKeyScancode", key);
            long handle = (long) invoke(invoke(client, "m_91268_"), "m_85439_");
            Object keyboard = field(client, "f_91068_");
            Method dispatch = type(MC + "client.KeyboardHandler").getDeclaredMethod("m_90893_",
                    long.class, int.class, int.class, int.class, int.class);
            dispatch.setAccessible(true);
            dispatch.invoke(keyboard, handle, key, scan, 1, 0);
            dispatch.invoke(keyboard, handle, key, scan, 0, 0);
            record("fullscreen_key", invoke(mapping, "m_90860_") + " = " + bound);
            return null;
        });
        await("Diorama fullscreen map", client, () -> type("dev.diorama.MapScreen").isInstance(activeScreen()));
        return on(client, () -> activeScreen());
    }

    private static Object targetPin(Object map, UUID destination) throws Exception {
        List<?> pins = (List<?>) invoke(map, "pins");
        Object target = null;
        for (Object pin : pins) {
            Object point = invoke(pin, "waypoint");
            if (!destination.equals(field(point, "id"))) continue;
            require(target == null, "one pin for the activated UUID " + destination);
            checkEqual("Pine Ridge", field(point, "name"), "map label");
            checkEqual("WAYSTONE", field(point, "kind").toString(), "map icon kind");
            target = pin;
        }
        return target;
    }

    private static void pointAtPin(Object map, UUID id, boolean drag) throws Exception {
        await("rendered target pin", client, () -> targetPin(map, id) != null);
        on(client, () -> {
            Object pin = targetPin(map, id);
            double x = (float) invoke(pin, "x"), y = (float) invoke(pin, "headY");
            Object hit = invoke(type("dev.diorama.waypoint.WaypointOverlay"), "under", invoke(map, "pins"), x, y);
            require(hit == pin, "Diorama's hit test selected the visible target at " + x + "," + y);
            invoke(map, "m_6375_", x, y, 0);
            if (drag) {
                x += 24;
                y += 14;
                invoke(map, "m_7979_", x, y, 0, 24.0, 14.0);
            }
            invoke(map, "m_6348_", x, y, 0);
            record(drag ? "map_drag_release" : "map_pin_click", id + " at GUI " + x + "," + y);
            return null;
        });
    }

    private record MapView(double u, double v, double zoom, String dimension) {}

    private static MapView mapView(Object map) throws Exception {
        double[] center = (double[]) invoke(map, "centre");
        return new MapView(center[0], center[1], (double) invoke(map, "zoom"), (String) invoke(map, "dimension"));
    }

    private static Object dialog(Object map) throws Exception {
        await("click opened a travel screen", client, () -> activeScreen() != null && activeScreen() != map
                && activeScreen().getClass().getName().startsWith("io.github.perarisu.waystonesbetterui."));
        return on(client, () -> activeScreen());
    }

    // Read the server's translated reply currently displayed by the screen.
    private static Object message(Object screen, String key) throws Exception {
        Object status = field(screen, "status");
        Object contents = invoke(status, "m_214077_");
        return type(MC + "network.chat.contents.TranslatableContents").isInstance(contents)
                && key.equals(invoke(contents, "m_237508_")) ? status : null;
    }

    private static Object confirmButton(Object screen) throws Exception {
        for (Object widget : children(screen)) {
            if (!type(MC + "client.gui.components.Button").isInstance(widget)) continue;
            Object contents = invoke(invoke(widget, "m_6035_"), "m_214077_");
            if (!type(MC + "network.chat.contents.TranslatableContents").isInstance(contents)) continue;
            String key = (String) invoke(contents, "m_237508_");
            if (key.equals("map.waystones_better_ui.travel")) return widget;
        }
        throw new AssertionError("could not find the visible travel confirmation button");
    }

    private static Object labeled(Object screen, String suffix) throws Exception {
        for (Object w : children(screen)) {
            if (!type(MC + "client.gui.components.Button").isInstance(w)) continue;
            Object contents=invoke(invoke(w,"m_6035_"),"m_214077_");
            if (type(MC+"network.chat.contents.TranslatableContents").isInstance(contents)
                    && ("gui.waystones_better_ui."+suffix).equals(invoke(contents,"m_237508_"))) return w;
        }
        throw new AssertionError("Missing button "+suffix);
    }

    private static Object rightClickStone(Object map, UUID id) throws Exception {
        Object pin=targetPin(map,id);
        double x=(float)invoke(pin,"x"), y=(float)invoke(pin,"headY");
        invoke(map,"m_6375_",x,y,1); invoke(map,"m_6348_",x,y,1);
        Object editor=activeScreen(); require(editor.getClass().getSimpleName().equals("WaystoneEditor"), "map right-click editor");
        return editor;
    }

    private static void testMapEditor(Object map, UUID id) throws Exception {
        MapView view=on(client, () -> mapView(map));
        for (String finish : List.of("cancel", "save")) {
            Object editor=on(client, () -> rightClickStone(map,id));
            if (finish.equals("cancel")) screenshot("map-editor");
            Object picker=on(client, () -> {
                require(field(editor,"selected")==null, "no icon override after cancel");
                click(editor,labeled(editor,"pick_icon")); return activeScreen();
            });
            if (finish.equals("cancel")) screenshot("icon-picker");
            on(client, () -> {
                enterText(picker,field(picker,"search"),"camp_check");
                click(picker,button(picker,"camp_check")); click(picker,labeled(picker,"use_icon"));
                require(activeScreen()==editor, "picker returned to editor");
                checkEqual("probe:textures/waypoint_icons/camp_check.png",field(editor,"selected").toString(),"resource pack icon");
                click(editor,labeled(editor,finish)); require(activeScreen()==map && view.equals(mapView(map)),"same map and zoom");
                return null;
            });
        }
        await("saved icon drawn on map",client,() -> {
            var point=invoke(targetPin(map,id),"waypoint");
            return "probe:textures/waypoint_icons/camp_check.png".equals(String.valueOf(invoke(type("io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins"),"texture",point)));
        });
        try (var files=Files.list(Path.of("config/waystones_better_ui/icons"))) {
            String json=Files.readString(files.findFirst().orElseThrow()); require(json.contains(id.toString()) && json.contains("camp_check.png"),"saved on disk");
        }
        record("map_editor", "custom pack search, select, cancel, save, live map refresh, profile file and camera verified");
    }

    private static void testMapTravel() throws Exception {
        UUID target = on(server, () -> {
            command("gamemode survival @a");
            command("gamerule doMobSpawning false");
            command("gamerule naturalRegeneration false");
            command("difficulty normal");
            moveByStone(0);
            Object tile = invoke(invoke(server, "m_129783_"), "m_7702_", pos(26));
            return (UUID) invoke(invoke(tile, "getWaystone"), "getWaystoneUid");
        });
        await("client stands at the origin", client, () -> Math.abs((double) invoke(player, "m_20185_") - 0.5) < 1);
        await("known minimap pin before first fullscreen map",client,() -> {
            var textures=(java.util.Map<?,?>)field(type("io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins"),"TEXTURES");
            for (Object p:textures.keySet()) if (target.equals(field(p,"id"))) return true;
            return false;
        });
        screenshot("hud-before-map"); record("minimap_before_map",target);
        Object map = openMap();
        await("initial native pin layout", client, () -> targetPin(map, target) != null);
        screenshot("map-pins");
        testMapEditor(map,target);
        MapView beforeDrag = on(client, () -> mapView(map));
        pointAtPin(map, target, true);
        await("drag panned without opening travel", client, () -> activeScreen() == map && !mapView(map).equals(beforeDrag));
        MapView panned = on(client, () -> mapView(map));
        pointAtPin(map, target, false);
        Object first = dialog(map);
        await("first server quote", client, () -> message(first, "map.waystones_better_ui.quote") != null);
        screenshot("map-confirmation");
        on(client, () -> invoke(first, "m_7933_", 256, 0, 0));
        await("cancel restores panned map", client, () -> activeScreen() == map && panned.equals(mapView(map)));
        record("map_cancel_preserved_view", panned);
        require(on(server, () -> Math.abs((double) invoke(serverPlayer, "m_20185_") - 0.5) < 1), "cancel kept origin");
        pointAtPin(map, target, false);
        Object second = dialog(map);
        await("enabled confirm after quote", client, () -> message(second, "map.waystones_better_ui.quote") != null
                && Boolean.TRUE.equals(field(confirmButton(second), "f_93623_")));
        on(client, () -> {
            checkEqual("Pine Ridge", invoke(invoke(second, "m_96636_"), "getString"), "selected stone title");
            String quote = (String) invoke(message(second, "map.waystones_better_ui.quote"), "getString");
            require(quote.contains("Amber Camp") && !quote.contains("waystones_better_ui."), "localized source and cost: " + quote);
            record("map_quote", quote);
            click(second, confirmButton(second));
            return null;
        });
        await("server map arrival", server, () -> arrival(serverPlayer, 26, "map_server_arrival"));
        await("client map arrival", client, () -> activeScreen() == null && arrival(player, 26, "map_client_arrival"));

        on(server, () -> {
            moveByStone(36);
            Object config = field(invoke(type(WS + "config.WaystonesConfig"), "getActive"), "inventoryButton");
            config.getClass().getField("inventoryButton").set(config, "ANY");
            invoke(type(WS + "core.PlayerWaystoneManager"), "setInventoryButtonCooldownUntil",
                    serverPlayer, System.currentTimeMillis() + 120_000);
            return null;
        });
        await("stand beyond physical origin range", client, () -> Math.abs((double) invoke(player, "m_20185_") - 36.5) < 1);
        Object secondMap = openMap();
        pointAtPin(secondMap, target, false);
        Object rejected = dialog(secondMap);
        await("server denied inventory cooldown", client, () -> message(rejected, "map.waystones_better_ui.cooldown") != null);
        on(client, () -> {
            require(Boolean.FALSE.equals(field(confirmButton(rejected), "f_93623_")), "blocked confirmation");
            String cooldown = (String) invoke(message(rejected, "map.waystones_better_ui.cooldown"), "getString");
            require(!cooldown.contains("waystones_better_ui.") && cooldown.matches(".*[0-9].*"), "localized cooldown duration: " + cooldown);
            record("map_cooldown", cooldown);
            invoke(rejected, "m_7933_", 256, 0, 0);
            invoke(secondMap, "m_7933_", 256, 0, 0);
            return null;
        });
        require(on(server, () -> Math.abs((double) invoke(serverPlayer, "m_20185_") - 36.5) < 1), "blocked travel kept position");
    }

    private static boolean arrival(Object who, int target, String label) throws Exception {
        double x = (double) invoke(who, "m_20185_"), y = (double) invoke(who, "m_20186_"), z = (double) invoke(who, "m_20189_");
        if (Math.abs(x - target - 0.5) > 3 || Math.abs(z - 8.5) > 3) return false;
        record(label, x + "," + y + "," + z);
        return true;
    }

    private record Vitals(long tick, float health, double x) {}

    private static Vitals vitals() throws Exception {
        long tick = (long) invoke(invoke(server, "m_129783_"), "m_46467_");
        return new Vitals(tick, (float) invoke(serverPlayer, "m_21223_"), (double) invoke(serverPlayer, "m_20185_"));
    }

    private static Vitals observeRest(String name, Vitals initial, int minimum, int maximum, float nextHealth) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(35);
        while (System.nanoTime() < deadline) {
            Vitals sample = on(server, () -> vitals());
            long delta = sample.tick - initial.tick;
            if (delta < minimum) checkEqual(initial.health, sample.health, name + " premature recovery at tick " + delta);
            else if (sample.health == nextHealth) {
                require(delta <= maximum, name + " was late: " + delta);
                record(name, initial + " -> " + sample);
                return sample;
            }
            require(delta <= maximum, name + " exceeded tick window at " + sample);
            Thread.sleep(35);
        }
        throw new AssertionError("world did not advance during " + name);
    }

    private static Vitals damage() throws Exception {
        Vitals before = vitals();
        command("damage @a[limit=1] 3 minecraft:generic");
        Vitals after = vitals();
        require(after.health < before.health, "real damage event reduced health");
        return after;
    }

    private static void testRest() throws Exception {
        Vitals start = on(server, () -> {
            moveByStone(0);
            invoke(serverPlayer, "m_21153_", 12.0F);
            return damage();
        });
        Vitals first = observeRest("rest_after_hit", start, 139, 146, start.health + 1);
        Vitals next = observeRest("rest_single_interval", first, 37, 43, first.health + 1);
        await("client health updated", client, () -> (float) invoke(player, "m_21223_") == next.health);
        Vitals hit = on(server, () -> damage());
        Vitals healed = observeRest("rest_second_hit_resets_delay", hit, 139, 146, hit.health + 1);
        Vitals outside = on(server, () -> { moveByStone(37); return vitals(); });
        checkEqual(healed.health, outside.health, "health on leaving");
        observeRest("rest_stopped_outside", outside, 100, 106, outside.health);
        Vitals overlap = on(server, () -> { moveByStone(6); return vitals(); });
        Vitals resumed = observeRest("rest_two_stones_resume", overlap, 39, 49, overlap.health + 1);
        observeRest("rest_two_stones_same_rate", resumed, 37, 43, resumed.health + 1);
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
