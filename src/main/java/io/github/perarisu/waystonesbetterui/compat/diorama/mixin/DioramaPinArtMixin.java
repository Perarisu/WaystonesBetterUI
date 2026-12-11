package io.github.perarisu.waystonesbetterui.compat.diorama.mixin;

import dev.diorama.Settings;
import dev.diorama.render.Pins;
import dev.diorama.waypoint.Waypoint;
import io.github.perarisu.waystonesbetterui.client.WaystoneIcons;
import io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins;
import io.github.perarisu.waystonesbetterui.compat.diorama.WaystoneOutline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.diorama.render.Pins", remap = false)
abstract class DioramaPinArtMixin {
    @Unique
    private static boolean waystonesBetterUi$largeStone(Waypoint point, int size) {
        return size == Pins.LARGE && DioramaWaystonePins.texture(point) != null;
    }

    @Inject(method = {"headAbove(Ldev/diorama/waypoint/Waypoint;I)F", "reach", "edgeReach"},
            at = @At("HEAD"), cancellable = true)
    private static void waystonesBetterUi$radius(Waypoint point, int size, CallbackInfoReturnable<Float> result) {
        if (!waystonesBetterUi$largeStone(point, size)) return;
        // Diorama multiplies these distances by scale. The outline stays two GUI pixels outside the sprite.
        float scale = Pins.scale(Settings.get().waypointMapSize);
        result.setReturnValue(DioramaWaystonePins.mapExtent(scale) / (2f * scale));
    }

    @Inject(method = "stretch", at = @At("HEAD"), cancellable = true)
    private static void waystonesBetterUi$noInitials(Waypoint point, int size, CallbackInfoReturnable<Integer> result) {
        if (waystonesBetterUi$largeStone(point, size)) result.setReturnValue(0);
    }

    @Inject(method = "standingBox", at = @At("HEAD"), cancellable = true)
    private static void waystonesBetterUi$bounds(Waypoint point, int size, float scale, float centerX, float baseY,
            CallbackInfoReturnable<float[]> result) {
        if (!waystonesBetterUi$largeStone(point, size)) return;
        float radius = DioramaWaystonePins.mapExtent(scale) / 2f;
        result.setReturnValue(new float[]{centerX - radius, baseY - 2 * radius, centerX + radius, baseY});
    }

    @Inject(method = "standing(Lnet/minecraft/client/gui/GuiGraphics;Ldev/diorama/waypoint/Waypoint;FFIF)V",
            at = @At("HEAD"), cancellable = true)
    private static void waystonesBetterUi$standing(GuiGraphics graphics, Waypoint point, float centerX, float baseY,
            int size, float scale, CallbackInfo callback) {
        ResourceLocation icon = DioramaWaystonePins.texture(point);
        if (icon == null) return;
        float centerY = baseY - Pins.headAbove(point, size) * scale;
        waystonesBetterUi$draw(graphics, point, icon, centerX, centerY, size, scale);
        callback.cancel();
    }

    @Inject(method = "edge", at = @At("HEAD"), cancellable = true)
    private static void waystonesBetterUi$edge(GuiGraphics graphics, Waypoint point, float centerX, float centerY,
            int size, double angle, float scale, CallbackInfo callback) {
        ResourceLocation icon = DioramaWaystonePins.texture(point);
        if (icon == null) return;
        waystonesBetterUi$draw(graphics, point, icon, centerX, centerY, size, scale);
        callback.cancel();
    }

    @Unique
    private static void waystonesBetterUi$draw(GuiGraphics graphics, Waypoint point, ResourceLocation icon,
            float centerX, float centerY, int size, float scale) {
        boolean fullscreen = size == Pins.LARGE;
        int side = DioramaWaystonePins.iconSide(fullscreen, scale);
        int left = Math.round(centerX - side / 2f);
        int top = Math.round(centerY - side / 2f);
        if (fullscreen) WaystoneOutline.draw(graphics, icon, left, top, side, point.color);
        else WaystoneIcons.draw(graphics, icon, left, top, side);
    }
}
