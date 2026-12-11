package io.github.perarisu.waystonesbetterui.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.blay09.mods.waystones.api.IWaystone;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.ForgeHooksClient;

final class WaystoneIconPicker extends WaystonePanel {
    private final IWaystone stone;
    private final Consumer<ResourceLocation> accept;
    private ResourceLocation selected;
    private EditBox search;
    private String query="";
    private int offset,columns,rows;
    private final java.util.List<Button> cells=new java.util.ArrayList<>();
    private List<ResourceLocation> matches=List.of();
    WaystoneIconPicker(IWaystone stone,ResourceLocation selected,Consumer<ResourceLocation> accept) {
        super("pick_icon"); this.stone=stone;this.selected=selected;this.accept=accept;
    }
    @Override protected void init() {
        panel(316,205); cells.clear(); columns=Math.max(1,(w-24)/24); rows=Math.max(1,(h-110)/24);
        search=new EditBox(font,x+12,y+53,w-24,16,label("search_icons"));
        search.setHint(label("search_icons")); search.setValue(query); addRenderableWidget(search);
        search.setResponder(value -> { query=value;offset=0;grid(); });
        grid();
        action(10,h-24,Math.min(100,w/3),18,label("icon_default"),false,() -> {selected=null;grid();});
        action(w-104,h-24,44,18,label("cancel"),false,this::onClose);
        action(w-55,h-24,45,18,label("use_icon"),true,() -> {accept.accept(selected); onClose();});
    }
    private void grid() {
        cells.forEach(this::removeWidget);cells.clear();
        String term=query.strip().toLowerCase(Locale.ROOT);
        matches=WaystoneIcons.catalog().stream().filter(id -> id.toString().contains(term)
                || titleOf(id).getString().toLowerCase(Locale.ROOT).contains(term)).toList();
        offset=Mth.clamp(offset,0,Math.max(0,(matches.size()+columns-1)/columns-rows));
        for(int i=0;i<columns*rows && i+offset*columns<matches.size();i++) {
            var id=matches.get(i+offset*columns);
            var b=icon(12+(i%columns)*24,76+(i/columns)*24,22,titleOf(id),() -> id,id.equals(selected),() -> {selected=id;grid();});
            b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(titleOf(id))); cells.add(b);
        }
    }
    private Component titleOf(ResourceLocation id) {
        String path=id.getPath().substring(WaystoneIcons.DIR.length(),id.getPath().length()-4);
        String key="block."+(id.getNamespace().equals("waystones_better_ui") ? "waystones" : id.getNamespace())+"."+path;
        return net.minecraft.client.resources.language.I18n.exists(key) ? Component.translatable(key) : Component.literal(path);
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta) {
        if (mx>=x+10 && mx<x+w-10 && my>=y+74 && my<y+h-30) { offset-=Integer.signum((int)Math.signum(delta));grid();return true; }
        return super.mouseScrolled(mx,my,delta);
    }
    @Override public void onClose() { ForgeHooksClient.popGuiLayer(minecraft); }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        background(g); var id=selected==null ? WaystoneIcons.material(stone) : selected;
        WaystoneIcons.draw(g,WaystoneIcons.catalog().contains(id) ? id : WaystoneIcons.material(stone),x+12,y+30,16);
        OreUiPaint.text(g,font,titleOf(id),x+36,y+27,w-48,OreUiPaint.TEXT,1);
        OreUiPaint.text(g,font,Component.literal(id.toString()),x+36,y+40,w-48,OreUiPaint.MUTED,.78f);
        if(matches.isEmpty()) OreUiPaint.centered(g,font,label("no_icons"),x+12,y+82,w-24,OreUiPaint.MUTED,1);
        super.render(g,mx,my,dt);
    }
}
