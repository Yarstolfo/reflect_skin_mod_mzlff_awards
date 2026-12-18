package lv.reflective.suit.client;

public final class ClientEmissionState {
    private static volatile float emission;

    private ClientEmissionState() {
    }

    public static float get() {
        return emission;
    }

    public static void set(float value) {
        emission = Math.max(0.0F, Math.min(1.0F, value));
    }
}
