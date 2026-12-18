package lv.reflective.suit.client;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** Client-local light sampling (block + time-adjusted sky) and smoothing for the target player's skin. */
public final class ClientEmissionState {
    private static final UUID TARGET_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");
    // Brightness 0 = full glow. Glow switches on quickly when it gets dark (cave entry)
    // and fades out a bit slower when it gets bright, which looks more natural.
    private static final double DARKEN_SECONDS = 0.15;
    private static final double BRIGHTEN_SECONDS = 0.35;

    // 0 = full emission; 1 = normal/non-emissive skin.
    private static volatile float brightness = 1.0F;
    private static long lastUpdateNanos;

    private ClientEmissionState() {
    }

    public static float get() {
        return brightness;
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
                    BlockPos samplePos = BlockPos.containing(
                            player.getX(),
                            player.getY() + player.getBbHeight() * 0.5,
                            player.getZ());

                    // Raw sky light is adjusted for time of day and weather here.
                    int effectiveLight = client.level.getRawBrightness(
                            samplePos, client.level.getSkyDarken());
                    targetBrightness = Math.max(0, Math.min(15, effectiveLight)) / 15.0F;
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
