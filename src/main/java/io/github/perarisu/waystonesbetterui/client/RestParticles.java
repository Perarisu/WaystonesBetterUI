package io.github.perarisu.waystonesbetterui.client;

import io.github.perarisu.waystonesbetterui.rest.RestNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "waystones_better_ui", value = Dist.CLIENT)
public final class RestParticles {
    private static final DustParticleOptions LEAF = new DustParticleOptions(new Vector3f(0.49F, 0.85F, 0.34F), 1.2F);
    private static final DustParticleOptions LIME = new DustParticleOptions(new Vector3f(0.71F, 0.96F, 0.54F), 1.0F);
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.BooleanValue SHOW = BUILDER.define("showRestParticles", true);
    private static final ForgeConfigSpec.IntValue DENSITY = BUILDER.defineInRange("particleDensity", 2, 1, 3);
    private static final ForgeConfigSpec.IntValue DISTANCE = BUILDER.defineInRange("particleDistance", 16, 1, 32);
    private static final ForgeConfigSpec.BooleanValue ICONS = BUILDER.define("showRestIcons", true);
    private static final ForgeConfigSpec.BooleanValue POTION = BUILDER.define("showPotionParticles", false);
    private static LocalPlayer owner;
    private static RestNetwork.Preferences preferences;
    private static RestNetwork.Rings rings;
    private static int expires;

    private RestParticles() {}

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, BUILDER.build());
    }

    public static void receive(RestNetwork.Rings update) {
        var client = Minecraft.getInstance();
        if (client.level == null || client.player == null || !client.level.dimension().location().equals(update.dimension())) return;
        rings = update;
        expires = client.player.tickCount + 15;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != owner) {
            owner = player;
            preferences = null;
            rings = null;
        }
        if (player == null || client.level == null || client.isPaused()) return;
        int tick = player.tickCount;
        if (preferences == null || tick % 40 == 0) {
            var settings = new RestNetwork.Preferences(SHOW.get() ? DISTANCE.get() : 0, ICONS.get(), POTION.get());
            if (!settings.equals(preferences)) {
                RestNetwork.configure(player.connection.getConnection(), settings);
                preferences = settings;
            }
        }
        if (rings == null || tick >= expires || !SHOW.get() || !player.isAlive() || player.isSpectator()
                || !client.level.dimension().location().equals(rings.dimension())) return;
        boolean inside = false;
        for (BlockPos center : rings.centers()) {
            double distance = player.distanceToSqr(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
            if (distance > DISTANCE.get() * DISTANCE.get()) continue;
            draw(client.level, center, rings.radius(), tick);
            inside |= distance <= rings.radius() * rings.radius();
        }
        if (inside && tick % 15 == 0 && (player.hasEffect(MobEffects.REGENERATION) || player.hasEffect(MobEffects.SATURATION))) {
            client.level.addParticle(ParticleTypes.HAPPY_VILLAGER, player.getRandomX(0.9), player.getY() + 0.2,
                    player.getRandomZ(0.9), 0, 0.03, 0);
        }
    }

    private static void draw(ClientLevel level, BlockPos center, double radius, int tick) {
        double centerX = center.getX() + 0.5;
        double centerZ = center.getZ() + 0.5;
        double height = center.getY() + 0.15;
        int batch = DENSITY.get() * 3;
        for (int point = 0; point < batch; point++) {
            double angle = (point + (tick % 8) / 8.0) * Math.PI * 2 / batch + tick / 8 * 0.025;
            level.addParticle((tick + point) % 3 == 0 ? LIME : LEAF, centerX + radius * Math.cos(angle),
                    height + 0.06 * Math.sin(angle * 3 + tick * 0.05), centerZ + radius * Math.sin(angle), 0, 0.01, 0);
        }
        if (tick % 4 == 0) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double offset = level.random.nextDouble() * radius;
            level.addParticle(ParticleTypes.COMPOSTER, centerX + offset * Math.cos(angle), height,
                    centerZ + offset * Math.sin(angle), 0, 0.05, 0);
        }
        if (tick % 10 == 0) {
            double angle = tick * 0.24;
            level.addParticle(ParticleTypes.HAPPY_VILLAGER, centerX + Math.cos(angle), height + level.random.nextDouble(),
                    centerZ + Math.sin(angle), 0, 0.03, 0);
        }
    }
}
