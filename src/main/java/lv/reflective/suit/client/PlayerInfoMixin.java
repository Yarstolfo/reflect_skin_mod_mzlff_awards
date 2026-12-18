package lv.reflective.suit.client;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Routes only the selected player's skin through the single dynamic PBR asset.
 * Lighting is sampled and smoothed on the server; clients do not sample locally.
 */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    private static final UUID REFLECTIVE_SUIT_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");
    private static final ClientAsset.ResourceTexture REFLECTIVE_SUIT_SKIN =
            new ClientAsset.ResourceTexture(
                    Identifier.fromNamespaceAndPath("reflective_suit", "skin_00"));

    @Shadow
    public abstract GameProfile getProfile();

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void reflectiveSuit$useDynamicSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!REFLECTIVE_SUIT_UUID.equals(getProfile().id())) {
            return;
        }

        PlayerSkin original = cir.getReturnValue();
        cir.setReturnValue(new PlayerSkin(
                REFLECTIVE_SUIT_SKIN,
                original.cape(),
                original.elytra(),
                original.model(),
                original.secure()));
    }
}
