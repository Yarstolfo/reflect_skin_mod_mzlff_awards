package lv.reflective.suit.client;

import lv.reflective.suit.SuitLight;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Each viewer samples the suit owner's world light locally.
 * No custom payload or server-side mod is required.
 */
public final class ClientEmissionState {
    private static final Logger LOGGER = LoggerFactory.getLogger("reflective_suit");
    private static volatile float brightness = 1.0F;
    private static int debugTicks;

    private ClientEmissionState() {}

    public static float get() {
        return brightness;
    }

    static void reset() {
        brightness = 1.0F;
    }

    static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            brightness = 1.0F;
            return;
        }

        // Every client samples the owner's position in its own client world.
        var owner = client.level.getPlayerByUUID(SuitLight.OWNER);
        int light = owner == null ? 15 : SuitLight.sample(owner);
        brightness = SuitLight.smooth(brightness, light);

        // TEMP DEBUG: one line per 5 s to compare a working and a non-working viewer.
        if (++debugTicks >= 100) {
            debugTicks = 0;
            LOGGER.info("[debug] ownerLoaded={} light={} skyDarken={} brightness={} liveSpecularTextures={}",
                    owner != null, light, client.level.getSkyDarken(), brightness,
                    DynamicSpecularMap.liveCount());
        }
    }
}
