/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

public final class WaystoneBrowserModel {
   private static final List<String> DIMENSION_ORDER = List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");

   private WaystoneBrowserModel() {
   }

   static List<String> sortedDimensions(Set<String> available, Function<String, String> displayName) {
      return sortedDimensions(available, List.of(), displayName);
   }

   static List<String> sortedDimensions(Set<String> available, List<String> order, Function<String, String> displayName) {
      ArrayList<String> result = new ArrayList<>(available.size());
      HashSet<String> remaining = new HashSet<>(available);

      for (String id : order) {
         if (remaining.remove(id)) {
            result.add(id);
         }
      }

      for (String idx : DIMENSION_ORDER) {
         if (remaining.remove(idx)) {
            result.add(idx);
         }
      }

      remaining.stream().sorted(Comparator.comparing(displayName).thenComparing(Comparator.naturalOrder())).forEachOrdered(result::add);
      return result;
   }

   public static List<WaystoneBrowserModel.Entry> filter(
      List<WaystoneBrowserModel.Entry> entries, Set<UUID> favorites, boolean favoritesOnly, String dimension, String query
   ) {
      String normalized = query.strip().toLowerCase(Locale.ROOT);
      String[] terms = normalized.isEmpty() ? new String[0] : normalized.split("\\s+");
      Map<UUID, WaystoneBrowserModel.Entry> result = new LinkedHashMap<>();

      for (WaystoneBrowserModel.Entry entry : entries) {
         if ((!favoritesOnly || favorites.contains(entry.id())) && (dimension == null || dimension.equals(entry.dimension()))) {
            String text = (entry.name() + " " + entry.dimension() + " " + entry.x() + " " + entry.y() + " " + entry.z()).toLowerCase(Locale.ROOT);
            boolean matches = true;

            for (String term : terms) {
               if (!text.contains(term)) {
                  matches = false;
                  break;
               }
            }

            if (matches) {
               result.putIfAbsent(entry.id(), entry);
            }
         }
      }

      return List.copyOf(result.values());
   }

   public static Map<String, Integer> dimensionCounts(List<WaystoneBrowserModel.Entry> entries) {
      Map<String, Integer> result = new LinkedHashMap<>();

      for (WaystoneBrowserModel.Entry entry : entries) {
         result.merge(entry.dimension(), 1, Integer::sum);
      }

      return result;
   }

   public static int clampOffset(int offset, int size, int visibleRows) {
      return Math.max(0, Math.min(offset, Math.max(0, size - visibleRows)));
   }

   public static List<WaystoneBrowserModel.Entry> ordered(List<WaystoneBrowserModel.Entry> entries, List<UUID> order) {
      Map<UUID, WaystoneBrowserModel.Entry> remaining = new LinkedHashMap<>();

      for (WaystoneBrowserModel.Entry entry : entries) {
         remaining.putIfAbsent(entry.id(), entry);
      }

      List<WaystoneBrowserModel.Entry> result = new ArrayList<>(remaining.size());

      for (UUID id : order) {
         WaystoneBrowserModel.Entry entry = remaining.remove(id);
         if (entry != null) {
            result.add(entry);
         }
      }

      result.addAll(remaining.values());
      return List.copyOf(result);
   }

   public static int indexOf(List<WaystoneBrowserModel.Entry> entries, UUID id) {
      for (int index = 0; index < entries.size(); index++) {
         if (entries.get(index).id().equals(id)) {
            return index;
         }
      }

      return -1;
   }

   public static int revealOffset(int offset, List<WaystoneBrowserModel.Entry> entries, UUID id, int rows) {
      int index = indexOf(entries, id);
      if (index >= 0 && (index < offset || index >= offset + rows)) {
         offset = index - rows / 2;
      }

      return clampOffset(offset, entries.size(), rows);
   }

   public static List<UUID> movedOrder(
      List<UUID> order, List<WaystoneBrowserModel.Entry> entries, List<WaystoneBrowserModel.Entry> visible, UUID id, int direction
   ) {
      int index = indexOf(visible, id);
      int other = index + direction;
      if ((direction == -1 || direction == 1) && index >= 0 && other >= 0 && other < visible.size()) {
         List<UUID> updated = new ArrayList<>(new LinkedHashSet<>(order));
         HashSet<UUID> known = new HashSet<>(updated);

         for (WaystoneBrowserModel.Entry entry : entries) {
            if (known.add(entry.id())) {
               updated.add(entry.id());
            }
         }

         int firstIndex = updated.indexOf(id);
         int otherIndex = updated.indexOf(visible.get(other).id());
         if (firstIndex >= 0 && otherIndex >= 0) {
            Collections.swap(updated, firstIndex, otherIndex);
            return List.copyOf(updated);
         } else {
            return order;
         }
      } else {
         return order;
      }
   }

   public static List<UUID> draggedOrder(List<UUID> order, List<WaystoneBrowserModel.Entry> entries, List<WaystoneBrowserModel.Entry> visible, UUID id, int gap) {
      return insertAtVisibleGap(
         order, entries.stream().map(WaystoneBrowserModel.Entry::id).toList(), visible.stream().map(WaystoneBrowserModel.Entry::id).toList(), id, gap
      );
   }

   static List<String> draggedDimensionOrder(List<String> order, List<String> dimensions, List<String> visible, String id, int gap) {
      return insertAtVisibleGap(order, dimensions, visible, id, gap);
   }

   private static <T> List<T> insertAtVisibleGap(List<T> order, List<T> entries, List<T> visible, T id, int gap) {
      int from = visible.indexOf(id);
      if (from >= 0 && gap >= 0 && gap <= visible.size()) {
         int to = gap > from ? gap - 1 : gap;
         if (from == to) {
            return order;
         } else {
            ArrayList<T> updated = new ArrayList<>(new LinkedHashSet<>(order));
            HashSet<T> known = new HashSet<>(updated);

            for (T entry : entries) {
               if (known.add(entry)) {
                  updated.add(entry);
               }
            }

            ArrayList<Integer> slots = new ArrayList<>();
            HashSet<T> membership = new HashSet<>(visible);

            for (int i = 0; i < updated.size(); i++) {
               if (membership.contains(updated.get(i))) {
                  slots.add(i);
               }
            }

            if (slots.size() != visible.size()) {
               return order;
            } else {
               ArrayList<T> reordered = new ArrayList<>(visible);
               reordered.remove(from);
               reordered.add(to, id);

               for (int ix = 0; ix < slots.size(); ix++) {
                  updated.set(slots.get(ix), reordered.get(ix));
               }

               return List.copyOf(updated);
            }
         }
      } else {
         return order;
      }
   }

   public static record Entry(UUID id, String dimension, String name, int x, int y, int z) {
   }
}
