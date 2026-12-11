package io.github.perarisu.waystonesbetterui.compat.diorama.mixin;

import dev.diorama.MapScreen;
import dev.diorama.waypoint.Waypoint;
import dev.diorama.waypoint.WaypointOverlay;
import io.github.perarisu.waystonesbetterui.client.map.MapTravelClient;
import io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.diorama.MapScreen", remap = false)
abstract class DioramaMapScreenMixin {
    @Unique private final DioramaWaystonePins waystonesBetterUi$pins = new DioramaWaystonePins();

    @ModifyVariable(method = "layoutPins", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private List<Waypoint> waystonesBetterUi$addPins(List<Waypoint> original) {
        return waystonesBetterUi$pins.appendTo(original, ((MapScreen) (Object) this).dimension());
    }

    @Inject(method = "released", at = @At(value = "INVOKE", target =
            "Ldev/diorama/waypoint/WaypointOverlay;under(Ljava/util/List;DD)Ldev/diorama/waypoint/WaypointOverlay$Pin;"),
            cancellable = true)
    private void waystonesBetterUi$clickPin(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        // In 0.13.0 this call is reached only after menus, drawing, dragging and controls consumed their input.
        MapScreen screen = (MapScreen) (Object) this;
        if (button != 0) return;
        WaypointOverlay.Pin hit = WaypointOverlay.under(screen.pins(), x, y);
        if (hit != null && hit.waypoint().kind == Waypoint.Kind.WAYSTONE
                && MapTravelClient.select(hit.waypoint().id, screen)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "openMenu", at = @At("HEAD"), cancellable = true)
    private void waystonesBetterUi$edit(double x, double y, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        MapScreen screen = (MapScreen)(Object)this;
        var hit = WaypointOverlay.under(screen.pins(), x, y);
        if (hit == null || hit.waypoint().kind != Waypoint.Kind.WAYSTONE) return;
        MapTravelClient.targets().stream().filter(s -> s.getWaystoneUid().equals(hit.waypoint().id)).findFirst().ifPresent(s -> {
            io.github.perarisu.waystonesbetterui.client.WaystoneEditor.open(s);
            ci.cancel();
        });
    }
}
