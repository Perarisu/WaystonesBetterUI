/* Waystone browser adapted with permission from Duelcraft 3.1.0 by hanzo. See THIRD_PARTY.md. */
package io.github.perarisu.waystonesbetterui.client;

import java.util.Locale;
import net.blay09.mods.waystones.client.gui.screen.InventoryButtonReturnConfirmScreen;
import net.blay09.mods.waystones.client.gui.screen.SharestoneSelectionScreen;
import net.blay09.mods.waystones.client.gui.screen.WaystoneSelectionScreen;
import net.blay09.mods.waystones.client.gui.screen.WaystoneSelectionScreenBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;

@EventBusSubscriber(
   modid = "waystones_better_ui",
   value = {Dist.CLIENT}
)
public final class WaystoneBrowserClient {
   private static WaystoneFavoriteStore store;

   private WaystoneBrowserClient() {
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void open(Opening event) {
      Screen original = event.getNewScreen();
      if (original instanceof InventoryButtonReturnConfirmScreen && Minecraft.getInstance().player != null) {
         event.setNewScreen(MapTravelScreen.inventoryReturn(Minecraft.getInstance().player));
         return;
      }
      if (original instanceof net.blay09.mods.waystones.client.gui.screen.WaystoneSettingsScreen settings) {
         event.setNewScreen(new WaystoneEditor(settings.getMenu().getWaystone(), true));
         return;
      }
      boolean shared = original instanceof SharestoneSelectionScreen;
      if (original instanceof WaystoneSelectionScreen || shared) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            WaystoneSelectionScreenBase source = (WaystoneSelectionScreenBase)original;
            event.setNewScreen(
               new WaystoneBrowserScreen(
                  source.getMenu(), mc.player.getInventory(), source.getTitle(), shared, favorites(), profile(mc)
               )
            );
         }
      }
   }

   private static WaystoneFavoriteStore favorites() {
      if (store == null) {
         store = new WaystoneFavoriteStore(FMLPaths.CONFIGDIR.get().resolve("waystones_better_ui/waystone-favorites.json"));
      }

      return store;
   }

   @SubscribeEvent
   public static void endTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || mc.player == null) return;
      WaystoneIcons.checkRenames();
      if (mc.player.tickCount % 40 == 0) {
         for (var stone : io.github.perarisu.waystonesbetterui.client.map.MapTravelClient.targets()) WaystoneIcons.material(stone);
         WaystoneIcons.flush();
      }
   }

   static String profile(Minecraft mc) {
      String endpoint;
      if (mc.getSingleplayerServer() != null) {
         endpoint = "world:" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
      } else if (mc.getCurrentServer() != null) {
         endpoint = "server:" + mc.getCurrentServer().ip.strip().toLowerCase(Locale.ROOT);
      } else {
         endpoint = "connection:" + System.identityHashCode(mc.getConnection());
      }

      return WaystoneFavoriteStore.profileKey(endpoint, mc.player.getUUID());
   }
}
