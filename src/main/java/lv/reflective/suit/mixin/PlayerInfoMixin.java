package lv.reflective.suit.mixin;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Для одного UUID подменяет текстуру тела скина на ресурсную текстуру reflective_suit:skin*.
 * Одна из четырёх версий (разная сила эмиссии в skin*_s.png) выбирается по освещённости
 * в точке, где стоит игрок: у света костюм светится, в темноте нет.
 */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {

    @Unique
    private static final UUID REFLECTIVE_SUIT_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");

    @Unique
    private static final ClientAsset.ResourceTexture[] REFLECTIVE_SUIT_TIERS = new ClientAsset.ResourceTexture[] {
            new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("reflective_suit", "skin")),
            new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("reflective_suit", "skin_1")),
            new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("reflective_suit", "skin_2")),
            new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("reflective_suit", "skin_3"))
    };

    @Shadow
    public abstract GameProfile getProfile();

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void reflectiveSuit$swapBody(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!REFLECTIVE_SUIT_UUID.equals(getProfile().id())) {
            return;
        }
        PlayerSkin orig = cir.getReturnValue();
        cir.setReturnValue(new PlayerSkin(
                REFLECTIVE_SUIT_TIERS[reflectiveSuit$tier()],
                orig.cape(), orig.elytra(), orig.model(), orig.secure()));
    }

    /** 0 = без свечения ... 3 = сильное. По реальной освещённости (блоковый свет и небо с учётом времени суток). */
    @Unique
    private static int reflectiveSuit$tier() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return 0;
        }
        Player p = level.getPlayerByUUID(REFLECTIVE_SUIT_UUID);
        if (p == null) {
            return 0;
        }
        BlockPos pos = BlockPos.containing(p.getX(), p.getEyeY(), p.getZ());
        int light = level.getRawBrightness(pos, level.getSkyDarken());
        if (light >= 13) return 3;
        if (light >= 10) return 2;
        if (light >= 7) return 1;
        return 0;
    }
}
