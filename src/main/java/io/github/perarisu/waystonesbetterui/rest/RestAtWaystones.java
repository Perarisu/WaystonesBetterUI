package io.github.perarisu.waystonesbetterui.rest;

import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.block.entity.WaystoneBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.Map;
import java.util.WeakHashMap;

public final class RestAtWaystones {
    private static final ForgeConfigSpec CONFIG;
    private static final ForgeConfigSpec.BooleanValue ENABLED;
    private static final ForgeConfigSpec.DoubleValue RADIUS;
    private static final ForgeConfigSpec.IntValue DAMAGE_DELAY;
    private static final ForgeConfigSpec.IntValue INTERVAL;
    private static final ForgeConfigSpec.DoubleValue HEALTH;
    private static final ForgeConfigSpec.IntValue FOOD;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("rest");
        ENABLED = builder.comment("Allow players to recover near activated waystones.").define("enabled", true);
        RADIUS = builder.comment("Distance in blocks from the centre of the waystone base.")
                .defineInRange("radius", 8.0, 1.0, 32.0);
        DAMAGE_DELAY = builder.comment("Ticks after being hurt before a player can begin resting.")
                .defineInRange("damageDelayTicks", 100, 0, 72000);
        INTERVAL = builder.comment("Ticks of uninterrupted rest per recovery.")
                .defineInRange("intervalTicks", 40, 1, 72000);
        HEALTH = builder.comment("Health points per recovery. Two points equal one heart.")
                .defineInRange("healthPerInterval", 1.0, 0.0, 20.0);
        FOOD = builder.comment("Food points per recovery. Zero disables hunger recovery.")
                .defineInRange("foodPerInterval", 0, 0, 20);
        builder.pop();
        CONFIG = builder.build();
    }

    private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

    private RestAtWaystones() {}

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CONFIG);
        MinecraftForge.EVENT_BUS.addListener(RestAtWaystones::tick);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, RestAtWaystones::hurt);
        MinecraftForge.EVENT_BUS.addListener(RestAtWaystones::changeDimension);
        MinecraftForge.EVENT_BUS.addListener(RestAtWaystones::logout);
    }

    private static void hurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0 && ENABLED.get()) {
            SESSIONS.computeIfAbsent(player, unused -> new Session()).timer.hurt(player.level().getGameTime());
        }
    }

    private static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SESSIONS.remove(player);
    }

    private static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SESSIONS.remove(player);
    }

    private static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!ENABLED.get() || !player.isAlive() || player.isSpectator()) {
            SESSIONS.remove(player);
            return;
        }
        long now = player.level().getGameTime();
        Session session = SESSIONS.get(player);
        if (session != null && session.timer.recoveringFromHit(now, DAMAGE_DELAY.get())) return;
        boolean needsHealth = HEALTH.get() > 0 && player.getHealth() < player.getMaxHealth();
        boolean needsFood = FOOD.get() > 0 && player.getFoodData().needsFood();
        if (!needsHealth && !needsFood) {
            SESSIONS.remove(player);
            return;
        }

        if (session == null) {
            session = new Session();
            SESSIONS.put(player, session);
        }
        if (!session.isNearWaystone(player, now, RADIUS.get())) {
            session.timer.interrupt();
            return;
        }
        if (session.timer.ready(now, INTERVAL.get())) {
            if (needsHealth) player.heal(HEALTH.get().floatValue());
            if (needsFood) player.getFoodData().eat(FOOD.get(), 0.0F);
        }
    }

    private static final class Session {
        private final RestTimer timer = new RestTimer();
        private BlockPos anchor;
        private long nextSearch;

        boolean isNearWaystone(ServerPlayer player, long now, double radius) {
            ServerLevel level = player.serverLevel();
            if (anchor != null) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(
                        SectionPos.blockToSectionCoord(anchor.getX()), SectionPos.blockToSectionCoord(anchor.getZ()));
                if (chunk != null && eligible(player, chunk.getBlockEntity(anchor, LevelChunk.EntityCreationType.CHECK), radius)) {
                    return true;
                }
                anchor = null;
                nextSearch = now;
            }
            if (now < nextSearch) return false;
            nextSearch = now + 5;
            for (int x = SectionPos.blockToSectionCoord(player.getX() - radius);
                 x <= SectionPos.blockToSectionCoord(player.getX() + radius); x++) {
                for (int z = SectionPos.blockToSectionCoord(player.getZ() - radius);
                     z <= SectionPos.blockToSectionCoord(player.getZ() + radius); z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk == null) continue;
                    for (BlockEntity entity : chunk.getBlockEntities().values()) {
                        if (eligible(player, entity, radius)) {
                            anchor = entity.getBlockPos();
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        private static boolean eligible(ServerPlayer player, BlockEntity entity, double radius) {
            if (!(entity instanceof WaystoneBlockEntity waystone) || waystone.isRemoved()) return false;
            IWaystone stone = waystone.getWaystone();
            if (!stone.isValid() || !player.level().dimension().equals(stone.getDimension())) return false;
            BlockPos base = stone.getPos();
            return player.distanceToSqr(base.getX() + 0.5, base.getY() + 0.5, base.getZ() + 0.5) <= radius * radius
                    && (stone.isGlobal() || WaystonesAPI.isWaystoneActivated(player, stone));
        }
    }
}
