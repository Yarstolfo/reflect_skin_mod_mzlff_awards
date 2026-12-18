package lv.reflective.suit.client;

import lv.reflective.suit.network.EmissionPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ReflectiveSuitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(EmissionPayload.TYPE,
                (payload, context) -> ClientEmissionState.set(payload.emission()));

        // Register after client mods (including Iris) have initialized.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> IrisPbrBridge.register());

        // Texture uploads run on the client thread; only upload when the
        // authoritative coefficient has changed enough to matter.
        ClientTickEvents.END_CLIENT_TICK.register(client ->
                DynamicSpecularMap.apply(ClientEmissionState.get()));
    }
}
