package io.github.perarisu.waystonesbetterui.rest;

import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.block.WaystoneBlockBase;
import net.blay09.mods.waystones.block.entity.WaystoneBlockEntity;
import net.blay09.mods.waystones.core.WaystoneTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class RestAtWaystones {
    private static final ForgeConfigSpec CONFIG;
    private static final ForgeConfigSpec.BooleanValue ENABLED;
    private static final ForgeConfigSpec.DoubleValue RADIUS;
    private static final ForgeConfigSpec.IntValue DAMAGE_DELAY;
    private static final ForgeConfigSpec.BooleanValue REGENERATION;
    private static final ForgeConfigSpec.IntValue LEVEL;
    private static final ForgeConfigSpec.BooleanValue SATURATION;
    private static final ForgeConfigSpec.IntValue FOOD_INTERVAL;
    private static final ForgeConfigSpec.BooleanValue PARTICLES;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("rest");
        ENABLED = builder.comment("Allow players to recover near activated waystones.").define("enabled", true);
        RADIUS = builder.comment("Distance in blocks from the centre of the waystone base.")
                .defineInRange("radius", 8.0, 1.0, 32.0);
        DAMAGE_DELAY = builder.comment("Ticks after being hurt before a player can begin resting.")
                .defineInRange("damageDelayTicks", 100, 0, 72000);
        REGENERATION = builder.define("regeneration", true);
        LEVEL = builder.comment("Vanilla Regeneration level (II by default).")
                .defineInRange("regenerationLevel", 2, 1, 5);
        SATURATION = builder.define("saturation", true);
        FOOD_INTERVAL = builder.comment("Uninterrupted rest ticks per one-tick Saturation I pulse.")
                .defineInRange("saturationIntervalTicks", 100, 1, 72000);
        PARTICLES = builder.define("particles", true);
        builder.pop();
        CONFIG = builder.build();
    }

    private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

    private RestAtWaystones() {}

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CONFIG);
        RestNetwork.register();
        MinecraftForge.EVENT_BUS.addListener(RestAtWaystones::tick);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, RestAtWaystones::hurt);
        MinecraftForge.EVENT_BUS.addListener(RestAtWaystones::changeDimension);
        MinecraftForge.EVENT_BUS.addListener(RestAtWaystones::logout);
    }

    static void preferences(ServerPlayer player, RestNetwork.Preferences preferences) {
        SESSIONS.computeIfAbsent(player, unused -> new Session()).preferences = preferences;
    }

    private static void hurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0 && ENABLED.get()) {
            SESSIONS.computeIfAbsent(player, unused -> new Session()).timer.hurt(player.level().getGameTime());
        }
    }

    private static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Session session = SESSIONS.get(player);
            if (session != null) session.reset();
        }
    }

    private static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SESSIONS.remove(player);
    }

    private static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Session session = SESSIONS.computeIfAbsent(player, unused -> new Session());
        if (!ENABLED.get() || !player.isAlive() || player.isSpectator() || !REGENERATION.get() && !SATURATION.get()) {
            session.reset();
            return;
        }
        long now = player.level().getGameTime();
        double radius = RADIUS.get();
        if (now >= session.nextSearch) session.search(player, now, radius);
        if (session.timer.recoveringFromHit(now, DAMAGE_DELAY.get()) || !session.inside(player, radius)) {
            session.timer.interrupt();
            return;
        }
        if (REGENERATION.get() && player.getHealth() < player.getMaxHealth()) {
            int amplifier = LEVEL.get() - 1;
            int period = 50 >> amplifier;
            MobEffectInstance current = player.getEffect(MobEffects.REGENERATION);
            if (current == null || current.getAmplifier() < amplifier || current.getAmplifier() == amplifier
                    && !current.isInfiniteDuration() && current.getDuration() <= 60 - period) {
                session.apply(player, MobEffects.REGENERATION, 60, amplifier);
            }
        }
        if (!SATURATION.get() || !player.getFoodData().needsFood()) {
            session.timer.interrupt();
        } else if (session.timer.ready(now, FOOD_INTERVAL.get()) && !player.hasEffect(MobEffects.SATURATION)) {
            session.apply(player, MobEffects.SATURATION, 1, 0);
        }
    }

    private static final class Session {
        private final RestTimer timer = new RestTimer();
        private RestNetwork.Preferences preferences = RestNetwork.Preferences.DEFAULT;
        private List<BlockPos> anchors = List.of();
        private long nextSearch;

        void reset() {
            timer.interrupt();
            anchors = List.of();
            nextSearch = 0;
        }

        void apply(ServerPlayer player, MobEffect effect, int duration, int amplifier) {
            player.addEffect(new MobEffectInstance(effect, duration, amplifier, true,
                    preferences.potionParticles(), preferences.icons()));
        }

        boolean inside(ServerPlayer player, double radius) {
            for (BlockPos anchor : anchors) {
                if (distance(player, anchor) > radius * radius) continue;
                LevelChunk chunk = loaded(player.serverLevel(), SectionPos.blockToSectionCoord(anchor.getX()),
                        SectionPos.blockToSectionCoord(anchor.getZ()));
                if (chunk != null && eligible(player, chunk.getBlockEntity(anchor, LevelChunk.EntityCreationType.CHECK))) return true;
            }
            return false;
        }

        void search(ServerPlayer player, long now, double radius) {
            nextSearch = now + 10;
            double view = PARTICLES.get() ? preferences.distance() : 0;
            double range = Math.max(radius, view);
            var found = new LinkedHashSet<BlockPos>();
            for (int chunkX = SectionPos.blockToSectionCoord(player.getX() - range);
                 chunkX <= SectionPos.blockToSectionCoord(player.getX() + range); chunkX++) {
                for (int chunkZ = SectionPos.blockToSectionCoord(player.getZ() - range);
                     chunkZ <= SectionPos.blockToSectionCoord(player.getZ() + range); chunkZ++) {
                    LevelChunk chunk = loaded(player.serverLevel(), chunkX, chunkZ);
                    if (chunk == null) continue;
                    for (BlockEntity entity : chunk.getBlockEntities().values()) {
                        if (eligible(player, entity) && distance(player, entity.getBlockPos()) <= range * range) {
                            found.add(entity.getBlockPos());
                        }
                    }
                }
            }
            anchors = List.copyOf(found);
            if (view > 0 && !anchors.isEmpty()) {
                List<BlockPos> visible = anchors.stream().filter(pos -> distance(player, pos) <= view * view)
                        .sorted(java.util.Comparator.comparingDouble(pos -> distance(player, pos)))
                        .limit(RestNetwork.MAX_RINGS).toList();
                if (!visible.isEmpty()) RestNetwork.send(player, radius, visible);
            }
        }

        private static LevelChunk loaded(ServerLevel level, int chunkX, int chunkZ) {
            return level.getChunkSource().getChunkNow(chunkX, chunkZ);
        }

        private static double distance(ServerPlayer player, BlockPos base) {
            return player.distanceToSqr(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        }

        private static boolean eligible(ServerPlayer player, BlockEntity entity) {
            if (!(entity instanceof WaystoneBlockEntity waystone) || waystone.isRemoved()) return false;
            if (waystone.getBlockState().getOptionalValue(WaystoneBlockBase.HALF).orElse(DoubleBlockHalf.LOWER)
                    == DoubleBlockHalf.UPPER) return false;
            IWaystone stone = waystone.getWaystone();
            return stone.isValid() && WaystoneTypes.WAYSTONE.equals(stone.getWaystoneType())
                    && player.level().dimension().equals(stone.getDimension())
                    && (stone.isGlobal() || WaystonesAPI.isWaystoneActivated(player, stone));
        }
    }
}
