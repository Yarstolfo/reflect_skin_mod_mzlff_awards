package lv.reflective.suit.mixin;

import lv.reflective.suit.client.IrisPbrBridge;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Registers the exact runtime texture class before Iris performs its exact-key lookup. */
@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
    @Inject(method = "getTexture", at = @At("RETURN"))
    private void reflectiveSuit$registerTextureClass(
            Identifier id, CallbackInfoReturnable<AbstractTexture> cir) {
        AbstractTexture texture = cir.getReturnValue();
        if (texture != null) {
            IrisPbrBridge.registerTextureClass(texture.getClass());
        }
    }
}
