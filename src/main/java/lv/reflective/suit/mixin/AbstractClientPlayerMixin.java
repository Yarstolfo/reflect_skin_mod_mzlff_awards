package lv.reflective.suit.mixin;

import lv.reflective.suit.SuitLight;
import lv.reflective.suit.client.SuitSkin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Second layer: other skin mods (tlskincape) may replace the skin AFTER PlayerInfo.getSkin.
 * require = 0 so a renamed method only logs a warning and never crashes the client.
 */
@Mixin(value = AbstractClientPlayer.class, priority = 3000)
public abstract class AbstractClientPlayerMixin {
    private static boolean reflectiveSuit$logged;

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void reflectiveSuit$forceSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        if (!SuitLight.OWNER.equals(self.getUUID())) {
            return;
        }
        PlayerSkin current = cir.getReturnValue();
        if (current == null) {
            return;
        }
        if (!reflectiveSuit$logged) {
            reflectiveSuit$logged = true;
            LoggerFactory.getLogger("reflective_suit").info(
                    "[debug] AbstractClientPlayer.getSkin forced for owner {}", self.getUUID());
        }
        cir.setReturnValue(SuitSkin.swap(current));
    }
}
