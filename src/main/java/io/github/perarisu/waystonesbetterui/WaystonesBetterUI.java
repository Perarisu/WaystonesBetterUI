package io.github.perarisu.waystonesbetterui;

import net.minecraftforge.fml.common.Mod;
import io.github.perarisu.waystonesbetterui.rest.RestAtWaystones;
import io.github.perarisu.waystonesbetterui.travel.MapTravelNetwork;

@Mod("waystones_better_ui")
public final class WaystonesBetterUI {
    public WaystonesBetterUI() {
        EditAccessNetwork.register();
        MapTravelNetwork.register();
        RestAtWaystones.register();
    }
}
