package lv.reflective.suit.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class ReflectiveSuitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Register after client mods, including Iris, have initialized.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> IrisPbrBridge.register());

        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> ClientEmissionState.reset());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientEmissionState.tick(client);
            DynamicSpecularMap.apply(ClientEmissionState.get());
        });
    }
}
