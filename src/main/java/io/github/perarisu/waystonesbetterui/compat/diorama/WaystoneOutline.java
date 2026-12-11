package io.github.perarisu.waystonesbetterui.compat.diorama;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waystones_better_ui", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WaystoneOutline {
    private record Shape(ResourceLocation icon, int side) {}

    private static final Map<Shape, Optional<ResourceLocation>> MASKS = new HashMap<>();

    private WaystoneOutline() {}

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            var textures = Minecraft.getInstance().getTextureManager();
            MASKS.values().forEach(mask -> mask.ifPresent(textures::release));
            MASKS.clear();
        });
    }

    public static void draw(GuiGraphics graphics, ResourceLocation icon, int left, int top, int side, int color) {
        var texture = MASKS.computeIfAbsent(new Shape(icon, side), WaystoneOutline::load);
        if (texture.isEmpty()) return;
        RenderSystem.enableBlend();
        graphics.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1f);
        try {
            int extent = side + 2;
            graphics.blit(texture.get(), left - 1, top - 1, 0, 0, extent, extent, extent, extent);
        } finally {
            graphics.setColor(1f, 1f, 1f, 1f);
        }
    }

    private static Optional<ResourceLocation> load(Shape shape) {
        Minecraft client = Minecraft.getInstance();
        try (var input = client.getResourceManager().open(shape.icon());
             var source = NativeImage.read(NativeImage.Format.RGBA, input)) {
            int side = shape.side();
            int extent = side + 2;
            var mask = new NativeImage(extent, extent, true);
            boolean[] occupied = new boolean[side * side];
            for (int row = 0; row < side; row++) {
                int sourceY = (2 * row + 1) * source.getHeight() / (2 * side);
                for (int column = 0; column < side; column++) {
                    int sourceX = (2 * column + 1) * source.getWidth() / (2 * side);
                    if ((source.getPixelRGBA(sourceX, sourceY) >>> 24) < 26) continue;
                    occupied[row * side + column] = true;
                    mask.fillRect(column, row, 3, 3, 0xFFFFFFFF);
                }
            }
            for (int index = 0; index < occupied.length; index++) {
                if (occupied[index]) mask.setPixelRGBA(index % side + 1, index / side + 1, 0);
            }
            return Optional.of(client.getTextureManager().register("waystones_better_ui/outline", new DynamicTexture(mask)));
        } catch (IOException exception) {
            LogUtils.getLogger().warn("Cannot load waystone outline for {}", shape.icon(), exception);
            return Optional.empty();
        }
    }
}
