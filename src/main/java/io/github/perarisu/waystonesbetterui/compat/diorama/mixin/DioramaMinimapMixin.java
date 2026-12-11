package io.github.perarisu.waystonesbetterui.compat.diorama.mixin;

import dev.diorama.waypoint.Waypoint;
import dev.diorama.waypoint.WaypointStore;
import io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins;
import java.util.List;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="dev.diorama.MinimapHud", remap=false)
abstract class DioramaMinimapMixin {
    @Unique private final DioramaWaystonePins waystonesBetterUi$pins = new DioramaWaystonePins();
    @Redirect(method="draw", at=@At(value="INVOKE", target="Ldev/diorama/waypoint/WaypointStore;shownIn(Ljava/lang/String;)Ljava/util/List;"))
    private List<Waypoint> waystonesBetterUi$known(WaypointStore store, String dimension) {
        return waystonesBetterUi$pins.appendTo(store.shownIn(dimension), dimension);
    }
}
