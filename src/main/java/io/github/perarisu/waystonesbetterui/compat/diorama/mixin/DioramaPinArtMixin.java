package io.github.perarisu.waystonesbetterui.compat.diorama.mixin;

import dev.diorama.render.Pins;
import dev.diorama.waypoint.Waypoint;
import io.github.perarisu.waystonesbetterui.client.WaystoneIcons;
import io.github.perarisu.waystonesbetterui.compat.diorama.DioramaWaystonePins;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="dev.diorama.render.Pins", remap=false)
abstract class DioramaPinArtMixin {
    @Inject(method="standing(Lnet/minecraft/client/gui/GuiGraphics;Ldev/diorama/waypoint/Waypoint;FFIF)V", at=@At("HEAD"), cancellable=true)
    private static void waystonesBetterUi$standing(GuiGraphics g, Waypoint p, float x,float y,int size,float scale,CallbackInfo ci) {
        if (DioramaWaystonePins.texture(p) != null) {
            waystonesBetterUi$draw(g,p,x,y-Pins.headAbove(p,size)*scale,scale); ci.cancel();
        }
    }
    @Inject(method="edge", at=@At("HEAD"), cancellable=true)
    private static void waystonesBetterUi$edge(GuiGraphics g,Waypoint p,float x,float y,int size,double angle,float scale,CallbackInfo ci) {
        if (DioramaWaystonePins.texture(p) != null) { waystonesBetterUi$draw(g,p,x,y,scale); ci.cancel(); }
    }
    @Unique private static void waystonesBetterUi$draw(GuiGraphics g,Waypoint p,float x,float y,float scale) {
        int side=Math.max(4,Math.round(16*scale));
        WaystoneIcons.draw(g,DioramaWaystonePins.texture(p),Math.round(x-side/2f),Math.round(y-side/2f),side);
    }
}
