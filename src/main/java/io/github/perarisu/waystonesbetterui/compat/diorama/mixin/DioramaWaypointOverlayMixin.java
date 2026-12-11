package io.github.perarisu.waystonesbetterui.compat.diorama.mixin;

import dev.diorama.render.MapViewport;
import dev.diorama.waypoint.Waypoint;
import dev.diorama.waypoint.WaypointOverlay.Pin;
import io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.diorama.waypoint.WaypointOverlay", remap = false)
abstract class DioramaWaypointOverlayMixin {
    @Inject(method = "layout", at = @At("RETURN"))
    private static void waystonesBetterUi$hideDistantStones(MapViewport.View view, List<Waypoint> points,
            boolean fullscreen, CallbackInfoReturnable<List<Pin>> result) {
        if (fullscreen) return;
        result.getReturnValue().removeIf(pin -> pin.clamped() && pin.waypoint().kind == Waypoint.Kind.WAYSTONE
                && !DioramaWaystonePins.inside(view, pin.waypoint()));
    }

    @Redirect(method = "under", at = @At(value = "INVOKE", target =
            "Ldev/diorama/waypoint/WaypointOverlay$Pin;clamped()Z"))
    private static boolean waystonesBetterUi$hitIconOnly(Pin pin) {
        return pin.clamped() || DioramaWaystonePins.texture(pin.waypoint()) != null;
    }
}
