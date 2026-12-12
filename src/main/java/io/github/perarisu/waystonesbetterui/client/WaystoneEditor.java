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
    private OreTextField name;
    private Button save;
    private Component location;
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
        panel(320, ordinary ? 160 : 136);
        Button tile = icon(12, 36, 36, label("pick_icon"), this::preview, () -> false, () ->
                ForgeHooksClient.pushGuiLayer(minecraft, new WaystoneIconPicker(stone, selected, id -> selected = id)));
        tile.setTooltip(Tooltip.create(label("pick_icon")));
        name = addRenderableWidget(new OreTextField(font, x + 56, y + 50, w - 68, OreUiPaint.CONTROL, nameLabel(), false));
        name.setMaxLength(255);
        name.setValue(draftName);
        name.active = tile.active = permissionRequest == null;
        if (name.active) setInitialFocus(name);
        if (ordinary) addVisibilityToggle();
        save = actions(label("save"), this::save);
        location = WaystoneBrowserScreen.location(stone);
        validateName();
        name.setResponder(value -> {
            draftName = value;
            error = null;
            validateName();
        });
    }

    private void validateName() {
        boolean invalid = !personalAlias && draftName.isBlank();
        name.setInvalid(name.active && invalid);
        save.active = name.active && !invalid;
    }

    private void addVisibilityToggle() {
        Checkbox toggle = new Checkbox(x + 12, y + 80, w - 24, 20, label("visible"), visible) {
            @Override public void onPress() {
                super.onPress();
                WaystoneEditor.this.visible = selected();
            }

            @Override public void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                boolean hover = active && minecraft.screen == WaystoneEditor.this
                        && (isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard());
                OreUiPaint.text(g, font, getMessage(), getX(), getY() + 6, width - 36,
                        active ? OreUiPaint.TEXT : OreUiPaint.MUTED, 1);
                OreUiPaint.toggle(g, getX() + width - 28, getY() + 2, selected(), hover, active);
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
        Component caption = nameLabel();
        OreUiPaint.text(g, font, caption, x + 56, y + 36, w - 68, OreUiPaint.TEXT, 1);
        Component feedback = error != null ? error : location;
        int feedbackTop = y + h - OreUiPaint.FOOTER - 20;
        OreUiPaint.text(g, font, feedback, x + 12, feedbackTop, w - 24,
                error != null ? OreUiPaint.WARNING : OreUiPaint.MUTED, 1);
        if (mx < x + 12 || mx >= x + w - 12) return;
        if (font.width(feedback) > w - 24 && my >= feedbackTop && my < feedbackTop + 12) {
            setTooltipForNextRenderPass(font.split(feedback, w - 24));
        } else if (font.width(caption) > w - 68 && mx >= x + 56 && my >= y + 36 && my < y + 48) {
            setTooltipForNextRenderPass(font.split(caption, w - 24));
        }
    }
}
