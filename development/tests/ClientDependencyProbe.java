import java.lang.instrument.Instrumentation;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.Executor;

/** Observes the joined client and its integrated server on their owning threads. */
public final class ClientDependencyProbe {
    private static final Path REQUEST = Path.of("probe.request");
    private static final Path RESULT = Path.of("probe.result");

    public static void premain(String unused, Instrumentation instrumentation) {
        Thread observer = new Thread(() -> observe(instrumentation), "Waystones dependency test");
        observer.setDaemon(true);
        observer.start();
    }

    private static void observe(Instrumentation instrumentation) {
        try {
            while (!Files.exists(REQUEST)) {
                Thread.sleep(200);
            }
            Class<?> minecraft = findLoaded(instrumentation, "net.minecraft.client.Minecraft");
            Class<?> modList = findLoaded(instrumentation, "net.minecraftforge.fml.ModList");
            Object mods = modList.getMethod("get").invoke(null);
            for (String id : new String[]{"waystones_better_ui", "waystones", "balm"}) {
                if (!Boolean.TRUE.equals(modList.getMethod("isLoaded", String.class).invoke(mods, id))) {
                    throw new IllegalStateException("Missing mod " + id);
                }
            }
            Object client = minecraft.getMethod("m_91087_").invoke(null); // Minecraft.getInstance
            ((Executor) client).execute(() -> checkClient(minecraft, client));
        } catch (Exception e) {
            failed(e);
        }
    }

    private static Class<?> findLoaded(Instrumentation instrumentation, String name) throws ClassNotFoundException {
        for (Class<?> type : instrumentation.getAllLoadedClasses()) {
            if (type.getName().equals(name)) {
                return type;
            }
        }
        throw new ClassNotFoundException(name);
    }

    private static void checkClient(Class<?> minecraft, Object client) {
        try {
            Object player = minecraft.getField("f_91074_").get(client);
            Object level = minecraft.getField("f_91073_").get(client);
            Object server = minecraft.getMethod("m_91092_").invoke(client); // getSingleplayerServer
            if (level == null || player == null || server == null) {
                throw new IllegalStateException("The connected client world, player or integrated server is absent");
            }
            UUID uuid = (UUID) player.getClass().getMethod("m_20148_").invoke(player); // getUUID
            ((Executor) server).execute(() -> checkServer(server, uuid, minecraft, client));
        } catch (Exception e) {
            failed(e);
        }
    }

    private static void checkServer(Object server, UUID uuid, Class<?> minecraft, Object client) {
        try {
            Object players = server.getClass().getMethod("m_6846_").invoke(server); // getPlayerList
            Object member = players.getClass().getMethod("m_11259_", UUID.class).invoke(players, uuid);
            if (member == null) {
                throw new IllegalStateException("The integrated server does not contain the client player's UUID");
            }
            Files.writeString(RESULT, "registered mods, client level, matching integrated server player\n");
            ((Executor) client).execute(() -> {
                try {
                    minecraft.getMethod("m_91395_").invoke(client); // Minecraft.stop
                } catch (Exception e) {
                    failed(e);
                }
            });
        } catch (Exception e) {
            failed(e);
        }
    }

    private static void failed(Exception e) {
        e.printStackTrace();
        try {
            Files.writeString(RESULT, "FAILED " + e + "\n");
        } catch (Exception io) {
            io.printStackTrace();
        }
    }
}
