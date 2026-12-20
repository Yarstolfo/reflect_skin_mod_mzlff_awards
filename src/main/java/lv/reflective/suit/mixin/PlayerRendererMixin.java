package lv.reflective.suit.mixin;

import lv.reflective.suit.SuitLight;
import lv.reflective.suit.client.SuitSkin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerRenderer.class, priority = 5000)
public abstract class PlayerRendererMixin {
    private static boolean reflectiveSuit$logged;
    @Inject(method = "getTextureLocation(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("RETURN"), cancellable = true, require = 0)
    private void reflectiveSuit$forceTexture(AbstractClientPlayer player, CallbackInfoReturnable<ResourceLocation> cir) {
        if (!SuitLight.isOwner(player.getUUID(), player.getGameProfile().getName())) return;
        if (!reflectiveSuit$logged) {
            reflectiveSuit$logged=true;
            LoggerFactory.getLogger("reflective_suit").info(
                    "[debug] PlayerRenderer texture forced for owner {} (was {})",player.getUUID(),cir.getReturnValue());
        }
        cir.setReturnValue(SuitSkin.TEXTURE);
    }
}
