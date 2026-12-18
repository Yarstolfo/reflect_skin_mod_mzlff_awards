package lv.reflective.suit.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Runtime pixelwise LabPBR alpha blend (smooth, one blend per tick).
 * EVERY texture handed to Iris is tracked and updated: if Iris builds a second
 * holder (shader reload, first bind in another context) none of them is left frozen.
 * A forced re-upload every second also survives GPU-side texture recreation.
 */
public final class DynamicSpecularMap {
    private static final Logger LOGGER = LoggerFactory.getLogger("reflective_suit");
    private static final int FORCE_REFRESH_TICKS = 20;

    private static final class Live {
        final DynamicTexture texture;
        final int[] dark;
        final int[] bright;
        final int width;
        final int height;
        float lastApplied = Float.NaN;
        int sinceUpload;

        Live(DynamicTexture texture, int[] dark, int[] bright, int width, int height) {
            this.texture = texture;
            this.dark = dark;
            this.bright = bright;
            this.width = width;
            this.height = height;
        }
    }

    private static final List<Live> LIVE = new ArrayList<>();

    private DynamicSpecularMap() {
    }

    public static synchronized DynamicTexture create(
            NativeImage darkImage, NativeImage brightImage, float brightness) {
        if (darkImage.getWidth() != brightImage.getWidth()
                || darkImage.getHeight() != brightImage.getHeight()) {
            throw new IllegalArgumentException("LabPBR endpoint dimensions do not match");
        }
        int w = darkImage.getWidth();
        int h = darkImage.getHeight();
        NativeImage output = new NativeImage(w, h, true);
        DynamicTexture texture = new DynamicTexture(() -> "Reflective Suit dynamic specular", output);
        Live live = new Live(texture, darkImage.getPixels(), brightImage.getPixels(), w, h);
        LIVE.add(live);
        LOGGER.info("Dynamic specular map created ({}x{}, live textures: {})", w, h, LIVE.size());
        applyTo(live, clamp01(brightness), true);
        return texture;
    }

    public static synchronized int liveCount() {
        return LIVE.size();
    }

    public static synchronized void apply(float brightness) {
        if (LIVE.isEmpty()) {
            return;
        }
        float t = clamp01(brightness);
        LIVE.removeIf(live -> !applyTo(live, t, false));
    }

    /** @return false when the texture was closed by Iris and must be dropped. */
    private static boolean applyTo(Live live, float t, boolean force) {
        boolean periodic = ++live.sinceUpload >= FORCE_REFRESH_TICKS;
        if (!force && !periodic && live.lastApplied == t) {
            return true;
        }
        NativeImage output;
        try {
            output = live.texture.getPixels();
            if (output == null || output.isClosed()
                    || output.getWidth() != live.width || output.getHeight() != live.height) {
                return false;
            }
        } catch (IllegalStateException closedByIris) {
            return false;
        }
        if (live.lastApplied != t || force) {
            for (int y = 0; y < live.height; y++) {
                for (int x = 0; x < live.width; x++) {
                    int i = y * live.width + x;
                    output.setPixel(x, y, SpecularMapBlender.blendPixel(live.dark[i], live.bright[i], t));
                }
            }
        }
        live.texture.upload();
        live.lastApplied = t;
        live.sinceUpload = 0;
        return true;
    }

    private static float clamp01(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
