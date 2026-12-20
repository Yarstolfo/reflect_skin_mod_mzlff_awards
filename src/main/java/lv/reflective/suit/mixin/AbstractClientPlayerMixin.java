package lv.reflective.suit.mixin;

import lv.reflective.suit.SuitLight;
import lv.reflective.suit.client.SuitSkin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractClientPlayer.class, priority = 3000)
public abstract class AbstractClientPlayerMixin {
    private static boolean reflectiveSuit$logged;

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void reflectiveSuit$forceSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        if (!SuitLight.isOwner(self.getUUID(), self.getGameProfile().getName())) return;
        PlayerSkin current = cir.getReturnValue();
        if (!reflectiveSuit$logged) {
            reflectiveSuit$logged = true;
            LoggerFactory.getLogger("reflective_suit").info(
                    "[debug] AbstractClientPlayer.getSkin forced for owner {}", self.getUUID());
        }
        cir.setReturnValue(SuitSkin.swap(current));
    }
}
