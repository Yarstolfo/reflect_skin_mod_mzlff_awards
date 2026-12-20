package lv.reflective.suit.client;

import lv.reflective.suit.SuitLight;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.LoggerFactory;

public final class ReflectiveSuitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!SuitLight.testNames().isEmpty()) LoggerFactory.getLogger("reflective_suit")
                .info("[debug] test names enabled: {}", SuitLight.testNames());
        if (FabricLoader.getInstance().isModLoaded("tlskincape")) {
            LoggerFactory.getLogger("reflective_suit").info(
                    "tlskincape detected: suit overrides AbstractClientPlayer.getSkin (priority 3000) "
                    + "and PlayerRenderer texture (priority 5000)");
        }
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> IrisPbrBridge.register());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientEmissionState.reset());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientEmissionState.tick(client);
            DynamicSpecularMap.apply(ClientEmissionState.get());
        });
    }
}
