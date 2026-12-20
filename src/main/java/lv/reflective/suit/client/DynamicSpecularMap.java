package lv.reflective.suit.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.List;

public final class DynamicSpecularMap {
    private static final Logger LOGGER = LoggerFactory.getLogger("reflective_suit");
    private static final int FORCE_REFRESH_TICKS = 20;
    private static final class Live {
        final DynamicTexture texture; final int[] dark, bright; final int width, height;
        float lastApplied = Float.NaN; int sinceUpload;
        Live(DynamicTexture texture, int[] dark, int[] bright, int width, int height) {
            this.texture=texture; this.dark=dark; this.bright=bright; this.width=width; this.height=height;
        }
    }
    private static final List<Live> LIVE = new ArrayList<>();
    private DynamicSpecularMap() {}

    public static synchronized DynamicTexture create(NativeImage darkImage, NativeImage brightImage, float brightness) {
        if (darkImage.getWidth()!=brightImage.getWidth() || darkImage.getHeight()!=brightImage.getHeight())
            throw new IllegalArgumentException("LabPBR endpoint dimensions do not match");
        int w=darkImage.getWidth(), h=darkImage.getHeight();
        DynamicTexture texture=new DynamicTexture(new NativeImage(w,h,true));
        Live live=new Live(texture,copyPixels(darkImage),copyPixels(brightImage),w,h);
        LIVE.add(live);
        LOGGER.info("Dynamic specular map created ({}x{}, live textures: {})",w,h,LIVE.size());
        applyTo(live,clamp01(brightness),true);
        return texture;
    }
    public static synchronized int liveCount(){ return LIVE.size(); }
    public static synchronized void apply(float brightness) {
        if(LIVE.isEmpty()) return;
        float t=clamp01(brightness);
        LIVE.removeIf(live -> !applyTo(live,t,false));
    }
    private static int[] copyPixels(NativeImage image) {
        int w=image.getWidth(),h=image.getHeight(); int[] pixels=new int[w*h];
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) pixels[y*w+x]=image.getPixelRGBA(x,y);
        return pixels;
    }
    private static boolean applyTo(Live live,float t,boolean force) {
        boolean periodic=++live.sinceUpload>=FORCE_REFRESH_TICKS;
        if(!force&&!periodic&&live.lastApplied==t) return true;
        NativeImage output=live.texture.getPixels();
        if(output==null||output.getWidth()!=live.width||output.getHeight()!=live.height) return false;
        try {
            if(live.lastApplied!=t||force) for(int y=0;y<live.height;y++) for(int x=0;x<live.width;x++) {
                int i=y*live.width+x;
                output.setPixelRGBA(x,y,SpecularMapBlender.blendPixel(live.dark[i],live.bright[i],t));
            } else output.getPixelRGBA(0,0);
        } catch(IllegalStateException closed){ return false; }
        live.texture.upload(); live.lastApplied=t; live.sinceUpload=0; return true;
    }
    private static float clamp01(float value) {
        if(!Float.isFinite(value)) return 0.0F;
        return Math.max(0.0F,Math.min(1.0F,value));
    }
}
