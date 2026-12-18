package lv.reflective.suit.mixin;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Для одного UUID заменяет текстуру тела скина на ресурсную текстуру
 * reflective_suit:textures/skin.png. Рядом лежат skin_n.png и skin_s.png (LabPBR),
 * которые Iris подхватывает как обычную ресурсную текстуру сущности.
 * Плащ, элитры и тип модели (wide/slim) остаются от оригинального скина.
 */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {

    @Unique
    private static final UUID REFLECTIVE_SUIT_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");

    @Unique
    private static final ClientAsset.ResourceTexture REFLECTIVE_SUIT_BODY =
            new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("reflective_suit", "skin"));

    @Shadow
    public abstract GameProfile getProfile();

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void reflectiveSuit$swapBody(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!REFLECTIVE_SUIT_UUID.equals(getProfile().id())) {
            return;
        }
        PlayerSkin orig = cir.getReturnValue();
        cir.setReturnValue(new PlayerSkin(
                REFLECTIVE_SUIT_BODY, orig.cape(), orig.elytra(), orig.model(), orig.secure()));
    }
}
