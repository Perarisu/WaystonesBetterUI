import java.awt.image.BufferedImage;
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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

/** Java 17 agent for a disposable Forge 47.4.28 quick-play world, using SRG names from MC 1.20.1. */
public final class WaystoneInteractionProbe {
    static final String SCREEN = "io.github.perarisu.waystonesbetterui.client.WaystoneBrowserScreen";
    static final String PINS = "io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins";
    static final String SHARED_NAME = "琥珀营地";
    static final String PERSONAL_NAME = "天空村庄";
    static final String MC = "net.minecraft.";
    static final String WS = "net.blay09.mods.waystones.";
    static final Path OUTPUT = Path.of("evidence");
    static final boolean TEST_MAP = Files.exists(Path.of("test-map-and-rest"));
    static Object client, server, player, serverPlayer;
    static ClassLoader gameLoader;

    public static void premain(String ignored, Instrumentation instrumentation) {
        Thread runner = new Thread(() -> run(instrumentation), "Waystones interaction test");
        runner.setDaemon(true);
        runner.start();
    }

    private static void run(Instrumentation instrumentation) {
        try {
            while (!Files.exists(Path.of("probe.request")) && !Files.exists(Path.of("probe.world-load"))) Thread.sleep(200);
            if (Files.exists(Path.of("dedicated-server"))) {
                setupDedicated(instrumentation);
                return;
            }
            Class<?> minecraft = Arrays.stream(instrumentation.getAllLoadedClasses())
                .filter(c -> c.getName().equals(MC + "client.Minecraft")).findFirst().orElseThrow();
            gameLoader = minecraft.getClassLoader();
            client = invoke(minecraft, "m_91087_");
            Files.createDirectory(OUTPUT);
            if (Files.exists(Path.of("dedicated-client"))) {
                testDedicated(Files.readString(Path.of("dedicated-client")).equals("full"));
                Files.writeString(Path.of("probe.result"), "passed\n");
                on(client, () -> invoke(client, "m_91395_"));
                return;
            }
            if (Files.exists(Path.of("test-dimensions"))) {
                while (!Files.exists(Path.of("probe.request"))) {
                    on(client, () -> {
                        Object screen = activeScreen();
                        if (type(MC + "client.gui.screens.ConfirmScreen").isInstance(screen)
                                && "selectWorld.backupQuestion.experimental".equals(translationKey(invoke(screen, "m_96636_")))) {
                            for (Object widget : children(screen)) {
                                if ("gui.proceed".equals(translationKey(invoke(widget, "m_6035_")))) {
                                    record("experimental_world", "confirmed Forge prompt for the disposable dimension world");
                                    click(screen, widget);
                                    break;
                                }
                            }
                        }
                        return null;
                    });
                    Thread.sleep(200);
                }
            }
            on(client, () -> {
                player = field(client, "f_91074_");
                server = invoke(client, "m_91092_");
                require(player != null && server != null, "joined integrated server");
                Object window = invoke(client, "m_91268_");
                record("gui_scale", invoke(window, "m_85449_"));
                record("gui_size", invoke(window, "m_85445_") + "x" + invoke(window, "m_85446_"));
                return null;
            });
            UUID uuid = (UUID) on(client, () -> invoke(player, "m_20148_"));
            serverPlayer = on(server, () -> invoke(invoke(server, "m_6846_"), "m_11259_", uuid));
            require(serverPlayer != null, "matching integrated server player");
            testModList();
            if (!Files.exists(Path.of("baseline-only"))) testWaystones();
            if (TEST_MAP) {
                testMapTravel();
                testRest();
            }
            if (Files.exists(Path.of("test-dimensions"))) testDimensions();
            Files.writeString(Path.of("probe.result"), "passed\n");
            on(client, () -> invoke(client, "m_91395_"));
        } catch (Throwable t) {
            t.printStackTrace();
            try { Files.writeString(Path.of("probe.result"), "FAILED " + t + "\n"); }
            catch (Exception io) { io.printStackTrace(); }
        }
    }

    private static void setupDedicated(Instrumentation instrumentation) throws Exception {
        Class<?> hooks = Arrays.stream(instrumentation.getAllLoadedClasses())
                .filter(cls -> cls.getName().equals("net.minecraftforge.server.ServerLifecycleHooks")).findFirst().orElseThrow();
        gameLoader = hooks.getClassLoader();
        server = invoke(hooks, "getCurrentServer");
        Files.createDirectory(OUTPUT);
        on(server, () -> {
            serverPlayer = ((List<?>) invoke(invoke(server, "m_6846_"), "m_11314_")).get(0);
            setupStones();
            command("difficulty normal");
            command("gamerule naturalRegeneration false");
            invoke(serverPlayer, "m_21153_", 8.0F);
            return null;
        });
        Files.writeString(Path.of("probe.result"), "ready");
    }

    private static void testDedicated(boolean full) throws Exception {
        String root = "io.github.perarisu.waystonesbetterui.";
        on(client, () -> {
            player = field(client, "f_91074_");
            require(player != null && invoke(client, "m_91092_") == null, "dedicated connection");
            Object connection = invoke(invoke(client, "m_91403_"), "m_104910_");
            checkEqual(full, invoke(type(root + "travel.MapTravelNetwork"), "available", connection), "map channel");
            Object defaults = field(type(root + "rest.RestNetwork$Preferences"), "DEFAULT");
            checkEqual(full, invoke(type(root + "rest.RestNetwork"), "configure", connection, defaults), "rest channel");
            record("server_addon", full);
            return null;
        });
        Object screen = openBrowser(0, "Amber Camp", "dedicated");
        await("Mountain Pass row", client, () -> button(screen, "Mountain Pass") != null);
        screenshot("dedicated-list");
        on(client, () -> {
            click(screen, button(screen, "Mountain Pass"));
            return null;
        });
        await("Waystones arrival", client, () -> activeScreen() == null && Math.abs((double) invoke(player, "m_20185_") - 12.5) < 3);
        Thread.sleep(2000);
        on(client, () -> {
            float health = (float) invoke(player, "m_21223_");
            checkEqual(full ? 1 : -1, regeneration(player), "Regeneration II");
            checkEqual(full, field(type(root + "client.RestParticles"), "rings") != null, "green ring packet");
            require(full ? health > 8 : health == 8, "health after warp: " + health);
            record("native_arrival", "Mountain Pass x=" + invoke(player, "m_20185_") + ", health=" + health
                    + ", regeneration=" + (regeneration(player) + 1) + ", rings=" + full);
            return null;
        });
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
        if (Files.exists(Path.of("test-inventory-return"))) {
            testInventoryReturn();
            testRestrictedRename();
            testPagedBrowser();
        }
    }

    private static String translationKey(Object component) throws Exception {
        return (String) invoke(invoke(component, "m_214077_"), "m_237508_");
    }

    private static void testDimensions() throws Exception {
        boolean chinese = Files.readString(Path.of("test-dimensions")).equals("zh_cn");
        String prefix = "cataclysm_dimension:cataclysm_";
        String forge = prefix + "forge_of_aeons";
        String name = chinese ? "万古熔炉" : "Forge of Aeons";
        Map<String, String> names = Map.of(
            forge, name,
            prefix + "abyssal_depths", chinese ? "渊墟沉都" : "Abyssal Depths",
            prefix + "pharaohs_bane", chinese ? "法老诅境" : "Pharaoh's Bane",
            prefix + "infernos_maw", chinese ? "焚烬之喉" : "Inferno's Maw",
            prefix + "souls_anvil", chinese ? "魂锻砧墟" : "Soulforge Anvil",
            prefix + "bastion_lost", chinese ? "遗亡坚垒" : "Bastion of the Lost",
            prefix + "sanctum_fallen", chinese ? "圣陨禁域" : "Sanctum Fallen",
            prefix + "eternal_frosthold", chinese ? "永锢冰狱" : "Eternal Frosthold");
        on(client, () -> {
            for (var entry : names.entrySet()) {
                Object text = invoke(type(SCREEN), "dimensionName", entry.getKey());
                checkEqual(entry.getValue(), invoke(text, "getString"), entry.getKey());
                record(entry.getKey(), entry.getValue());
            }
            String unknown = "test:cataclysm_forge_of_aeons";
            checkEqual(unknown, invoke(invoke(type(SCREEN), "dimensionName", unknown), "getString"), "unknown dimension");
            return null;
        });
        on(server, () -> {
            for (Object level : (Iterable<?>) invoke(server, "m_129785_")) {
                if (!forge.equals(dimensionId(level))) continue;
                command("execute in " + forge + " run forceload add -3 5 3 12");
                command("execute in " + forge + " run fill -3 64 5 3 70 12 minecraft:air");
                command("execute in " + forge + " run fill -3 63 5 3 63 12 minecraft:smooth_stone");
                invoke(serverPlayer, "m_8999_", level, 0.5, 64.0, 10.2, 180f, 12f);
                stone(level, 0, "waystone", "迎风驿碑", true);
                invoke(type(WS + "core.WaystoneSyncManager"), "sendActivatedWaystones", serverPlayer);
                return null;
            }
            throw new AssertionError("Missing server dimension " + forge);
        });
        await("client in " + forge, client, () -> {
            player = field(client, "f_91074_");
            Object level = field(client, "f_91073_");
            return player != null && level != null && forge.equals(dimensionId(level)) && activeScreen() != null
                    && activeScreen().getClass().getSimpleName().equals("WaystoneEditor");
        });
        screenshot("dimension-editor");
        on(client, () -> {
            Object editor = activeScreen();
            Object location = invoke(field(editor, "location"), "getString");
            checkEqual(name + " · 0, 65, 8", location, "editor location");
            record("dimension_editor", location);
            invoke(editor, "m_7379_");
            return null;
        });
        Object browser = openBrowser(0, "迎风驿碑", "dimension");
        on(client, () -> {
            checkEqual(forge, field(browser, "dimension"), "selected dimension ID");
            for (Object widget : children(browser)) {
                if (widget.getClass().getSimpleName().equals("CategoryButton") && forge.equals(field(widget, "id"))) {
                    checkEqual(name, invoke(invoke(widget, "m_6035_"), "getString"), "sidebar label");
                    record("dimension_sidebar", name);
                    return null;
                }
            }
            throw new AssertionError("Missing dimension button");
        });
        screenshot("dimension-sidebar");
        on(client, () -> {
            click(browser, labeled(browser, "all_dimensions"));
            for (String query : List.of(forge, name)) {
                if (query.equals(name)) click(browser, labeled(browser, "clear_search"));
                enterText(browser, field(browser, "search"), query);
                List<?> matches = (List<?>) field(browser, "filtered");
                checkEqual(1, matches.size(), "search " + query);
                checkEqual(forge, invoke(matches.get(0), "dimension"), "matched dimension");
            }
            record("dimension_search", forge + " / " + name + " -> 迎风驿碑");
            return null;
        });
        screenshot("dimension-search");
    }

    private static String dimensionId(Object level) throws Exception {
        return invoke(invoke(level, "m_46472_"), "m_135782_").toString();
    }

    private static void testPagedBrowser() throws Exception {
        String longName = "云海群岛 · 北方高塔与远古遗迹之间的旅人驿站";
        String origin = on(server, () -> {
            for (int position : new int[]{4, 8, 16, 20, 30, 34}) {
                stone(position, "waystone", "Camp " + position, true);
            }
            stone(38, "waystone", longName, true);
            invoke(type(WS + "core.WaystoneSyncManager"), "sendActivatedWaystones", serverPlayer);
            return serverName(26);
        });
        Object browser = openBrowser(26, origin, "paged");
        on(client, () -> {
            checkEqual(10, ((List<?>) field(browser, "filtered")).size(), "ten real destinations");
            int rows = (int) field(browser, "rows");
            for (int page = 0; page < 4 && (int) field(browser, "offset") > 0; page++) {
                click(browser, field(browser, "previous"));
            }
            checkEqual(0, field(browser, "offset"), "first page");
            click(browser, field(browser, "next"));
            int offset = (int) field(browser, "offset");
            checkEqual(Math.min(rows, 10 - rows), offset, "page button advances visible rows");
            List<String> visible = visibleDestinations(browser);
            Object dimension = field(browser, "dimension");
            click(browser, field(browser, "favoritesTab"));
            require(visibleDestinations(browser).isEmpty(), "empty favorites on separate page");
            click(browser, field(browser, "allTab"));
            checkEqual(offset, field(browser, "offset"), "restore page scroll");
            checkEqual(dimension, field(browser, "dimension"), "restore dimension");
            checkEqual(visible, visibleDestinations(browser), "restore page contents");
            record("paged_browser", "10 destinations, restored dimension, visible labels and offset " + offset);
            return null;
        });
        screenshot("waystone-page");
        Object destination = on(client, () -> {
            enterText(browser, field(browser, "search"), "云海");
            checkEqual(List.of(longName), visibleDestinations(browser), "search for long name");
            return button(browser, longName);
        });
        screenshot("waystone-tooltip", destination);
        on(client, () -> {
            checkEqual(destination, field(field(browser, "tips"), "previous"), "tooltip anchored to clipped destination");
            record("long_name", "full name retained for search and tooltip: " + longName);
            invoke(browser, "m_7933_", 256, 0, 0);
            require(activeScreen() == null, "close long list");
            return null;
        });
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
        stone(12, "mossyWaystone", "Mountain Pass", true);
        stone(26, "blackstoneWaystone", "Pine Ridge", true);
        stone(42, "sharestone", "Violet Dock", false);
        stone(55, "sharestone", "Coral Gate", false);
        invoke(type(WS + "core.WaystoneSyncManager"), "sendActivatedWaystones", serverPlayer);
    }

    private static void awaitMaterialIcons(Map<UUID, String> textures) throws Exception {
        Class<?> icons = type("io.github.perarisu.waystonesbetterui.client.WaystoneIcons");
        Class<?> travel = type("io.github.perarisu.waystonesbetterui.client.map.MapTravelClient");
        await("six activated waystones and their material textures", client, () -> {
            List<?> catalog = (List<?>) invoke(icons, "catalog");
            var found = new java.util.HashSet<UUID>();
            for (Object stone : (List<?>) invoke(travel, "targets")) {
                UUID id = (UUID) invoke(stone, "getWaystoneUid");
                String expected = textures.get(id);
                if (expected == null) continue;
                Object icon = invoke(icons, "resolve", stone);
                if (!expected.equals(icon.toString())) return false;
                require(catalog.contains(icon), "icon picker contains " + icon);
                found.add(id);
            }
            return found.equals(textures.keySet());
        });
        record("built_in_waystone_icons", "all six placed materials resolve to their own textures in the icon picker");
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
        stone(invoke(server, "m_129783_"), x, fieldName, name, activate);
    }

    private static void stone(Object level, int x, String fieldName, String name, boolean activate) throws Exception {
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
        record((level == invoke(server, "m_129783_") ? "setup_" : "dimension_setup_") + x, name + " " + invoke(stone, "getWaystoneUid"));
    }

    private static Object openBrowser(int from, String source, String label) throws Exception {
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
        if (server == null) return screen;
        on(server, () -> {
            Object menu = field(serverPlayer, "f_36096_");
            require(type(WS + "menu.WaystoneSelectionMenu").isInstance(menu), "native menu " + menu);
            checkEqual(source, invoke(invoke(menu, "getWaystoneFrom"), "getName"), "native origin");
            record(label + "_server_menu", menu.getClass().getName() + " " + invoke(menu, "getWarpMode"));
            return null;
        });
        return screen;
    }

    private static void openAndTravel(int from, int to, String source, String destination, String query, String label) throws Exception {
        Object initial = openBrowser(from, source, label);
        List<String> before = on(client, () -> visibleDestinations(initial));
        require(before.size() >= 2 && before.contains(destination), "unfiltered routes " + before);
        record(label + "_original_rows", before);
        screenshot(label + "-list");
        verifyListSlots(initial, label, source, before);
        if (label.equals("waystone")) {
            testSlotDrag(initial, destination, before);
            testAllTabHover(initial);
            testFavorites(initial, before, destination);
        }
        Object screen = label.equals("waystone") && TEST_MAP
                ? testListEditor(initial, from, source) : initial;
        Object box = on(client, () -> field(screen, "search"));
        on(client, () -> {
            enterText(screen, box, "test");
            click(screen, labeled(screen, "clear_search"));
            typeInFocusedField(screen, box, query);
            return null;
        });
        await("filter " + destination, client, () -> {
            if (!query.equals(invoke(box, "m_94155_"))) return false;
            return visibleDestinations(screen).equals(List.of(destination)) && button(screen, destination) != null;
        });
        record(label + "_filtered_rows", query + " -> " + destination);
        screenshot(label + "-filtered");
        on(client, () -> {
            Object row = button(screen, destination);
            double scale = (float) invoke(screen, "contentScale");
            double centerX = ((int) invoke(row, "m_252754_") + 16) * scale;
            double centerY = ((int) invoke(row, "m_252907_") + 15) * scale;
            require((boolean) invoke(screen, "m_6375_", centerX, centerY, 0), "press icon slot");
            require((boolean) invoke(screen, "m_6348_", centerX, centerY, 0), "release icon slot");
            require((boolean) field(screen, "selectionSent"), "icon click selects its row");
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

    private static int pixel(BufferedImage frame, double scale, int left, int top) {
        return frame.getRGB((int) ((left + 0.5) * scale), (int) ((top + 0.5) * scale)) & 0xFFFFFF;
    }

    private static void verifySlot(BufferedImage frame, double scale, int left, int top, int size, boolean blue) {
        int[] offsets = {0, 1, size - 2, size - 1};
        int[] colors = {0x1E1E1F, blue ? 0x182B44 : 0x242425, blue ? 0x536071 : 0x5A5B5B, 0x1E1E1F};
        for (int index = 0; index < offsets.length; index++) {
            int offset = offsets[index];
            checkEqual(colors[index], pixel(frame, scale, left + offset, top + size / 2), "slot column " + offset);
            checkEqual(colors[index], pixel(frame, scale, left + size / 2, top + offset), "slot row " + offset);
        }
        if (size == 22) checkEqual(blue ? 0x29394E : 0x313233, pixel(frame, scale, left + 2, top + 2), "slot face");
    }

    private static double renderScale(Object screen) throws Exception {
        return (float) invoke(screen, "contentScale") * (double) invoke(invoke(client, "m_91268_"), "m_85449_");
    }

    private static void verifyListSlots(Object screen, String label, String source, List<String> names) throws Exception {
        var frame = ImageIO.read(OUTPUT.resolve(label + "-list.png").toFile());
        on(client, () -> {
            require(names.contains(source), "current location visible");
            double scale = renderScale(screen);
            int left = (int) field(screen, "mainX") + 5;
            int top = (int) field(screen, "listTop");
            for (int index = 0; index < names.size(); index++) {
                boolean current = names.get(index).equals(source);
                verifySlot(frame, scale, left, top + index * 36 + (current ? 5 : 4), 22, current);
            }
            record(label + "_slots", names.size() + " recessed 22x22 slots, gray destinations and blue origin");
            return null;
        });
    }

    private static void testSlotDrag(Object screen, String destination, List<String> original) throws Exception {
        Object row = on(client, () -> button(screen, destination));
        screenshot("waystone-row-hover", row);
        var hover = ImageIO.read(OUTPUT.resolve("waystone-row-hover.png").toFile());
        on(client, () -> {
            int left = (int) invoke(row, "m_252754_");
            int top = (int) invoke(row, "m_252907_");
            double scale = renderScale(screen);
            checkEqual(0x58585A, pixel(hover, scale, left + 3, top + 15), "row hover");
            verifySlot(hover, scale, left + 5, top + 4, 22, false);
            if (!(boolean) invoke(client, "m_91302_")) {
                invoke(client, "m_7440_", true);
                record("slot_drag_focus", "sent window-active event to the isolated client before synthetic press");
            }
            double factor = (float) invoke(screen, "contentScale");
            require((boolean) invoke(screen, "m_6375_", (left + 16) * factor, (top + 16) * factor, 0), "hold slot");
            return null;
        });
        await("icon long press", client, () -> (boolean) invoke(field(screen, "entryGesture"), "dragging"));
        screenshot("waystone-drag", row);
        var drag = ImageIO.read(OUTPUT.resolve("waystone-drag.png").toFile());
        on(client, () -> {
            verifySlot(drag, renderScale(screen), (int) invoke(row, "m_252754_") + 9,
                    (int) invoke(row, "m_252907_") + 4, 22, true);
            invoke(screen, "m_6348_", 1.0, 1.0, 0);
            checkEqual(original, visibleDestinations(screen), "drag outside cancels sort");
            require(!(boolean) field(screen, "selectionSent"), "drag did not travel");
            record("slot_drag", "row-only hover, hold icon for blue preview, release outside without sorting or travel");
            return null;
        });
    }

    private static void previewScreenshot(String name, Object screen, int offset) throws Exception {
        screenshot(name);
        var frame = ImageIO.read(OUTPUT.resolve(name + ".png").toFile());
        on(client, () -> {
            verifySlot(frame, renderScale(screen), (int) field(screen, "x") + 12, (int) field(screen, "y") + offset, 36, false);
            record(name + "_slot", "36x36 preview with inset edges");
            return null;
        });
    }

    private static void testAllTabHover(Object screen) throws Exception {
        Object tab = on(client, () -> field(screen, "allTab"));
        screenshot("waystone-all-hover", tab);
        var image = ImageIO.read(OUTPUT.resolve("waystone-all-hover.png").toFile());
        on(client, () -> {
            require(activeScreen() == screen && (boolean) field(tab, "selected") && (boolean) invoke(tab, "m_274382_"),
                    "All tab is selected and hovered");
            double scale = renderScale(screen);
            // Sample away from the label, halfway through each former one-GUI-pixel outline strip.
            int x = (int) (((int) invoke(tab, "m_252754_") + (int) invoke(tab, "m_5711_") * 0.75) * scale);
            int y = (int) invoke(tab, "m_252907_");
            int height = (int) invoke(tab, "m_93694_");
            int face = image.getRGB(x, (int) ((y + 3.5) * scale)) & 0xFFFFFF;
            int above = image.getRGB(x, (int) ((y - 0.5) * scale)) & 0xFFFFFF;
            int below = image.getRGB(x, (int) ((y + height + 0.5) * scale)) & 0xFFFFFF;
            record("all_tab_hover", String.format("scale %s, face #%06X, above #%06X, below #%06X", scale, face, above, below));
            checkEqual(0xA8C6FF, face, "selected hover color");
            checkEqual(0x1E1E1F, above, "title bar edge above hovered tab");
            checkEqual(0x313233, below, "list background below hovered tab");
            int middle = (int) (((int) invoke(tab, "m_252754_") + (int) invoke(tab, "m_5711_") / 2.0) * scale);
            checkEqual(0x182B44, image.getRGB(middle, (int) ((y + height - 2.5) * scale)) & 0xFFFFFF,
                    "selected tab has a short persistent underline");
            checkEqual(0xA8C6FF, image.getRGB(x, (int) ((y + height - 2.5) * scale)) & 0xFFFFFF,
                    "underline is not a full width border");
            return null;
        });
    }

    private static void testFavorites(Object screen, List<String> original, String destination) throws Exception {
        on(client, () -> {
            require(((Collection<?>) field(screen, "favorites")).isEmpty(), "fresh profile favorites");
            Object star = labeled(screen, "favorite", original.indexOf(destination));
            double scale = (float) invoke(screen, "contentScale");
            double left = (int) invoke(star, "m_252754_");
            double top = (int) invoke(star, "m_252907_");
            require((boolean) invoke(screen, "m_6375_", (left + 4) * scale, (top + 4) * scale, 0), "press favorite");
            require(((Collection<?>) field(screen, "favorites")).isEmpty(), "press alone does not favorite");
            invoke(screen, "m_6348_", 1.0, 1.0, 0);
            require(((Collection<?>) field(screen, "favorites")).isEmpty(), "release outside cancels favorite");
            record("button_release", "press, release outside: no change; click inside: favorite");
            click(screen, star);
            click(screen, field(screen, "favoritesTab"));
            checkEqual(List.of(destination), visibleDestinations(screen), "only the starred destination");
            return null;
        });
        screenshot("waystone-favorites");
        on(client, () -> {
            click(screen, field(screen, "allTab"));
            checkEqual(original, visibleDestinations(screen), "all destinations after favorites");
            click(screen, labeled(screen, "unfavorite"));
            require(((Collection<?>) field(screen, "favorites")).isEmpty(), "unstarred destination");
            click(screen, field(screen, "favoritesTab"));
            require(visibleDestinations(screen).isEmpty(), "empty favorites after unstar");
            return null;
        });
        screenshot("waystone-favorites-empty");
        on(client, () -> {
            click(screen, field(screen, "allTab"));
            checkEqual(original, visibleDestinations(screen), "restore original list after unstar");
            return null;
        });
        record("list_favorites", destination + " starred, favorites only, all, unstar, empty favorites, all restored");
    }

    private static Object serverStone(int x) throws Exception {
        Object tile = invoke(invoke(server, "m_129783_"), "m_7702_", pos(x));
        return invoke(tile, "getWaystone");
    }

    private static String serverName(int x) throws Exception {
        return (String) invoke(serverStone(x), "getName");
    }

    private static void rowMenu(Object screen, String name) throws Exception {
        int index = visibleDestinations(screen).indexOf(name);
        require(index >= 0, "missing row " + name);
        click(screen, labeled(screen, "more", index));
    }

    private static void changeName(Object editor, String oldName, String newName, boolean personal) throws Exception {
        require(editor.getClass().getSimpleName().equals("WaystoneEditor"), "waystone editor");
        checkEqual(personal, field(editor, "personalAlias"), "name editing mode");
        Object input = field(editor, "name");
        checkEqual(oldName, invoke(input, "m_94155_"), "initial name");
        require((boolean) invoke(input, "m_93696_"), "name field initially focused");
        click(editor, input);
        invoke(input, "m_94201_");
        invoke(input, "m_94208_", 0);
        long handle = (long) invoke(invoke(client, "m_91268_"), "m_85439_");
        Method dispatch = type(MC + "client.KeyboardHandler").getDeclaredMethod("m_90889_", long.class, int.class, int.class);
        dispatch.setAccessible(true);
        String prefix = newName.substring(0, 2);
        for (char character : (prefix + "错").toCharArray()) {
            dispatch.invoke(field(client, "f_91068_"), handle, (int) character, 0);
        }
        checkEqual(prefix + "错", invoke(input, "m_94155_"), "keyboard Chinese characters");
        invoke(editor, "m_7933_", 259, 0, 0);
        checkEqual(prefix, invoke(input, "m_94155_"), "editor backspace");
        invoke(input, "m_94164_", newName.substring(2));
        checkEqual(newName, invoke(input, "m_94155_"), "multi-character insert");
    }

    private static Object testListEditor(Object screen, int from, String origin) throws Exception {
        Object edit = on(client, () -> {
            int index = visibleDestinations(screen).indexOf(origin);
            Object trigger = labeled(screen, "more", index);
            click(screen, trigger);
            invoke(screen, "m_7933_", 269, 0, 0);
            checkEqual(labeled(screen, "forget_action"), invoke(screen, "m_7222_"), "End focuses last command");
            invoke(screen, "m_7933_", 268, 0, 0);
            checkEqual(labeled(screen, "edit"), invoke(screen, "m_7222_"), "Home focuses first command");
            invoke(screen, "m_7933_", 256, 0, 0);
            checkEqual(trigger, invoke(screen, "m_7222_"), "Escape restores more button focus");
            invoke(screen, "m_7933_", 264, 0, 0);
            checkEqual(labeled(screen, "edit"), invoke(screen, "m_7222_"), "Down opens commands");
            double scale = (float) invoke(screen, "contentScale");
            double left = ((int) field(screen, "mainX") + 2) * scale;
            double top = ((int) field(screen, "listTop") + 42) * scale;
            invoke(screen, "m_6375_", left, top, 0);
            invoke(screen, "m_6348_", left, top, 0);
            require(field(screen, "contextStone") == null && !(boolean) field(screen, "selectionSent"), "no click-through");
            rowMenu(screen, origin);
            List<String> order = visibleDestinations(screen);
            boolean last = index == order.size() - 1;
            click(screen, labeled(screen, last ? "move_up" : "move_down"));
            checkEqual(index + (last ? -1 : 1), visibleDestinations(screen).indexOf(origin), "move selected destination");
            click(screen, labeled(screen, last ? "move_down" : "move_up"));
            checkEqual(order, visibleDestinations(screen), "move same destination back");
            return labeled(screen, "edit");
        });
        screenshot("waystone-menu", edit);
        var menu = ImageIO.read(OUTPUT.resolve("waystone-menu.png").toFile());
        on(client, () -> {
            double scale = renderScale(screen);
            int left = (int) field(screen, "menuX");
            int top = (int) field(screen, "menuY");
            int row = (int) invoke(edit, "m_93694_");
            require(top >= (int) field(screen, "listTop"), "command menu avoids tabs and search");
            require(top + (int) field(screen, "menuHeight") <= (int) field(screen, "footerY"), "command menu above footer");
            int sampleX = (int) ((left + 6.5) * scale);
            int[] expected = {0x1E1E1F, 0x6D6D6E, 0x242425, 0x242425, 0x6D6D6E, 0x313233};
            int[] samples = {0, 1, 2, row - 1, row, row + 1};
            for (int sample = 0; sample < samples.length; sample++) {
                int sampleY = (int) ((top + samples[sample] + 0.5) * scale);
                checkEqual(expected[sample], menu.getRGB(sampleX, sampleY) & 0xFFFFFF, "menu edge/hover/divider " + sample);
            }
            record("command_menu", "focus restore, no click-through, down/up reorder, 1px shared edges, dark hover, viewport bounds");
            click(screen, labeled(screen, "forget_action"));
            checkEqual(labeled(screen, "cancel"), invoke(screen, "m_7222_"), "safe dialog focus");
            return null;
        });
        screenshot("waystone-forget");
        Object editor = on(client, () -> {
            click(screen, labeled(screen, "cancel"));
            require(activeScreen() == screen && visibleDestinations(screen).contains(origin), "forget cancelled");
            rowMenu(screen, origin);
            checkEqual(labeled(screen, "edit"), invoke(screen, "m_7222_"), "menu focus starts on Edit");
            invoke(screen, "m_7933_", 265, 0, 0);
            checkEqual(labeled(screen, "forget_action"), invoke(screen, "m_7222_"), "Up wraps to the last row");
            invoke(screen, "m_7933_", 264, 0, 0);
            invoke(screen, "m_7933_", 257, 0, 0);
            record("menu_navigation", "more, up to forget, down to edit, enter");
            Object current = activeScreen();
            changeName(current, origin, SHARED_NAME, false);
            Object tile = labeled(current, "pick_icon");
            Object input = field(current, "name");
            require((int) invoke(tile, "m_5711_") == 36 && (int) invoke(tile, "m_93694_") == 36, "36 square");
            checkEqual(22, field(input, "boxHeight"), "full height name field");
            checkEqual((int) invoke(tile, "m_252907_") + 36,
                    (int) field(input, "top") + (int) field(input, "boxHeight"), "label and input span");
            return current;
        });
        previewScreenshot("waystone-editor", editor, 36);
        on(client, () -> { click(editor, labeled(editor, "save")); return null; });
        await("nearby rename on server", server, () -> SHARED_NAME.equals(serverName(from)));
        await("server closed the edited menu", client, () -> activeScreen() == null);
        Object reopened = openBrowser(from, SHARED_NAME, "renamed");
        on(client, () -> {
            rowMenu(reopened, SHARED_NAME);
            click(reopened, labeled(reopened, "edit"));
            Object current = activeScreen();
            checkEqual(SHARED_NAME, invoke(field(current, "name"), "m_94155_"), "reopened shared name");
            click(current, labeled(current, "cancel"));
            require(activeScreen() == reopened, "restore browser");
            return null;
        });
        record("list_edit", "cancel forget, row menu, 36x36 tile aligned with label and 22-high input, Chinese keyboard, backspace, insertText, server save and reopen: " + SHARED_NAME);
        return reopened;
    }

    private static void pressBinding(Object mapping) throws Exception {
        int key = (int) invoke(field(mapping, "f_90816_"), "m_84873_");
        int scan = (int) invoke(type("org.lwjgl.glfw.GLFW"), "glfwGetKeyScancode", key);
        long handle = (long) invoke(invoke(client, "m_91268_"), "m_85439_");
        Object keyboard = field(client, "f_91068_");
        Method dispatch = type(MC + "client.KeyboardHandler").getDeclaredMethod("m_90893_",
                long.class, int.class, int.class, int.class, int.class);
        dispatch.setAccessible(true);
        dispatch.invoke(keyboard, handle, key, scan, 1, 0);
        dispatch.invoke(keyboard, handle, key, scan, 0, 0);
    }

    private static void testInventoryReturn() throws Exception {
        UUID id = on(server, () -> {
            command("gamemode survival @a");
            moveByStone(33);
            Object near = invoke(type(WS + "core.PlayerWaystoneManager"), "getInventoryButtonWaystone", serverPlayer);
            require(near != null, "inventoryButton = NEAREST in the isolated waystones-common.toml");
            checkEqual("Pine Ridge", invoke(near, "getName"), "nearest waystone on server");
            return (UUID) invoke(near, "getWaystoneUid");
        });
        await("survival player within range of Pine Ridge", client, () -> !(boolean) invoke(player, "m_7500_")
                && Math.abs((double) invoke(player, "m_20185_") - 33.5) < 1);
        for (String action : List.of("cancel", "confirm")) {
            on(client, () -> {
                require(activeScreen() == null, "free player input before opening inventory");
                Object mode = invoke(invoke(type(WS + "config.WaystonesConfig"), "getActive"), "getInventoryButtonMode");
                require((boolean) invoke(mode, "isReturnToNearest"), "client NEAREST mode");
                pressBinding(field(field(client, "f_91066_"), "f_92092_"));
                return null;
            });
            await("visible Waystones inventory button", client, () -> {
                if (!type(MC + "client.gui.screens.inventory.InventoryScreen").isInstance(activeScreen())) return false;
                Object warp = field(type(WS + "client.InventoryButtonGuiHandler"), "warpButton");
                return warp != null && children(activeScreen()).contains(warp) && (boolean) field(warp, "f_93624_")
                        && (int) invoke(warp, "m_252754_") > 0 && (int) invoke(warp, "m_252907_") > 0;
            });
            if (action.equals("cancel")) screenshot("inventory-button");
            Object dialog = on(client, () -> {
                click(activeScreen(), field(type(WS + "client.InventoryButtonGuiHandler"), "warpButton"));
                Object current = activeScreen();
                checkEqual("MapTravelScreen", current.getClass().getSimpleName(), "replaced inventory dialog");
                require((boolean) field(current, "inventoryReturn"), "inventory return path");
                checkEqual(id, invoke(field(current, "destination"), "getWaystoneUid"), "client and server nearest target");
                checkEqual("Pine Ridge", invoke(field(current, "destinationName"), "getString"), "inventory destination");
                require((boolean) field(confirmButton(current), "f_93623_"), "enabled inventory confirmation");
                String quote = (String) invoke(message(current, "map.waystones_better_ui.quote"), "getString");
                require(!quote.contains("waystones_better_ui."), "localized inventory quote");
                record("inventory_" + action, "native inventory button, NEAREST -> Pine Ridge / " + quote);
                return current;
            });
            if (action.equals("cancel")) previewScreenshot("inventory-confirmation", dialog, 34);
            on(client, () -> {
                click(dialog, action.equals("cancel") ? labeled(dialog, "cancel") : confirmButton(dialog));
                require(activeScreen() == null, "inventory dialog closed");
                return null;
            });
            int expectedX = action.equals("cancel") ? 33 : 26;
            await("inventory " + action + " on server", server, () -> arrival(serverPlayer, expectedX, "inventory_server_" + action));
            await("inventory " + action + " on client", client, () -> arrival(player, expectedX, "inventory_client_" + action));
        }
    }

    private static void restrictRenameToOwner() throws Exception {
        Object restrictions = field(invoke(type(WS + "config.WaystonesConfig"), "getActive"), "restrictions");
        restrictions.getClass().getField("restrictRenameToOwner").setBoolean(restrictions, true);
    }

    private static Object restrictedEditor(Object list, String row, boolean personal) throws Exception {
        Object editor = on(client, () -> {
            require(activeScreen() == list, "return to waystone list before editing");
            rowMenu(list, row);
            click(list, labeled(list, "edit"));
            Object current = activeScreen();
            checkEqual("WaystoneEditor", current.getClass().getSimpleName(), "restricted editor");
            return current;
        });
        await("server permission for " + row, client, () -> activeScreen() == editor && field(editor, "permissionRequest") == null);
        checkEqual(personal, on(client, () -> field(editor, "personalAlias")), "resolved ownership mode");
        return editor;
    }

    private static void testRestrictedRename() throws Exception {
        String original = "Pine Ridge";
        String alias = "林间驿站";
        String renamed = "松岭营地";
        UUID id = on(server, () -> {
            restrictRenameToOwner();
            moveByStone(26);
            Object stone = serverStone(26);
            invoke(stone, "setOwnerUid", UUID.randomUUID());
            require(!(boolean) invoke(stone, "isOwner", serverPlayer), "survival visitor at another player's waystone");
            return (UUID) invoke(stone, "getWaystoneUid");
        });
        on(client, () -> { restrictRenameToOwner(); return null; });
        await("survival visitor by Pine Ridge", client, () -> !(boolean) invoke(player, "m_7500_")
                && Math.abs((double) invoke(player, "m_20185_") - 26.5) < 0.5
                && Math.abs((double) invoke(player, "m_20189_") - 10.2) < 0.5);
        Object list = openBrowser(26, original, "restricted");
        Object visitor = restrictedEditor(list, original, true);
        on(client, () -> {
            changeName(visitor, original, alias, true);
            click(visitor, labeled(visitor, "save"));
            return null;
        });
        await("visitor alias in list", client, () -> activeScreen() == list && visibleDestinations(list).contains(alias));
        Object reopened = restrictedEditor(list, alias, true);
        on(client, () -> {
            checkEqual(alias, invoke(field(reopened, "name"), "m_94155_"), "reopened visitor alias");
            click(reopened, labeled(reopened, "cancel"));
            return null;
        });
        on(server, () -> {
            checkEqual(original, serverName(26), "visitor alias preserved the public name");
            Object stone = serverStone(26);
            invoke(stone, "setOwnerUid", invoke(serverPlayer, "m_20148_"));
            require((boolean) invoke(stone, "isOwner", serverPlayer), "survival player now owns Pine Ridge");
            return null;
        });
        record("restricted_visitor", "saved and reopened local " + alias + ", server kept " + original);
        Object owner = restrictedEditor(list, alias, false);
        on(client, () -> {
            changeName(owner, original, renamed, false);
            click(owner, labeled(owner, "save"));
            Object pending = invoke(type(SCREEN), "waystoneName", field(owner, "stone"));
            checkEqual(alias, invoke(pending, "getString"), "alias retained until server synchronization");
            return null;
        });
        await("owner rename on server", server, () -> renamed.equals(serverName(26)));
        long confirmed = System.nanoTime();
        await("owner rename replaces alias", client, () -> {
            long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - confirmed);
            require(elapsed <= 2000, "stale visitor alias two seconds after server rename");
            Object manager = invoke(type(WS + "core.WaystoneManager"), "get", (Object) null);
            Object stone = ((java.util.Optional<?>) invoke(manager, "getWaystoneById", id)).orElseThrow();
            if (!renamed.equals(invoke(stone, "getName"))) return false;
            if (!renamed.equals(invoke(invoke(type(SCREEN), "waystoneName", stone), "getString"))) return false;
            record("restricted_owner", "server and display " + renamed + ", alias cleared within " + elapsed + " ms of observing server save");
            return true;
        });
        await("owner rename closed the server menu", client, () -> activeScreen() == null);
    }

    private static Object openMap() throws Exception {
        on(client, () -> {
            require(activeScreen() == null, "free player input before map key");
            Object mapping = field(type("dev.diorama.DioramaClient"), "OPEN_MAP");
            String bound = (String) invoke(mapping, "m_90865_");
            checkEqual("key.keyboard.m", bound, "default fullscreen key in the new profile");
            pressBinding(mapping);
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
        return labeled(screen, suffix, 0);
    }

    private static Object labeled(Object screen, String suffix, int index) throws Exception {
        int occurrence = 0;
        for (Object widget : children(screen)) {
            if (!type(MC + "client.gui.components.Button").isInstance(widget)) continue;
            Object contents = invoke(invoke(widget, "m_6035_"), "m_214077_");
            if (!type(MC + "network.chat.contents.TranslatableContents").isInstance(contents)) continue;
            if (!("gui.waystones_better_ui." + suffix).equals(invoke(contents, "m_237508_"))) continue;
            if (occurrence == index) return widget;
            occurrence++;
        }
        throw new AssertionError("Missing button " + suffix + " at index " + index);
    }

    private static Object rightClickStone(Object map, UUID id) throws Exception {
        Object pin=targetPin(map,id);
        double x=(float)invoke(pin,"x"), y=(float)invoke(pin,"headY");
        invoke(map,"m_6375_",x,y,1); invoke(map,"m_6348_",x,y,1);
        Object editor=activeScreen(); require(editor.getClass().getSimpleName().equals("WaystoneEditor"), "map right-click editor");
        return editor;
    }

    private static void testIconNavigation(Object editor, String draftIcon) throws Exception {
        Object picker = on(client, () -> {
            click(editor, labeled(editor, "pick_icon"));
            return activeScreen();
        });
        List<?> defaults = on(client, () -> List.copyOf((List<?>) field(picker, "matches")));
        on(client, () -> {
            Object window = invoke(client, "m_91268_");
            invoke(picker, "m_6574_", client, 160, 120);
            checkEqual(0.5f, invoke(picker, "contentScale"), "small logical screen");
            Object reset = labeled(picker, "icon_default");
            require((int) invoke(reset, "m_5711_") > 0, "reset button has positive width");
            click(picker, reset);
            require(field(picker, "selected") == null, "scaled reset button click");
            int index = defaults.stream().map(Object::toString).toList().indexOf(draftIcon);
            click(picker, ((List<?>) field(picker, "cells")).get(index));
            invoke(picker, "m_6574_", client, invoke(window, "m_85445_"), invoke(window, "m_85446_"));
            checkEqual(draftIcon, field(picker, "selected").toString(), "reopened picker draft");
            record("small_gui", "160x120 resize, 0.5 scale, clicked Reset and restored resource-pack icon, resized back");
            enterText(picker, field(picker, "search"), "minecraft:textures/item/");
            List<?> matches = (List<?>) field(picker, "matches");
            List<?> cells = (List<?>) field(picker, "cells");
            int columns = (int) field(picker, "columns");
            int rows = (int) field(picker, "rows");
            require(matches.size() > 2 * columns * rows, "multiple pages of built-in item textures");
            checkEqual(columns * rows, cells.size(), "visible cells bounded to viewport");
            invoke(picker, "m_7933_", 264, 0, 0);
            checkEqual(cells.get(0), invoke(picker, "m_7222_"), "Down enters the icon grid");
            invoke(picker, "m_7933_", 269, 0, 0);
            checkEqual(cells.get(cells.size() - 1), invoke(picker, "m_7222_"), "End reveals last item");
            invoke(picker, "m_7933_", 32, 0, 0);
            checkEqual(matches.get(matches.size() - 1), field(picker, "selected"), "Space selects last icon");
            invoke(picker, "m_7933_", 268, 0, 0);
            checkEqual(0, field(picker, "offset"), "Home scrolls to first row");
            invoke(picker, "m_7933_", 265, 0, 0);
            checkEqual(field(picker, "search"), invoke(picker, "m_7222_"), "Up returns to search");
            record("grid_keyboard", "search -> Down -> End -> Space selects last texture -> Home -> Up returns to search");
            double x = (int) invoke(cells.get(0), "m_252754_") + 4.0;
            double y = (int) invoke(cells.get(0), "m_252907_") + 4.0;
            require((boolean) invoke(picker, "m_6050_", x, y, -1.0), "wheel handled on grid");
            checkEqual(1, field(picker, "offset"), "wheel advanced one row");
            click(picker, cells.get(0));
            checkEqual(matches.get(columns), field(picker, "selected"), "first visible icon after scrolling");
            invoke(picker, "m_6050_", x, y, -1.0);
            require(invoke(picker, "m_7222_") == null, "removed icon lost keyboard focus");
            invoke(picker, "m_6050_", x, y, 1.0);
            record("icon_grid", matches.size() + " item textures, " + columns + " x " + rows + " cells, wheel advanced one row");
            return null;
        });
        previewScreenshot("icon-grid", picker, 28);
        on(client, () -> {
            List<?> matches = (List<?>) field(picker, "matches");
            List<?> cells = (List<?>) field(picker, "cells");
            Object last = cells.get(cells.size() - 1);
            double track = (int) field(picker, "x") + (int) field(picker, "w") - 13.0;
            double top = (int) invoke(cells.get(0), "m_252907_") + 1.0;
            double bottom = (int) invoke(last, "m_252907_") + (int) invoke(last, "m_93694_") - 1.0;
            require((boolean) invoke(picker, "m_6375_", track, top, 0), "scrollbar press");
            require((boolean) invoke(picker, "m_7979_", track, bottom, 0, 0.0, bottom - top), "scrollbar drag");
            invoke(picker, "m_6348_", track, bottom, 0);
            click(picker, cells.get(cells.size() - 1));
            checkEqual(matches.get(matches.size() - 1), field(picker, "selected"), "last texture at bottom of grid");
            click(picker, labeled(picker, "clear_search"));
            checkEqual(defaults, field(picker, "matches"), "clear search restored default icons");
            checkEqual(0, field(picker, "offset"), "clear search reset scroll");
            typeInFocusedField(picker, field(picker, "search"), "probe:no_such_icon_031");
            require(((List<?>) field(picker, "matches")).isEmpty() && cells.isEmpty(), "empty query has no stale cells");
            return null;
        });
        screenshot("icon-empty");
        on(client, () -> {
            click(picker, labeled(picker, "clear_search"));
            checkEqual("", invoke(field(picker, "search"), "m_94155_"), "empty query cleared");
            checkEqual(defaults, field(picker, "matches"), "default results after empty search");
            require(field(picker, "selected") != null, "search preserves selection");
            click(picker, labeled(picker, "icon_default"));
            require(field(picker, "selected") == null, "reset icon selection");
            click(picker, labeled(picker, "cancel"));
            require(activeScreen() == editor, "cancel returns to editor");
            checkEqual(draftIcon, field(editor, "selected").toString(), "cancel preserved draft icon");
            checkEqual(PERSONAL_NAME, invoke(field(editor, "name"), "m_94155_"), "cancel preserved draft alias");
            return null;
        });
        record("icon_navigation", "drag to last result, clear, zero matches, clear, reset to default, cancel retained editor draft");
    }

    private static String testMapEditor(Object map, UUID id) throws Exception {
        MapView view = on(client, () -> mapView(map));
        boolean ghw = on(client, () -> (boolean) invoke(invoke(type("net.minecraftforge.fml.ModList"), "get"), "isLoaded", "ghwcore"));
        String savedIcon = ghw ? "ghwcore:textures/gui/input_prompts/key_y.png" : "minecraft:textures/item/diamond.png";
        for (String finish : List.of("cancel", "save")) {
            boolean cancel = finish.equals("cancel");
            String expected = cancel ? "probe:textures/waypoint_icons/camp_check.png" : savedIcon;
            String query = cancel ? "camp_check" : (ghw ? "key_Y" : savedIcon);
            Object editor = on(client, () -> {
                Object current = rightClickStone(map, id);
                require(field(current, "selected") == null, "no icon override before save");
                changeName(current, "Pine Ridge", PERSONAL_NAME, true);
                return current;
            });
            if (cancel) screenshot("map-editor");
            Object picker = on(client, () -> {
                click(editor, labeled(editor, "pick_icon"));
                return activeScreen();
            });
            if (cancel) screenshot("icon-picker");
            on(client, () -> {
                enterText(picker, field(picker, "search"), query);
                List<?> matches = (List<?>) field(picker, "matches");
                require(!matches.isEmpty(), "icon search " + query);
                checkEqual(expected, matches.get(0).toString(), "first result for " + query);
                click(picker, ((List<?>) field(picker, "cells")).get(0));
                checkEqual(expected, field(picker, "selected").toString(), "selected preview");
                record(cancel ? "icon_resource_pack" : "icon_search", query + " -> " + expected);
                return null;
            });
            if (!cancel) screenshot("icon-search");
            on(client, () -> {
                click(picker, labeled(picker, "use_icon"));
                require(activeScreen() == editor, "picker returned to editor");
                checkEqual(expected, field(editor, "selected").toString(), "chosen icon");
                checkEqual(PERSONAL_NAME, invoke(field(editor, "name"), "m_94155_"), "picker preserved name");
                return null;
            });
            if (cancel) testIconNavigation(editor, expected);
            on(client, () -> {
                click(editor, labeled(editor, finish));
                require(activeScreen() == map && view.equals(mapView(map)), "same map and zoom");
                return null;
            });
        }
        await("saved icon and alias on map", client, () -> {
            Object point = invoke(targetPin(map, id), "waypoint");
            return PERSONAL_NAME.equals(field(point, "name")) && savedIcon.equals(String.valueOf(invoke(type(PINS), "texture", point)));
        });
        on(client, () -> {
            Object reopened = rightClickStone(map, id);
            checkEqual(PERSONAL_NAME, invoke(field(reopened, "name"), "m_94155_"), "reopened personal name");
            checkEqual(savedIcon, field(reopened, "selected").toString(), "reopened personal icon");
            click(reopened, labeled(reopened, "cancel"));
            require(activeScreen() == map && view.equals(mapView(map)), "reopened editor retained view");
            return null;
        });
        checkEqual("Pine Ridge", on(server, () -> serverName(26)), "alias kept shared name");
        try (var files = Files.list(Path.of("config/waystones_better_ui/icons"))) {
            String json = Files.readString(files.filter(path -> path.toString().endsWith(".json")).findFirst().orElseThrow());
            require(json.contains(id.toString()) && json.contains(savedIcon) && json.contains(PERSONAL_NAME), "saved on disk");
        }
        record("map_editor", "Chinese keyboard, backspace, insertText, cancel, save, reopen, profile and map camera verified. Server Pine Ridge, local " + PERSONAL_NAME);
        return savedIcon;
    }

    private static void checkMapFrame(Object map, String name, Map<UUID, String> textures) throws Exception {
        await("rendered textures for " + name, client, () -> {
            for (var entry : textures.entrySet()) {
                Object pin = targetPin(map, entry.getKey());
                if (pin == null) return false;
                Object icon = invoke(type(PINS), "texture", invoke(pin, "waypoint"));
                if (!entry.getValue().equals(String.valueOf(icon))) return false;
            }
            return true;
        });
        screenshot(name);
        Object settings = on(client, () -> invoke(type("dev.diorama.Settings"), "get"));
        Field radar = settings.getClass().getField("radarOnMap");
        boolean enabled = on(client, () -> radar.getBoolean(settings));
        MapView view = on(client, () -> mapView(map));
        try {
            // Diorama draws foreground entity blips after waypoints. Keep both frames for comparison.
            if (enabled) {
                on(client, () -> { radar.setBoolean(settings, false); return null; });
                screenshot(name + "-no-radar");
            }
            on(client, () -> {
                checkEqual(view, mapView(map), "same view for pixel comparison");
                require(((List<?>) field(map, "blips")).isEmpty(), "clear foreground entity layer for sampling");
                var pins = new ArrayList<>();
                for (UUID id : textures.keySet()) pins.add(targetPin(map, id));
                MapPinChecks.verifyRenderedIcons(pins, name, enabled);
                return null;
            });
        } finally {
            on(client, () -> { radar.setBoolean(settings, enabled); return null; });
        }
    }

    private static void testMapTravel() throws Exception {
        Map<UUID, String> textures = on(server, () -> {
            command("gamemode survival @a");
            command("gamerule doMobSpawning false");
            command("gamerule naturalRegeneration false");
            command("difficulty normal");
            // Keep the player arrow below the whole stroke even at 2x GUI scale, within reach of the origin.
            invoke(serverPlayer, "m_8999_", invoke(server, "m_129783_"), 0.5, 64.0, 12.4, 180f, 12f);
            // Add the other materials after the list tests so their route fixtures stay small.
            command("forceload add -40 4 -6 12");
            command("fill -40 64 4 -6 75 12 minecraft:air");
            command("fill -40 63 4 -6 63 12 minecraft:smooth_stone");
            stone(-36, "sandyWaystone", "Dunes", true);
            stone(-24, "deepslateWaystone", "Depths", true);
            stone(-12, "endStoneWaystone", "End", true);
            invoke(type(WS + "core.WaystoneSyncManager"), "sendActivatedWaystones", serverPlayer);
            var materials = Map.of(-36, "sandy_waystone", -24, "deepslate_waystone", -12, "end_stone_waystone",
                    0, "waystone", 12, "mossy_waystone", 26, "blackstone_waystone");
            var expected = new java.util.LinkedHashMap<UUID, String>();
            for (var entry : materials.entrySet()) {
                UUID id = (UUID) invoke(serverStone(entry.getKey()), "getWaystoneUid");
                expected.put(id, "waystones_better_ui:textures/waypoint_icons/" + entry.getValue() + ".png");
            }
            checkEqual(materials.size(), expected.size(), "distinct waystone IDs");
            return expected;
        });
        UUID target = on(server, () -> (UUID) invoke(serverStone(26), "getWaystoneUid"));
        await("client stands at the origin", client, () -> Math.abs((double) invoke(player, "m_20185_") - 0.5) < 1
                && Math.abs((double) invoke(player, "m_20189_") - 12.4) < 0.1);
        awaitMaterialIcons(textures);
        await("known minimap pin before first fullscreen map", client, () -> {
            var minimap = (Map<?, ?>) field(type(PINS), "TEXTURES");
            for (Object point : minimap.keySet()) if (target.equals(field(point, "id"))) return true;
            return false;
        });
        screenshot("hud-before-map"); record("minimap_before_map",target);
        Object map = openMap();
        checkMapFrame(map, "map-pins", textures);
        Object color = on(client, () -> {
            Object pin = targetPin(map, target);
            Object point = invoke(pin, "waypoint");
            checkEqual("Pine Ridge", field(point, "name"), "initial map label");
            MapPinChecks.verify(pin);
            return field(point, "color");
        });
        String savedIcon = testMapEditor(map, target);
        checkMapFrame(map, "map-customized", Map.of(target, savedIcon));
        MapView beforeDrag = on(client, () -> mapView(map));
        pointAtPin(map, target, true);
        await("drag panned without opening travel", client, () -> activeScreen() == map && !mapView(map).equals(beforeDrag));
        MapView panned = on(client, () -> mapView(map));
        pointAtPin(map, target, false);
        Object first = dialog(map);
        await("first server quote", client, () -> message(first, "map.waystones_better_ui.quote") != null);
        previewScreenshot("map-confirmation", first, 34);
        on(client, () -> invoke(first, "m_7933_", 256, 0, 0));
        await("cancel restores panned map", client, () -> activeScreen() == map && panned.equals(mapView(map)));
        record("map_cancel_preserved_view", panned);
        require(on(server, () -> Math.abs((double) invoke(serverPlayer, "m_20185_") - 0.5) < 1), "cancel kept origin");
        pointAtPin(map, target, false);
        Object second = dialog(map);
        await("enabled confirm after quote", client, () -> message(second, "map.waystones_better_ui.quote") != null
                && Boolean.TRUE.equals(field(confirmButton(second), "f_93623_")));
        on(client, () -> {
            checkEqual("WaystonePanel", second.getClass().getSuperclass().getSimpleName(), "shared dialog style");
            Object title = invoke(second, "m_96636_");
            checkEqual("gui.waystones_better_ui.confirm_travel", invoke(invoke(title, "m_214077_"), "m_237508_"), "confirmation title");
            require(!invoke(title, "getString").toString().contains("waystones_better_ui."), "localized dialog title");
            checkEqual(PERSONAL_NAME, invoke(field(second, "destinationName"), "getString"), "selected name");
            Object stone = field(second, "destination");
            checkEqual(target, invoke(stone, "getWaystoneUid"), "selected destination");
            checkEqual(savedIcon, invoke(type("io.github.perarisu.waystonesbetterui.client.WaystoneIcons"), "resolve", stone).toString(), "selected icon");
            String location = (String) invoke(field(second, "location"), "getString");
            require(location.contains("26, ") && location.endsWith(", 8") && !location.contains("waystones_better_ui."), "dimension and position: " + location);
            record("map_confirmation", invoke(title, "getString") + " / " + PERSONAL_NAME + " / " + location + " / " + savedIcon);
            String quote = (String) invoke(message(second, "map.waystones_better_ui.quote"), "getString");
            require(quote.contains(SHARED_NAME) && !quote.contains("waystones_better_ui."), "localized source and cost: " + quote);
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
        await("reopened map pins", client, () -> targetPin(secondMap, target) != null);
        on(client, () -> {
            Object point = invoke(targetPin(secondMap, target), "waypoint");
            checkEqual(color, field(point, "color"), "stable outline color across map sessions");
            checkEqual(PERSONAL_NAME, field(point, "name"), "reopened map alias");
            record("map_reopened_color", String.format("#%08X", color));
            return null;
        });
        pointAtPin(secondMap, target, false);
        Object rejected = dialog(secondMap);
        await("server denied inventory cooldown", client, () -> message(rejected, "map.waystones_better_ui.cooldown") != null);
        screenshot("map-cooldown");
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
        Vitals first = observeRest("rest_after_hit", start, 108, 115, start.health + 1);
        Vitals next = observeRest("rest_regeneration_ii", first, 23, 27, first.health + 1);
        await("client regeneration II", client, () -> regeneration(player) == 1);
        on(server, () -> {
            checkEqual(1, regeneration(serverPlayer), "server regeneration II");
            command("effect give @a minecraft:regeneration 6 2 true");
            return null;
        });
        Thread.sleep(1400);
        on(server, () -> {
            checkEqual(2, regeneration(serverPlayer), "preserve stronger regeneration");
            command("effect clear @a minecraft:regeneration");
            moveByStone(6);
            Object food = invoke(serverPlayer, "m_36324_");
            invoke(food, "m_38705_", 12);
            invoke(food, "m_38717_", 0F);
            invoke(food, "m_150378_", 0F);
            return null;
        });
        Vitals overlap = on(server, () -> vitals());
        await("saturation I after five seconds", server, () -> {
            Object food = invoke(serverPlayer, "m_36324_");
            int points = (int) invoke(food, "m_38702_");
            if (points == 12) return false;
            long elapsed = vitals().tick - overlap.tick;
            require(elapsed >= 97 && elapsed <= 107, "saturation tick " + elapsed);
            checkEqual(13, points, "one food point in two overlapping zones");
            checkEqual(2F, invoke(food, "m_38722_"), "vanilla saturation");
            record("rest_saturation", elapsed + " ticks, 12 -> 13 food, 0 -> 2 saturation, two anchors");
            return true;
        });
        on(server, () -> { moveByStone(37); return null; });
        Thread.sleep(3500);
        Vitals outside = on(server, () -> {
            checkEqual(-1, regeneration(serverPlayer), "regeneration expires after leaving");
            return vitals();
        });
        observeRest("rest_stopped_outside", outside, 40, 47, outside.health);
        on(server, () -> {
            command("fill -10 63 -2 10 63 22 minecraft:grass_block");
            command("setblock 0 71 19 minecraft:stone");
            command("gamemode creative @a");
            invoke(serverPlayer, "m_8999_", invoke(server, "m_129783_"), 0.5, 72.0, 19.0, 180f, 37f);
            return null;
        });
        await("rest circle synchronized", client, () -> {
            Object rings = field(type("io.github.perarisu.waystonesbetterui.client.RestParticles"), "rings");
            return rings != null && (double) invoke(rings, "radius") == 8.0
                    && ((List<?>) invoke(rings, "centers")).equals(List.of(pos(0)));
        });
        Thread.sleep(1800);
        screenshot("rest-ring");
        record("rest_effects", "regeneration II on both sides, stronger effect preserved, expires outside, radius 8");
    }

    private static int regeneration(Object target) throws Exception {
        Object effect = invoke(target, "m_21124_", field(type(MC + "world.effect.MobEffects"), "f_19605_"));
        return effect == null ? -1 : (int) invoke(effect, "m_19564_");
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
        typeInFocusedField(screen, box, query);
    }

    private static void typeInFocusedField(Object screen, Object box, String query) throws Exception {
        require((boolean) invoke(box, "m_93696_"), "typed search field is focused");
        for (char c : query.toCharArray()) invoke(screen, "m_5534_", c, 0);
        checkEqual(query, invoke(box, "m_94155_"), "typed search value");
    }

    private static void click(Object screen, Object widget) throws Exception {
        boolean scaled = screen.getClass().getName().equals(SCREEN) || screen.getClass().getSuperclass().getSimpleName().equals("WaystonePanel");
        double scale = scaled ? (float) invoke(screen, "contentScale") : 1.0;
        double x = ((int) invoke(widget, "m_252754_") + (int) invoke(widget, "m_5711_") / 2.0) * scale;
        double y = ((int) invoke(widget, "m_252907_") + (int) invoke(widget, "m_93694_") / 2.0) * scale;
        require(Boolean.TRUE.equals(invoke(screen, "m_6375_", x, y, 0)), "widget handled a left-click at " + x + "," + y);
        invoke(screen, "m_6348_", x, y, 0);
    }

    private static void screenshot(String name) throws Exception {
        screenshot(name, null);
    }

    private static void screenshot(String name, Object hoverTarget) throws Exception {
        // Starter items can trigger recipe and advancement notifications several ticks after joining.
        if (name.equals("waystone-list") && on(client, () -> (boolean) invoke(
                invoke(type("net.minecraftforge.fml.ModList"), "get"), "isLoaded", "advancementplaques"))) {
            Thread.sleep(4000);
        }
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(32);
        while (on(client, () -> {
            Object toasts = invoke(client, "m_91300_");
            if (toasts.getClass().getName().equals("com.anthonyhilyard.advancementplaques.ui.ToastComponentWrapper")) {
                if (!((Collection<?>) field(toasts, "advancementToastsQueue")).isEmpty()) return true;
                for (Object plaque : (Object[]) field(toasts, "plaques")) if (plaque != null) return true;
                toasts = field(toasts, "wrapped");
            }
            return !((Collection<?>) field(toasts, "f_94915_")).isEmpty()
                || !((Collection<?>) field(toasts, "f_94916_")).isEmpty();
        }) && System.nanoTime() < limit) Thread.sleep(250);
        on(client, () -> {
            if (activeScreen() != null) {
                Object window = invoke(client, "m_91268_");
                double x = 1.0, y = 1.0;
                if (hoverTarget != null) {
                    double scale = (float) invoke(activeScreen(), "contentScale");
                    // MouseHandler expects GLFW window coordinates, not scaled GUI or framebuffer pixels.
                    x = ((int) invoke(hoverTarget, "m_252754_") + (int) invoke(hoverTarget, "m_5711_") / 2.0)
                            * scale * (int) invoke(window, "m_85443_") / (int) invoke(window, "m_85445_");
                    y = ((int) invoke(hoverTarget, "m_252907_") + (int) invoke(hoverTarget, "m_93694_") / 2.0)
                            * scale * (int) invoke(window, "m_85444_") / (int) invoke(window, "m_85446_");
                }
                Method move = type(MC + "client.MouseHandler").getDeclaredMethod("m_91561_", long.class, double.class, double.class);
                move.setAccessible(true);
                move.invoke(field(client, "f_91067_"), invoke(window, "m_85439_"), x, y);
            }
            return null;
        });
        Thread.sleep(name.equals("waystone-tooltip") ? 850 : 450);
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
