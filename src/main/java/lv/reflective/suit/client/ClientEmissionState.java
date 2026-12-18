package lv.reflective.suit.client;

import java.util.UUID;

import lv.reflective.suit.SuitConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** Client-local light sampling (block + time-adjusted sky) and smoothing for the target player's skin. */
public final class ClientEmissionState {
    private static final UUID TARGET_UUID = SuitConstants.TARGET_UUID;
    // Brightness 0 = full glow. Glow switches on quickly when it gets dark (cave entry)
    // and fades out a bit slower when it gets bright, which looks more natural.
    private static final double DARKEN_SECONDS = 0.15;
    private static final double BRIGHTEN_SECONDS = 0.35;

    // 0 = full emission; 1 = normal/non-emissive skin.
    private static volatile float brightness = 1.0F;
    private static long lastUpdateNanos;

    // Light level (0..15) reported by the server; -1 = no server data (mod not on the server).
    private static volatile int serverLight = -1;

    private ClientEmissionState() {
    }

    public static float get() {
        return brightness;
    }

    public static void setServerLight(UUID player, int light) {
        if (TARGET_UUID.equals(player)) {
            serverLight = Math.max(0, Math.min(15, light));
        }
    }

    public static void clearServerLight() {
        serverLight = -1;
    }

    public static void tick(Minecraft client) {
        long now = System.nanoTime();
        double elapsed = lastUpdateNanos == 0L
                ? 0.05
                : Math.max(0.0, Math.min(0.25,
                        (now - lastUpdateNanos) / 1_000_000_000.0));
        lastUpdateNanos = now;

        float targetBrightness = 1.0F;
        if (client.level != null) {
            for (Player player : client.level.players()) {
                if (player.getUUID().equals(TARGET_UUID)) {
                    int light = serverLight;
                    if (light < 0) {
                        // No server data: sample locally (client-only install).
                        BlockPos samplePos = BlockPos.containing(
                                player.getX(),
                                player.getY() + player.getBbHeight() * 0.5,
                                player.getZ());
                        light = client.level.getRawBrightness(
                                samplePos, client.level.getSkyDarken());
                    }
                    targetBrightness = Math.max(0, Math.min(15, light)) / 15.0F;
                    break;
                }
            }
        }

        double tau = targetBrightness < brightness ? DARKEN_SECONDS : BRIGHTEN_SECONDS;
        double alpha = 1.0 - Math.exp(-elapsed / tau);
        brightness = clamp01((float) (brightness
                + (targetBrightness - brightness) * alpha));
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
