package lv.reflective.suit.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class ReflectiveSuitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Register after client mods, including Iris, have initialized.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> IrisPbrBridge.register());

        // Sample local block light and update the dynamic texture on the client thread.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientEmissionState.tick(client);
            DynamicSpecularMap.apply(ClientEmissionState.get());
        });
    }
}
