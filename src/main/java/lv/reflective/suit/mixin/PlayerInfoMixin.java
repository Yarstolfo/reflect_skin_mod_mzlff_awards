package lv.reflective.suit.mixin;

import com.mojang.authlib.GameProfile;
import lv.reflective.suit.SuitLight;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// High priority: our RETURN handler must run after other skin mods (e.g. TLauncher's tlskincape).
@Mixin(value = PlayerInfo.class, priority = 3000)
public abstract class PlayerInfoMixin {
    private static final ClientAsset.ResourceTexture REFLECTIVE_SUIT_SKIN =
            new ClientAsset.ResourceTexture(
                    Identifier.fromNamespaceAndPath("reflective_suit", "skin_00"));
    private static boolean reflectiveSuit$logged;

    @Shadow
    public abstract GameProfile getProfile();

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void reflectiveSuit$useDynamicSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!SuitLight.OWNER.equals(getProfile().id())) {
            return;
        }
        PlayerSkin original = cir.getReturnValue();
        if (!reflectiveSuit$logged) {
            reflectiveSuit$logged = true;
            LoggerFactory.getLogger("reflective_suit").info(
                    "[debug] PlayerInfo.getSkin swapped for owner profile {}", getProfile().id());
        }
        cir.setReturnValue(new PlayerSkin(
                REFLECTIVE_SUIT_SKIN,
                original.cape(),
                original.elytra(),
                original.model(),
                original.secure()));
    }
}
