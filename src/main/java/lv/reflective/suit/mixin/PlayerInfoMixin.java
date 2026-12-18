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
 * Selects one of 256 precomputed pixel-wise blends of the two LabPBR endpoint
 * emission maps. Darkness approaches the fully emissive map; bright local
 * lighting approaches the non-emissive map. The response is temporally smoothed.
 */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {

    @Unique
    private static final UUID REFLECTIVE_SUIT_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");

    @Unique
    private static final int REFLECTIVE_SUIT_BLEND_LEVELS = 256;

    @Unique
    private static final ClientAsset.ResourceTexture[] REFLECTIVE_SUIT_VARIANTS =
            reflectiveSuit$createVariants();

    // Exponential smoothing time constant; roughly 95% settled after 1.8 seconds.
    @Unique
    private static final double REFLECTIVE_SUIT_SMOOTHING_SECONDS = 0.6;

    @Unique
    private static float reflectiveSuit$smoothedLight = -1.0F;

    @Unique
    private static long reflectiveSuit$lastUpdateNanos = 0L;

    @Shadow
    public abstract GameProfile getProfile();

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void reflectiveSuit$swapBody(CallbackInfoReturnable<PlayerSkin> cir) {
        if (!REFLECTIVE_SUIT_UUID.equals(getProfile().id())) {
            return;
        }

        PlayerSkin original = cir.getReturnValue();
        int blendLevel = reflectiveSuit$blendLevel();
        cir.setReturnValue(new PlayerSkin(
                REFLECTIVE_SUIT_VARIANTS[blendLevel],
                original.cape(), original.elytra(), original.model(), original.secure()));
    }

    @Unique
    private static ClientAsset.ResourceTexture[] reflectiveSuit$createVariants() {
        ClientAsset.ResourceTexture[] variants =
                new ClientAsset.ResourceTexture[REFLECTIVE_SUIT_BLEND_LEVELS];
        for (int i = 0; i < variants.length; i++) {
            String path = String.format(java.util.Locale.ROOT, "skin_%03d", i);
            variants[i] = new ClientAsset.ResourceTexture(
                    Identifier.fromNamespaceAndPath("reflective_suit", path));
        }
        return variants;
    }

    /**
     * Samples effective local brightness, including block light and sky light
     * after weather/time sky-darkening. A dark room remains emissive during
     * daytime, while a brightly lit interior suppresses emission.
     */
    @Unique
    private static int reflectiveSuit$blendLevel() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return REFLECTIVE_SUIT_BLEND_LEVELS - 1;
        }

        Player player = level.getPlayerByUUID(REFLECTIVE_SUIT_UUID);
        if (player == null) {
            return REFLECTIVE_SUIT_BLEND_LEVELS - 1;
        }

        BlockPos pos = BlockPos.containing(
                player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ());
        int targetLight = level.getRawBrightness(pos, level.getSkyDarken());
        targetLight = Math.max(0, Math.min(15, targetLight));

        long now = System.nanoTime();
        if (reflectiveSuit$smoothedLight < 0.0F || reflectiveSuit$lastUpdateNanos == 0L) {
            reflectiveSuit$smoothedLight = targetLight;
        } else {
            double elapsed = Math.max(0.0,
                    (now - reflectiveSuit$lastUpdateNanos) / 1_000_000_000.0);
            double blend = 1.0 - Math.exp(-elapsed / REFLECTIVE_SUIT_SMOOTHING_SECONDS);
            reflectiveSuit$smoothedLight +=
                    (float) ((targetLight - reflectiveSuit$smoothedLight) * blend);
        }
        reflectiveSuit$lastUpdateNanos = now;

        float normalized = reflectiveSuit$smoothedLight / 15.0F;
        // Smoothstep avoids abrupt changes near darkness and full daylight.
        float eased = normalized * normalized * (3.0F - 2.0F * normalized);
        return Math.max(0, Math.min(255,
                Math.round(eased * (REFLECTIVE_SUIT_BLEND_LEVELS - 1))));
    }
}
