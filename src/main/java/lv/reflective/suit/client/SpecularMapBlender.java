package lv.reflective.suit.client;

/**
 * Pixel-wise LabPBR specular-map interpolation (emission lives in the alpha byte).
 *
 * LabPBR 1.3 emission: 0 = none, 1..254 = increasing strength, 255 = IGNORED (none).
 * The dark endpoint (skin_00_s) stores 255 in the emissive area, which would mean
 * "no glow" at the darkest light level. So for pixels that differ between the two
 * endpoints, the dark endpoint is treated as 254 (maximum glow).
 */
public final class SpecularMapBlender {
    private static final int MAX_EMISSION = 254;

    private SpecularMapBlender() {
    }

    public static int blendPixel(int darkPixel, int brightPixel, float brightness) {
        float t = clamp01(brightness);
        int darkEmission = darkPixel >>> 24;
        int brightEmission = brightPixel >>> 24;

        int emission;
        if (darkEmission == brightEmission) {
            emission = darkEmission; // non-emissive area, untouched
        } else {
            if (darkEmission > MAX_EMISSION) {
                darkEmission = MAX_EMISSION;
            }
            if (brightEmission > MAX_EMISSION) {
                brightEmission = MAX_EMISSION;
            }
            emission = Math.round(darkEmission + (brightEmission - darkEmission) * t);
        }
        // RGB material channels come from the dark endpoint unchanged.
        return (darkPixel & 0x00FFFFFF) | (emission << 24);
    }

    private static float clamp01(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
