package lv.reflective.suit.client;

import lv.reflective.suit.net.SuitLightPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class ReflectiveSuitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Light level of the suit owner as computed by the server (same for all viewers).
        ClientPlayNetworking.registerGlobalReceiver(SuitLightPayload.TYPE,
                (payload, context) -> ClientEmissionState.setServerLight(
                        payload.player(), payload.light()));
        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> ClientEmissionState.clearServerLight());

        // Register after client mods, including Iris, have initialized.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> IrisPbrBridge.register());

        // Sample local block light and update the dynamic texture on the client thread.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientEmissionState.tick(client);
            DynamicSpecularMap.apply(ClientEmissionState.get());
        });
    }
}
