package lv.reflective.suit.client;

/**
 * Pixel-wise LabPBR specular-map interpolation.
 *
 * In LabPBR the alpha byte carries emissive strength. The lower 24 bits carry
 * other material properties and must not be changed by a light transition.
 * Pixels are represented in Minecraft's packed NativeImage integer format;
 * alpha is the high byte regardless of the ordering of the color bytes.
 */
public final class SpecularMapBlender {
    private SpecularMapBlender() {
    }

    /**
     * Interpolates only emissive alpha. The dark endpoint supplies the RGB
     * material channels unchanged; the bright endpoint supplies only alpha.
     *
     * @param darkPixel packed pixel from skin_00_s
     * @param brightPixel packed pixel from skin_31_s
     * @param brightness 0 = dark surroundings, 1 = bright surroundings
     */
    public static int blendPixel(int darkPixel, int brightPixel, float brightness) {
        float t = clamp01(brightness);
        int darkEmission = darkPixel >>> 24;
        int brightEmission = brightPixel >>> 24;
        int emission = Math.round(darkEmission + (brightEmission - darkEmission) * t);
        return (darkPixel & 0x00FFFFFF) | (emission << 24);
    }

    /**
     * Blends two same-sized packed pixel arrays into {@code output}.
     * No texture variants or intermediate images are generated or retained.
     */
    public static void blendPixels(
            int[] darkPixels,
            int[] brightPixels,
            int[] output,
            float brightness) {
        if (darkPixels.length != brightPixels.length || darkPixels.length != output.length) {
            throw new IllegalArgumentException("Specular endpoint images must have identical dimensions");
        }

        float t = clamp01(brightness);
        for (int i = 0; i < darkPixels.length; i++) {
            int dark = darkPixels[i];
            int bright = brightPixels[i];
            int darkEmission = dark >>> 24;
            int brightEmission = bright >>> 24;
            int emission = Math.round(darkEmission + (brightEmission - darkEmission) * t);
            output[i] = (dark & 0x00FFFFFF) | (emission << 24);
        }
    }

    private static float clamp01(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
