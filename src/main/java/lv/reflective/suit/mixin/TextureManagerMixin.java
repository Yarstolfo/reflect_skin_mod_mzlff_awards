package lv.reflective.suit.mixin;

import lv.reflective.suit.client.IrisPbrBridge;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Registers the concrete runtime class using the resource ID owned by the texture. */
@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
    @Inject(method = "getTexture", at = @At("RETURN"))
    private void reflectiveSuit$registerTextureClass(
            Identifier id, CallbackInfoReturnable<AbstractTexture> cir) {
        AbstractTexture texture = cir.getReturnValue();
        if (texture instanceof ReloadableTexture reloadable) {
            // ClientAsset identifiers (e.g. reflective_suit:skin_00) are not
            // necessarily the resource path (reflective_suit:textures/skin_00.png).
            IrisPbrBridge.registerTextureClass(reloadable.resourceId(), texture.getClass());
        }
    }
}
