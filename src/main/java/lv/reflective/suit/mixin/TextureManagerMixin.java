package lv.reflective.suit.mixin;

import lv.reflective.suit.client.IrisPbrBridge;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
    @Inject(method = "getTexture(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/texture/AbstractTexture;",
            at = @At("RETURN"))
    private void reflectiveSuit$trackTexture(ResourceLocation id, CallbackInfoReturnable<AbstractTexture> cir) {
        AbstractTexture texture=cir.getReturnValue();
        if(texture!=null) IrisPbrBridge.onTexture(id,texture);
    }
}
