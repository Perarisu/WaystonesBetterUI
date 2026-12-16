package io.github.perarisu.waystonesbetterui.client;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

final class DimensionNames {
   private static final Map<String, String> CATACLYSM_BIOMES = Map.of(
      "cataclysm_forge_of_aeons", "badlands",
      "cataclysm_abyssal_depths", "deep_ocean",
      "cataclysm_pharaohs_bane", "desert",
      "cataclysm_infernos_maw", "nether_wastes",
      "cataclysm_souls_anvil", "soul_sand_valley",
      "cataclysm_bastion_lost", "the_end",
      "cataclysm_sanctum_fallen", "warm_ocean",
      "cataclysm_eternal_frosthold", "snowy_plains"
   );

   private DimensionNames() {}

   static Optional<String> translationKey(String namespace, String path, Predicate<String> exists) {
      String suffix = namespace + "." + path.replace('/', '.');
      for (String key : List.of(
         "dimension." + suffix,
         "dimension." + suffix + ".name",
         "gui.waystones_better_ui.dimension." + suffix,
         "dimension_type." + suffix,
         "biome." + suffix
      )) {
         if (exists.test(key)) {
            return Optional.of(key);
         }
      }
      if (namespace.equals("cataclysm_dimension")) {
         return Optional.ofNullable(CATACLYSM_BIOMES.get(path))
            .map(biome -> "biome.cataclysm_dimension." + biome)
            .filter(exists);
      }
      return Optional.empty();
   }
}
