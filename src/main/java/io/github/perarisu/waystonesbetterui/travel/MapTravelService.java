package io.github.perarisu.waystonesbetterui.travel;

import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.config.InventoryButtonMode;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WarpMode;
import net.blay09.mods.waystones.core.WaystoneTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class MapTravelService {
    // Values contain only ids and numbers, so disconnected players are not retained.
    private static final Map<ServerPlayer, Offer> offers = new WeakHashMap<>();
    private record Offer(UUID request, UUID destination, UUID source, int cost, long issuedAt) {}

    private MapTravelService() {}

    static void handle(ServerPlayer player, MapTravelNetwork.Request request) {
        Offer previous = offers.remove(player);
        long now = player.serverLevel().getGameTime();
        if (request.confirm() && (previous == null || !previous.request().equals(request.requestId())
                || !previous.destination().equals(request.destination()) || now - previous.issuedAt() > 600)) {
            block(player, request, text("expired"));
            return;
        }
        var known = WaystonesAPI.getActivatedWaystones(player);
        IWaystone target = known.stream().filter(MapTravelService::ordinaryStone)
                .filter(stone -> request.destination().equals(stone.getWaystoneUid()))
                .findFirst().orElse(null);
        if (target == null || !player.isAlive() || player.isSpectator()) {
            block(player, request, text("unavailable"));
            return;
        }
        // Only an actually reachable, loaded and visible stone can be a physical origin.
        IWaystone source = WaystonesConfig.getActive().restrictions.allowWaystoneToWaystoneTeleport
                ? reachableSource(player, known, target) : null;
        WarpMode mode = source == null ? WarpMode.INVENTORY_BUTTON : WarpMode.WAYSTONE_TO_WAYSTONE;
        if (source == null) {
            InventoryButtonMode inventory = WaystonesConfig.getActive().getInventoryButtonMode();
            IWaystone fixed = inventory.isEnabled() && !inventory.isReturnToAny()
                    ? PlayerWaystoneManager.getInventoryButtonWaystone(player) : null;
            if (!inventory.isEnabled() || (!inventory.isReturnToAny()
                    && (fixed == null || !fixed.getWaystoneUid().equals(request.destination())))) {
                block(player, request, text("source_required"));
                return;
            }
            long left = PlayerWaystoneManager.getInventoryButtonCooldownLeft(player);
            if (left > 0 && !player.getAbilities().instabuild) {
                block(player, request, text("cooldown", (left + 999) / 1000));
                return;
            }
        }
        if (!mode.getAllowTeleportPredicate().test(player, target)
                || !PlayerWaystoneManager.mayTeleportToWaystone(player, target)) {
            block(player, request, text("unavailable"));
            return;
        }
        int cost = player.getAbilities().instabuild ? 0
                : PlayerWaystoneManager.predictExperienceLevelCost(player, target, mode, source);
        if (player.experienceLevel < cost) {
            block(player, request, text("need_xp", cost));
            return;
        }
        Offer current = new Offer(request.requestId(), target.getWaystoneUid(),
                source == null ? null : source.getWaystoneUid(), cost, now);
        if (!request.confirm() || !java.util.Objects.equals(current.source(), previous.source())
                || current.cost() != previous.cost()) {
            offers.put(player, current);
            Component origin = source == null ? text("inventory") : Component.literal(source.getName());
            Component fee = cost == 0 ? Component.translatable("gui.waystones_better_ui.free")
                    : Component.translatable("gui.waystones_better_ui.xp", cost);
            reply(player, request, MapTravelNetwork.State.AVAILABLE, text("quote", origin, fee));
            return;
        }
        // The inventory action in Waystones waives its cooldown for creative players.
        if (mode == WarpMode.INVENTORY_BUTTON && player.getAbilities().instabuild) {
            PlayerWaystoneManager.setInventoryButtonCooldownUntil(player, 0);
        }
        var result = WaystonesAPI.tryTeleportToWaystone(player, target, mode, source);
        result.ifLeft(entities -> reply(player, request, MapTravelNetwork.State.ARRIVED, Component.empty()))
                .ifRight(error -> {
                    String key = error.getTranslationKey();
                    block(player, request, key == null || key.isBlank() ? text("unavailable") : Component.translatable(key));
                });
    }

    static boolean ordinaryStone(IWaystone stone) {
        return stone.isValid() && WaystoneTypes.WAYSTONE.equals(stone.getWaystoneType());
    }

    private static IWaystone reachableSource(ServerPlayer player, Collection<IWaystone> known, IWaystone target) {
        Vec3 eye = player.getEyePosition();
        var level = player.serverLevel();
        return known.stream().filter(MapTravelService::ordinaryStone)
                .filter(s -> !target.getWaystoneUid().equals(s.getWaystoneUid()))
                .filter(s -> level.dimension().equals(s.getDimension()) && player.canReach(s.getPos(), 0)
                        && level.hasChunkAt(s.getPos()) && level.mayInteract(player, s.getPos()))
                .filter(s -> {
                    var hit = level.clip(new ClipContext(eye, Vec3.atCenterOf(s.getPos()),
                            ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
                    return hit.getType() == HitResult.Type.BLOCK
                            && WaystonesAPI.getWaystoneAt(level, hit.getBlockPos())
                            .filter(block -> s.getWaystoneUid().equals(block.getWaystoneUid())).isPresent();
                })
                .min(Comparator.comparingDouble(s -> eye.distanceToSqr(Vec3.atCenterOf(s.getPos())))).orElse(null);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("map.waystones_better_ui." + key, args);
    }

    private static void block(ServerPlayer player, MapTravelNetwork.Request request, Component message) {
        reply(player, request, MapTravelNetwork.State.BLOCKED, message);
    }

    private static void reply(ServerPlayer player, MapTravelNetwork.Request request, MapTravelNetwork.State state, Component message) {
        MapTravelNetwork.respond(player, new MapTravelNetwork.Reply(request.requestId(), state, message));
    }
}
