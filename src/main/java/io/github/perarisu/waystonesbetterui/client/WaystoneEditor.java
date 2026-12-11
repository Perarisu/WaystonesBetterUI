package io.github.perarisu.waystonesbetterui.client;

import java.util.Objects;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WaystoneEditPermissions;
import net.blay09.mods.waystones.network.message.EditWaystoneMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeHooksClient;

public final class WaystoneEditor extends WaystonePanel {
    private final IWaystone stone;
    private final boolean container;
    private final String originalName;
    private String draftName;
    private boolean visible;
    private ResourceLocation selected;
    private EditBox name;
    private boolean failed;

    WaystoneEditor(IWaystone stone, boolean container) {
        super("edit_stone"); this.stone=stone; this.container=container;
        originalName=stone.getName()==null ? "" : stone.getName(); draftName=originalName;
        visible=stone.isGlobal(); selected=WaystoneIcons.choice(stone);
    }
    public static void open(IWaystone stone) {
        ForgeHooksClient.pushGuiLayer(Minecraft.getInstance(),new WaystoneEditor(stone,false));
    }
    private boolean canEdit() {
        var mc=Minecraft.getInstance();
        return mc.player!=null && mc.level!=null && mc.level.dimension().equals(stone.getDimension())
                && mc.player.distanceToSqr(Vec3.atCenterOf(stone.getPos()))<=64
                && PlayerWaystoneManager.mayEditWaystone(mc.player,mc.level,stone)==WaystoneEditPermissions.ALLOW;
    }
    private Component visibility() { return Component.literal(visible ? "[x] " : "[ ] ").append(label("visible")); }
    @Override protected void init() {
        panel(316,125); int top=32;
        action(w-21,3,17,16,Component.literal("×"),false,this::onClose);
        icon(12,top,20,label("pick_icon"),this::preview,false,() ->
            ForgeHooksClient.pushGuiLayer(minecraft,new WaystoneIconPicker(stone,selected,id -> selected=id)));
        name=new EditBox(font,x+38,y+top+10,w-50,10,label("stone_name"));
        name.setMaxLength(255); name.setValue(draftName); name.setResponder(value -> draftName=value);
        name.setEditable(canEdit()); addRenderableWidget(name);
        var toggle=action(12,64,w-24,18,visibility(),false,() -> { visible=!visible; rebuildWidgets(); });
        toggle.active=canEdit() && PlayerWaystoneManager.mayEditGlobalWaystones(minecraft.player);
        action(w-98,h-24,42,18,label("cancel"),false,this::onClose);
        action(w-51,h-24,42,18,label("save"),true,this::save);
    }
    private ResourceLocation preview() { return selected!=null && WaystoneIcons.catalog().contains(selected) ? selected : WaystoneIcons.material(stone); }
    private void save() {
        boolean rename = canEdit() && (!draftName.equals(originalName) || visible!=stone.isGlobal());
        if (!Objects.equals(selected,WaystoneIcons.choice(stone)) && !WaystoneIcons.save(stone,selected)) { failed=true; return; }
        if (rename) Balm.getNetworking().sendToServer(new EditWaystoneMessage(stone.getWaystoneUid(),draftName,visible));
        onClose();
    }
    @Override public void onClose() {
        if (container && minecraft.player != null) minecraft.player.closeContainer();
        else ForgeHooksClient.popGuiLayer(minecraft);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        background(g); OreUiPaint.text(g,font,label("stone_name"),x+38,y+32,w-50,OreUiPaint.MUTED,0.88f);
        var pos=stone.getPos();
        Component location=WaystoneBrowserScreen.dimensionName(stone.getDimension().location().toString()).copy()
                .append(" · "+pos.getX()+", "+pos.getY()+", "+pos.getZ());
        OreUiPaint.text(g,font,failed ? label("icon_save_failed") : location,x+10,y+h-18,w-114,OreUiPaint.MUTED,.85f);
        super.render(g,mx,my,dt);
    }
}
