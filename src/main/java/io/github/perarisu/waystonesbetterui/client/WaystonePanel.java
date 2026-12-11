package io.github.perarisu.waystonesbetterui.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

abstract class WaystonePanel extends Screen {
    int x, y, w, h;
    WaystonePanel(String title) { super(label(title)); }
    static Component label(String key) { return Component.translatable("gui.waystones_better_ui." + key); }
    void panel(int preferredWidth, int preferredHeight) {
        w = Math.min(width - 8, preferredWidth); h = Math.min(height - 8, preferredHeight);
        x = (width - w) / 2; y = (height - h) / 2;
    }
    Button action(int dx, int dy, int bw, int bh, Component caption, boolean primary, Runnable press) {
        return addRenderableWidget(new Button(x+dx,y+dy,bw,bh,caption,b -> press.run(),narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt) {
                OreUiPaint.button(g,getX(),getY(),width,height,primary && active,isHoveredOrFocused(),false,active);
                OreUiPaint.centered(g,font,getMessage(),getX()+2,getY()+(height-8)/2,width-4,active ? primary ? OreUiPaint.INK : OreUiPaint.TEXT : OreUiPaint.MUTED,1f);
            }
        });
    }
    Button icon(int dx,int dy,int size,Component caption,java.util.function.Supplier<ResourceLocation> texture,boolean selected,Runnable press) {
        return addRenderableWidget(new Button(x+dx,y+dy,size,size,caption,b -> press.run(),narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt) {
                OreUiPaint.button(g,getX(),getY(),width,height,selected,isHoveredOrFocused(),false,true);
                WaystoneIcons.draw(g,texture.get(),getX()+(width-16)/2,getY()+(height-16)/2,16);
                if (isFocused()) g.renderOutline(getX(),getY(),width,height,0xffb4d6ff);
            }
        });
    }
    void background(GuiGraphics g) {
        g.fill(0,0,width,height,0x85000000); OreUiPaint.frame(g,x,y,w,h,0xff363a3c);
        OreUiPaint.centered(g,font,title,x+20,y+7,w-40,OreUiPaint.TEXT,1f);
        g.fill(x+2,y+22,x+w-2,y+23,OreUiPaint.BORDER);
        g.fill(x+2,y+h-30,x+w-2,y+h-29,OreUiPaint.BORDER);
    }
    @Override public boolean isPauseScreen() { return false; }
}
