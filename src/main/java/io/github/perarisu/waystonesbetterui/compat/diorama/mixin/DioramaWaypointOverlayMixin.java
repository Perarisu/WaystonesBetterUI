package io.github.perarisu.waystonesbetterui.compat.diorama.mixin;

import dev.diorama.render.MapViewport;
import dev.diorama.render.Pins;
import dev.diorama.waypoint.Waypoint;
import dev.diorama.waypoint.WaypointOverlay.Pin;
import io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.diorama.waypoint.WaypointOverlay", remap = false)
abstract class DioramaWaypointOverlayMixin {
    @Inject(method = "layout", at = @At("RETURN"))
    private static void waystonesBetterUi$hideDistantStones(MapViewport.View view, List<Waypoint> points,
            boolean fullscreen, CallbackInfoReturnable<List<Pin>> result) {
        if (fullscreen) return;
        result.getReturnValue().removeIf(pin -> pin.waypoint().kind == Waypoint.Kind.WAYSTONE
                && !DioramaWaystonePins.inside(view, pin.waypoint()));
    }

    @Redirect(method = "draw", at = @At(value = "INVOKE", ordinal = 1, target =
            "Ldev/diorama/waypoint/WaypointOverlay$Pin;clamped()Z"))
    private static boolean waystonesBetterUi$deferLabels(Pin pin) {
        return pin.clamped() || DioramaWaystonePins.texture(pin.waypoint()) != null;
    }

    @Inject(method = "draw", at = @At("RETURN"))
    private static void waystonesBetterUi$drawLabels(GuiGraphics graphics, MapViewport.View view, List<Pin> pins,
            boolean fullscreen, Pin hovered, CallbackInfo callback) {
        if (fullscreen) DioramaWaystonePins.drawLabels(graphics, view, pins, hovered);
    }

    @Redirect(method = "under", at = @At(value = "INVOKE", target =
            "Ldev/diorama/waypoint/WaypointOverlay$Pin;clamped()Z"))
    private static boolean waystonesBetterUi$hitIconOnly(Pin pin) {
        return pin.clamped() || DioramaWaystonePins.texture(pin.waypoint()) != null;
    }

    @Inject(method = "under", at = @At("RETURN"), cancellable = true)
    private static void waystonesBetterUi$hitCorners(List<Pin> pins, double mouseX, double mouseY,
            CallbackInfoReturnable<Pin> result) {
        Pin hit = result.getReturnValue();
        if (hit != null && DioramaWaystonePins.texture(hit.waypoint()) == null) return;
        Pin nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (Pin pin : pins) {
            if (pin.size() != Pins.LARGE || DioramaWaystonePins.texture(pin.waypoint()) == null) continue;
            int side = DioramaWaystonePins.iconSide(true, pin.scale());
            int left = Math.round(pin.x() - side / 2f);
            int top = Math.round(pin.headY() - side / 2f);
            if (mouseX < left || mouseX >= left + side || mouseY < top || mouseY >= top + side) continue;
            double distance = Math.hypot(mouseX - pin.x(), mouseY - pin.headY());
            if (distance <= best) {
                best = distance;
                nearest = pin;
            }
        }
        if (nearest != null) result.setReturnValue(nearest);
    }
}
