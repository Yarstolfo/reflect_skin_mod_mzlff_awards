package lv.reflective.suit;

import lv.reflective.suit.net.SuitLightPayload;
import lv.reflective.suit.server.ServerLightTracker;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerPlayConnectionEvents;

/** Common entrypoint: runs on the dedicated server, the integrated server and the client. */
public final class ReflectiveSuitMod implements ModInitializer {
    @Override
    public void onInitialize() {
        // Fabric API for Minecraft 26.2+ renamed playS2C() to clientboundPlay().
        PayloadTypeRegistry.clientboundPlay().register(SuitLightPayload.TYPE, SuitLightPayload.CODEC);

        ServerTickEvents.END_SERVER_TICK.register(ServerLightTracker::tick);
        ServerPlayConnectionEvents.JOIN.register(
                (handler, sender, server) -> ServerLightTracker.requestResend());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerLightTracker.reset());
    }
}
