package lv.reflective.suit;

import java.util.UUID;

import lv.reflective.suit.network.EmissionPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ReflectiveSuitMod implements ModInitializer {
    public static final String MOD_ID = "reflective_suit";
    public static final UUID TARGET_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");

    private static final double SMOOTHING_SECONDS = 0.20;
    private static final double SEND_EPSILON = 1.0 / 1024.0;

    private static float smoothedEmission = 0.0F;
    private static float lastSentEmission = -1.0F;
    private static long lastUpdateNanos;
    private static long tickCounter;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(
                EmissionPayload.TYPE, EmissionPayload.STREAM_CODEC);

        ServerTickEvents.END_SERVER_TICK.register(server -> tick(server));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                ServerPlayNetworking.send(handler.player,
                        new EmissionPayload(smoothedEmission)));
    }

    private static void tick(net.minecraft.server.MinecraftServer server) {
        ServerPlayer target = server.getPlayerList().getPlayer(TARGET_UUID);
        long now = System.nanoTime();
        double elapsed = lastUpdateNanos == 0L
                ? 0.05
                : Math.max(0.0, Math.min(0.25, (now - lastUpdateNanos) / 1_000_000_000.0));
        lastUpdateNanos = now;

        if (target == null) {
            smoothedEmission = approach(smoothedEmission, 0.0F, elapsed);
        } else {
            ServerLevel level = target.level();
            BlockPos samplePos = BlockPos.containing(
                    target.getX(),
                    target.getY() + target.getBbHeight() * 0.5,
                    target.getZ());

            // Vanilla effective brightness combines block light with sky light
            // after the world's sky-darkening factor. No clock/time-of-day test.
            int light = level.getRawBrightness(samplePos, level.getSkyDarken());
            float normalizedLight = Math.max(0, Math.min(15, light)) / 15.0F;
            float targetEmission = 1.0F - normalizedLight;
            smoothedEmission = approach(smoothedEmission, targetEmission, elapsed);
        }

        tickCounter++;
        if (Math.abs(smoothedEmission - lastSentEmission) >= SEND_EPSILON
                || tickCounter % 20L == 0L) {
            broadcast(server, smoothedEmission);
            lastSentEmission = smoothedEmission;
        }
    }

    private static float approach(float current, float target, double elapsedSeconds) {
        double alpha = 1.0 - Math.exp(-elapsedSeconds / SMOOTHING_SECONDS);
        return (float) (current + (target - current) * alpha);
    }

    private static void broadcast(net.minecraft.server.MinecraftServer server, float value) {
        EmissionPayload payload = new EmissionPayload(value);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
