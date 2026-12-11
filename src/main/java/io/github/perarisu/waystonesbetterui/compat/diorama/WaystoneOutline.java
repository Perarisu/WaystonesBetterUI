package io.github.perarisu.waystonesbetterui.compat.diorama;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import io.github.perarisu.waystonesbetterui.client.WaystoneIcons;
import java.io.IOException;
import java.util.LinkedHashMap;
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
    public static final int PADDING = 2;
    private static final int MIN_ALPHA = 26;
    private record Shape(ResourceLocation icon, int side) {}

    // One atlas per scaled sprite, shared by all waystone colors.
    private static final Map<Shape, Optional<ResourceLocation>> ATLASES = new LinkedHashMap<>(32, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Shape, Optional<ResourceLocation>> eldest) {
            if (size() <= 512) return false;
            eldest.getValue().ifPresent(Minecraft.getInstance().getTextureManager()::release);
            return true;
        }
    };

    private WaystoneOutline() {}

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            var textures = Minecraft.getInstance().getTextureManager();
            ATLASES.values().forEach(atlas -> atlas.ifPresent(textures::release));
            ATLASES.clear();
        });
    }

    public static void draw(GuiGraphics graphics, ResourceLocation icon, int left, int top, int side, int color) {
        var texture = ATLASES.computeIfAbsent(new Shape(icon, side), WaystoneOutline::load);
        if (texture.isEmpty()) {
            WaystoneIcons.draw(graphics, icon, left, top, side);
            return;
        }
        int extent = side + 2 * PADDING;
        int x = left - PADDING;
        int y = top - PADDING;
        RenderSystem.enableBlend();
        graphics.blit(texture.get(), x, y, 0, 0, extent, extent, extent * 2, extent);
        graphics.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1f);
        try {
            graphics.blit(texture.get(), x, y, extent, 0, extent, extent, extent * 2, extent);
        } finally {
            graphics.setColor(1f, 1f, 1f, 1f);
        }
    }

    private static Optional<ResourceLocation> load(Shape shape) {
        Minecraft client = Minecraft.getInstance();
        try (var input = client.getResourceManager().open(shape.icon());
             var source = NativeImage.read(NativeImage.Format.RGBA, input)) {
            int side = shape.side();
            int extent = side + 2 * PADDING;
            var atlas = new NativeImage(extent * 2, extent, true);
            // Sample once at the final GUI size. Both halves then use identical texel boundaries.
            for (int row = 0; row < side; row++) {
                int sourceY = (2 * row + 1) * source.getHeight() / (2 * side);
                for (int column = 0; column < side; column++) {
                    int sourceX = (2 * column + 1) * source.getWidth() / (2 * side);
                    int rgba = source.getPixelRGBA(sourceX, sourceY);
                    atlas.setPixelRGBA(column + PADDING, row + PADDING, rgba);
                    if ((rgba >>> 24) >= MIN_ALPHA) {
                        atlas.fillRect(extent + column, row, 2 * PADDING + 1, 2 * PADDING + 1, 0xFFFFFFFF);
                    }
                }
            }
            // Cut out only the interior. The colored layer covers the first solid pixel and two outside.
            boolean hasInterior = false;
            for (int y = PADDING; y < extent - PADDING; y++) {
                for (int x = PADDING; x < extent - PADDING; x++) {
                    if (interior(atlas, x, y)) {
                        atlas.setPixelRGBA(extent + x, y, 0);
                        hasInterior = true;
                    }
                }
            }
            // A thin custom glyph can consist entirely of edge pixels. Tint its strokes instead of erasing them.
            if (!hasInterior) softenInnerEdge(atlas, extent);
            return Optional.of(client.getTextureManager().register("waystones_better_ui/outline", new DynamicTexture(atlas)));
        } catch (IOException exception) {
            LogUtils.getLogger().warn("Cannot load waystone outline for {}", shape.icon(), exception);
            return Optional.empty();
        }
    }

    private static void softenInnerEdge(NativeImage atlas, int extent) {
        for (int y = PADDING; y < extent - PADDING; y++) {
            for (int x = PADDING; x < extent - PADDING; x++) {
                if ((atlas.getPixelRGBA(x, y) >>> 24) >= MIN_ALPHA) atlas.setPixelRGBA(extent + x, y, 0x40FFFFFF);
            }
        }
    }

    private static boolean interior(NativeImage atlas, int x, int y) {
        for (int row = y - 1; row <= y + 1; row++) {
            for (int column = x - 1; column <= x + 1; column++) {
                if ((atlas.getPixelRGBA(column, row) >>> 24) < MIN_ALPHA) return false;
            }
        }
        return true;
    }
}
