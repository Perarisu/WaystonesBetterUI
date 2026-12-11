package io.github.perarisu.waystonesbetterui.client;

import io.github.perarisu.waystonesbetterui.EditAccessNetwork;
import java.util.Objects;
import java.util.UUID;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WaystoneEditPermissions;
import net.blay09.mods.waystones.core.WaystoneTypes;
import net.blay09.mods.waystones.network.message.EditWaystoneMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeHooksClient;

public final class WaystoneEditor extends WaystonePanel {
    private final IWaystone stone;
    private final boolean container;
    private boolean personalAlias;
    private UUID permissionRequest;
    private int permissionTicks;
    private final String originalName;
    private final boolean originalVisibility;
    private String draftName;
    private boolean visible;
    private ResourceLocation selected;
    private EditBox name;
    private Button save;
    private Component location;
    private int locationWidth;
    private Component error;

    WaystoneEditor(IWaystone stone, boolean container) {
        super("edit_stone");
        this.stone = stone;
        this.container = container;
        personalAlias = !canEdit();
        originalName = Objects.requireNonNullElse(stone.getName(), "");
        originalVisibility = stone.isGlobal();
        draftName = personalAlias ? Objects.requireNonNullElse(WaystoneIcons.alias(stone), originalName) : originalName;
        visible = originalVisibility;
        selected = WaystoneIcons.choice(stone);
    }
    public static void open(IWaystone stone) {
        var mc = Minecraft.getInstance();
        var editor = new WaystoneEditor(stone, false);
        if (!editor.personalAlias && WaystonesConfig.getActive().restrictions.restrictRenameToOwner
                && !mc.player.getAbilities().instabuild) {
            editor.permissionRequest = UUID.randomUUID();
        }
        ForgeHooksClient.pushGuiLayer(mc, editor);
        if (editor.permissionRequest != null && (mc.getConnection() == null || !EditAccessNetwork.request(
                mc.getConnection().getConnection(), editor.permissionRequest, stone.getWaystoneUid()))) {
            receiveAccess(editor.permissionRequest, false);
        }
    }

    public static void receiveAccess(UUID request, boolean allowed) {
        if (!(Minecraft.getInstance().screen instanceof WaystoneEditor editor) || !request.equals(editor.permissionRequest)) return;
        editor.permissionRequest = null;
        editor.personalAlias = !allowed || !editor.canEdit();
        if (editor.personalAlias) editor.draftName = Objects.requireNonNullElse(WaystoneIcons.alias(editor.stone), editor.originalName);
        editor.rebuildWidgets();
    }
    private boolean canEdit() {
        var mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.level.dimension().equals(stone.getDimension())
                && mc.player.distanceToSqr(Vec3.atCenterOf(stone.getPos())) <= 64
                && PlayerWaystoneManager.mayEditWaystone(mc.player, mc.level, stone) == WaystoneEditPermissions.ALLOW;
    }
    private boolean canChangeVisibility() {
        return !personalAlias && WaystoneTypes.WAYSTONE.equals(stone.getWaystoneType()) && canEdit()
                && PlayerWaystoneManager.mayEditGlobalWaystones(minecraft.player);
    }

    private Component nameLabel() {
        if (permissionRequest != null) return label("checking_access");
        return label(personalAlias ? "personal_alias" : "stone_name");
    }

    @Override protected void init() {
        boolean ordinary = WaystoneTypes.WAYSTONE.equals(stone.getWaystoneType());
        panel(328, ordinary ? 136 : 108);
        Button tile = icon(16, 40, 20, label("pick_icon"), this::preview, () -> false, () ->
                ForgeHooksClient.pushGuiLayer(minecraft, new WaystoneIconPicker(stone, selected, id -> selected = id)));
        tile.setTooltip(Tooltip.create(label("pick_icon")));
        name = addRenderableWidget(new OreTextField(font, x + 44, y + 50, w - 60, 10, nameLabel(), false));
        name.setMaxLength(255);
        name.setValue(draftName);
        name.active = tile.active = permissionRequest == null;
        if (name.active) setInitialFocus(name);
        if (ordinary) addVisibilityToggle();
        int captionWidth = Math.max(font.width(label("cancel")), font.width(label("save")));
        int buttonWidth = Math.min(w / 4, Math.max(60, captionWidth + 12));
        int cancelX = w - 16 - buttonWidth * 2;
        action(cancelX, buttonWidth, label("cancel"), false, this::onClose);
        save = action(w - 12 - buttonWidth, buttonWidth, label("save"), true, this::save);
        locationWidth = cancelX - 20;
        location = WaystoneBrowserScreen.location(stone);
        save.active = name.active && (personalAlias || !draftName.isBlank());
        name.setResponder(value -> {
            draftName = value;
            save.active = personalAlias || !value.isBlank();
            error = null;
        });
    }

    private void addVisibilityToggle() {
        Checkbox toggle = new Checkbox(x + 16, y + 72, w - 32, 16, label("visible"), visible) {
            @Override public void onPress() {
                super.onPress();
                WaystoneEditor.this.visible = selected();
            }

            @Override public void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                int left = getX();
                int top = getY() + 1;
                int face = selected() ? OreUiPaint.SELECTED : OreUiPaint.SHADOW;
                g.fill(left, top, left + 14, top + 14, OreUiPaint.BORDER);
                g.fill(left + 1, top + 2, left + 13, top + 13, active ? face : OreUiPaint.SURFACE);
                if (active && isHoveredOrFocused()) g.renderOutline(left - 1, top - 1, 16, 16, OreUiPaint.TEXT);
                if (selected()) {
                    int color = active ? OreUiPaint.INK : OreUiPaint.MUTED;
                    for (int i = 0; i < 8; i++) {
                        int row = top + 8 - Math.abs(2 - i);
                        g.fill(left + 3 + i, row, left + 4 + i, row + 3, color);
                    }
                }
                OreUiPaint.text(g, font, getMessage(), left + 20, top + 3, width - 20,
                        active ? OreUiPaint.TEXT : OreUiPaint.MUTED, 1);
            }
        };
        toggle.active = permissionRequest == null && canChangeVisibility();
        addRenderableWidget(toggle);
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (name.isFocused() && (key == 257 || key == 335)) {
            if (save.active) save();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override boolean panelClicked(double mx, double my, int button) {
        if (button == 1 && name.isMouseOver(mx, my)) {
            name.setValue("");
            setFocused(name);
            return true;
        }
        return super.panelClicked(mx, my, button);
    }

    @Override public void tick() {
        if (permissionRequest != null && ++permissionTicks >= 100) receiveAccess(permissionRequest, false);
        name.tick();
    }

    private ResourceLocation preview() {
        return selected != null && WaystoneIcons.contains(selected) ? selected : WaystoneIcons.material(stone);
    }

    private void save() {
        boolean rename = !personalAlias && !draftName.equals(originalName);
        boolean visibilityChanged = !personalAlias && visible != originalVisibility;
        if (rename || visibilityChanged) {
            if (!canEdit() || (visibilityChanged && !canChangeVisibility())) {
                error = label("edit_permission_changed");
                return;
            }
        }
        String currentAlias = WaystoneIcons.alias(stone);
        String alias = currentAlias;
        if (personalAlias) {
            alias = draftName.isBlank() || draftName.equals(originalName) ? null : draftName;
        }
        if (!Objects.equals(selected, WaystoneIcons.choice(stone)) || !Objects.equals(alias, currentAlias)) {
            if (!WaystoneIcons.save(stone, selected, alias)) {
                error = label("icon_save_failed");
                return;
            }
        }
        if (rename || visibilityChanged) {
            if (rename && currentAlias != null) WaystoneIcons.awaitRename(stone, draftName, currentAlias);
            Balm.getNetworking().sendToServer(new EditWaystoneMessage(stone.getWaystoneUid(), draftName, visible));
        }
        onClose();
    }
    @Override public void onClose() {
        if (container && minecraft.player != null) minecraft.player.closeContainer();
        else ForgeHooksClient.popGuiLayer(minecraft);
    }
    @Override void renderContents(GuiGraphics g, int mx, int my) {
        OreUiPaint.text(g, font, nameLabel(), x + 44, y + 40, w - 60, OreUiPaint.TEXT, 1);
        Component footer = error != null ? error : location;
        OreUiPaint.text(g, font, footer, x + 12, y + actionsY + 6, locationWidth,
                error != null ? OreUiPaint.WARNING : OreUiPaint.MUTED, 1);
        if (font.width(footer) > locationWidth && mx >= x + 12 && mx < x + 12 + locationWidth
                && my >= y + actionsY && my < y + actionsY + 20) {
            setTooltipForNextRenderPass(font.split(footer, w - 24));
        }
    }
}
