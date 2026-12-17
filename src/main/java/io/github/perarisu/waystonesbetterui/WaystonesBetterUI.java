package io.github.perarisu.waystonesbetterui;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import io.github.perarisu.waystonesbetterui.client.RestParticles;
import io.github.perarisu.waystonesbetterui.rest.RestAtWaystones;
import io.github.perarisu.waystonesbetterui.travel.MapTravelNetwork;

@Mod("waystones_better_ui")
public final class WaystonesBetterUI {
    public WaystonesBetterUI() {
        EditAccessNetwork.register();
        MapTravelNetwork.register();
        RestAtWaystones.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> RestParticles::register);
    }
}
