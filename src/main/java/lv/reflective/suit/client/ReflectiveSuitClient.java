package lv.reflective.suit.client;

import lv.reflective.suit.network.EmissionPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ReflectiveSuitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(EmissionPayload.TYPE,
                (payload, context) -> ClientEmissionState.set(payload.emission()));
    }
}
