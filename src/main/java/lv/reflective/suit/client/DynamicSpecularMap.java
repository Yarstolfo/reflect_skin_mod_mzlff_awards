package lv.reflective.suit.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * Owns the live LabPBR specular map supplied to Iris for the target skin.
 * The endpoint images are retained as CPU-side pixels; only the live GPU
 * texture is uploaded when the server coefficient changes.
 */
public final class DynamicSpecularMap {
    private static int[] darkPixels;
    private static int[] brightPixels;
    private static int width;
    private static int height;
    private static DynamicTexture texture;
    private static float lastApplied = Float.NaN;

    private DynamicSpecularMap() {
    }

    public static synchronized DynamicTexture create(
            NativeImage darkImage, NativeImage brightImage, float brightness) {
        if (darkImage.getWidth() != brightImage.getWidth()
                || darkImage.getHeight() != brightImage.getHeight()) {
            throw new IllegalArgumentException("LabPBR endpoint dimensions do not match");
        }

        width = darkImage.getWidth();
        height = darkImage.getHeight();
        darkPixels = darkImage.getPixels();
        brightPixels = brightImage.getPixels();

        NativeImage output = new NativeImage(width, height, true);
        texture = new DynamicTexture(() -> "Reflective Suit dynamic specular", output);
        lastApplied = Float.NaN;
        apply(brightness);
        return texture;
    }

    public static synchronized void apply(float brightness) {
        if (texture == null || darkPixels == null || brightPixels == null) {
            return;
        }

        float t = clamp01(brightness);
        if (Float.isFinite(lastApplied) && Math.abs(lastApplied - t) < 1.0F / 4096.0F) {
            return;
        }

        NativeImage output;
        try {
            output = texture.getPixels();
            if (output.isClosed() || output.getWidth() != width || output.getHeight() != height) {
                clearClosedTexture();
                return;
            }
        } catch (IllegalStateException closedByIris) {
            // Iris may close PBR holders during a resource reload.
            clearClosedTexture();
            return;
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                int dark = darkPixels[index];
                int bright = brightPixels[index];
                int darkEmission = dark >>> 24;
                int brightEmission = bright >>> 24;
                int emission = Math.round(darkEmission + (brightEmission - darkEmission) * t);

                // Keep RGB (smoothness, F0 and porosity) from the dark endpoint.
                // LabPBR emission is encoded in the alpha channel.
                output.setPixel(x, y, (dark & 0x00FFFFFF) | (emission << 24));
            }
        }

        texture.upload();
        lastApplied = t;
    }

    private static void clearClosedTexture() {
        texture = null;
        darkPixels = null;
        brightPixels = null;
        lastApplied = Float.NaN;
    }

    private static float clamp01(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
