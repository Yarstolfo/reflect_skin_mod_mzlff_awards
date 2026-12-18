package lv.reflective.suit.client;

public final class ClientEmissionState {
    // 0 = dark surroundings, 1 = bright surroundings.
    private static volatile float brightness = 1.0F;

    private ClientEmissionState() {
    }

    public static float get() {
        return brightness;
    }

    public static void set(float value) {
        brightness = Math.max(0.0F, Math.min(1.0F, value));
    }
}
