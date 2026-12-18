package lv.reflective.suit.client;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;

/** Client-local block/sky light sampling and smoothing for the target player's skin. */
public final class ClientEmissionState {
    private static final UUID TARGET_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");
    private static final double SMOOTHING_SECONDS = 0.20;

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

                    int blockLight = client.level.getBrightness(LightLayer.BLOCK, samplePos);
                    int skyLight = client.level.getBrightness(LightLayer.SKY, samplePos);

                    // Block light has priority. When it is absent, use sky light instead.
                    int effectiveLight = blockLight > 0 ? blockLight : skyLight;
                    targetBrightness = Math.max(0, Math.min(15, effectiveLight)) / 15.0F;
                    break;
                }
            }
        }

        double alpha = 1.0 - Math.exp(-elapsed / SMOOTHING_SECONDS);
        brightness = clamp01((float) (brightness
                + (targetBrightness - brightness) * alpha));
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
