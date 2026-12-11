/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import org.slf4j.Logger;

public final class WaystoneFavoriteStore {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final Path file;
   private final Map<String, Set<UUID>> profiles = new HashMap<>();
   private final Map<String, List<UUID>> orders = new HashMap<>();
   private final Map<String, List<String>> dimensionOrders = new HashMap<>();
   private boolean readable = true;

   public WaystoneFavoriteStore(Path file) {
      this.file = file;
      if (Files.exists(file)) {
         try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.get("version").getAsInt() != 1) {
               throw new IOException("Unsupported favorites format");
            }

            for (Entry<String, JsonElement> profile : root.getAsJsonObject("profiles").entrySet()) {
               Set<UUID> ids = new HashSet<>();

               for (JsonElement id : profile.getValue().getAsJsonArray()) {
                  try {
                     ids.add(UUID.fromString(id.getAsString()));
                  } catch (IllegalArgumentException var12) {
                  }
               }

               this.profiles.put(profile.getKey(), ids);
            }

            if (root.has("orders")) {
               for (Entry<String, JsonElement> profile : root.getAsJsonObject("orders").entrySet()) {
                  LinkedHashSet<UUID> ids = new LinkedHashSet<>();

                  for (JsonElement id : profile.getValue().getAsJsonArray()) {
                     try {
                        ids.add(UUID.fromString(id.getAsString()));
                     } catch (IllegalArgumentException var11) {
                     }
                  }

                  this.orders.put(profile.getKey(), List.copyOf(ids));
               }
            }

            if (root.has("dimensionOrders")) {
               for (Entry<String, JsonElement> profile : root.getAsJsonObject("dimensionOrders").entrySet()) {
                  LinkedHashSet<String> ids = new LinkedHashSet<>();

                  for (JsonElement id : profile.getValue().getAsJsonArray()) {
                     if (id.isJsonPrimitive() && id.getAsJsonPrimitive().isString() && !id.getAsString().isBlank()) {
                        ids.add(id.getAsString());
                     }
                  }

                  this.dimensionOrders.put(profile.getKey(), List.copyOf(ids));
               }
            }
         } catch (RuntimeException | IOException var14) {
            this.readable = false;
            LOGGER.warn("Could not read Waystone favorites at {}", file, var14);
         }
      }
   }

   public static String profileKey(String endpoint, UUID player) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((endpoint + "\n" + player).getBytes(StandardCharsets.UTF_8)));
      } catch (NoSuchAlgorithmException var3) {
         throw new IllegalStateException(var3);
      }
   }

   public Set<UUID> favorites(String profile) {
      return Set.copyOf(this.profiles.getOrDefault(profile, Set.of()));
   }

   public List<UUID> order(String profile) {
      return this.orders.getOrDefault(profile, List.of());
   }

   public List<String> dimensionOrder(String profile) {
      return this.dimensionOrders.getOrDefault(profile, List.of());
   }

   public boolean setOrder(String profile, List<UUID> order) {
      return this.saveOrder(this.orders, profile, order, "destination");
   }

   public boolean setDimensionOrder(String profile, List<String> order) {
      return this.saveOrder(this.dimensionOrders, profile, order, "dimension");
   }

   private <T> boolean saveOrder(Map<String, List<T>> orders, String profile, List<T> order, String kind) {
      if (!this.readable) {
         return false;
      } else {
         List<T> previous = orders.getOrDefault(profile, List.of());
         List<T> updated = List.copyOf(new LinkedHashSet<>(order));
         if (previous.equals(updated)) {
            return true;
         } else {
            if (updated.isEmpty()) {
               orders.remove(profile);
            } else {
               orders.put(profile, updated);
            }

            try {
               this.save();
               return true;
            } catch (IOException var8) {
               if (previous.isEmpty()) {
                  orders.remove(profile);
               } else {
                  orders.put(profile, previous);
               }

               LOGGER.warn("Could not save Waystone {} order at {}", new Object[]{kind, this.file, var8});
               return false;
            }
         }
      }
   }

   public boolean setFavorite(String profile, UUID waystone, boolean favorite) {
      if (!this.readable) {
         return false;
      } else {
         Set<UUID> previous = new HashSet<>(this.profiles.getOrDefault(profile, Set.of()));
         Set<UUID> updated = new HashSet<>(previous);
         if (favorite) {
            updated.add(waystone);
         } else {
            updated.remove(waystone);
         }

         if (previous.equals(updated)) {
            return true;
         } else {
            if (updated.isEmpty()) {
               this.profiles.remove(profile);
            } else {
               this.profiles.put(profile, updated);
            }

            try {
               this.save();
               return true;
            } catch (IOException var7) {
               if (previous.isEmpty()) {
                  this.profiles.remove(profile);
               } else {
                  this.profiles.put(profile, previous);
               }

               LOGGER.warn("Could not save Waystone favorites at {}", this.file, var7);
               return false;
            }
         }
      }
   }

   private void save() throws IOException {
      JsonObject root = new JsonObject();
      root.addProperty("version", 1);
      JsonObject data = new JsonObject();
      this.profiles.entrySet().stream().sorted(Entry.comparingByKey()).forEach(entry -> {
         JsonArray ids = new JsonArray();
         entry.getValue().stream().map(UUID::toString).sorted().forEach(ids::add);
         data.add(entry.getKey(), ids);
      });
      root.add("profiles", data);
      JsonObject orderData = new JsonObject();
      this.orders.entrySet().stream().sorted(Entry.comparingByKey()).forEach(entry -> {
         JsonArray ids = new JsonArray();
         entry.getValue().forEach(id -> ids.add(id.toString()));
         orderData.add(entry.getKey(), ids);
      });
      root.add("orders", orderData);
      JsonObject dimensionOrderData = new JsonObject();
      this.dimensionOrders.entrySet().stream().sorted(Entry.comparingByKey()).forEach(entry -> {
         JsonArray ids = new JsonArray();
         entry.getValue().forEach(ids::add);
         dimensionOrderData.add(entry.getKey(), ids);
      });
      root.add("dimensionOrders", dimensionOrderData);
      Files.createDirectories(this.file.toAbsolutePath().getParent());
      Path temporary = Files.createTempFile(this.file.toAbsolutePath().getParent(), "waystone-favorites-", ".tmp");

      try {
         Files.writeString(temporary, new GsonBuilder().setPrettyPrinting().create().toJson(root), StandardCharsets.UTF_8);

         try {
            Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException var10) {
            Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temporary);
      }
   }
}
