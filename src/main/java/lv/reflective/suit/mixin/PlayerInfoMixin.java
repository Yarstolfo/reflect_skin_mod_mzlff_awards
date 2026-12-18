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
 * For one UUID, selects one of 32 LabPBR skin variants.
 * Dark surroundings produce strong white emission; bright surroundings retain
 * the original grey appearance. The selected light level is temporally smoothed.
 */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {

    @Unique
    private static final UUID REFLECTIVE_SUIT_UUID =
            UUID.fromString("76560887-f541-4096-a6a7-ebf90150e0f0");

    @Unique
    private static final int REFLECTIVE_SUIT_VARIANT_COUNT = 32;

    @Unique
    private static final ClientAsset.ResourceTexture[] REFLECTIVE_SUIT_VARIANTS =
            reflectiveSuit$createVariants();

    // Approximate response time: about 1 second to settle after a large light change.
    @Unique
    private static final double REFLECTIVE_SUIT_SMOOTHING_SECONDS = 0.35;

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
        int variant = reflectiveSuit$variant();
        cir.setReturnValue(new PlayerSkin(
                REFLECTIVE_SUIT_VARIANTS[variant],
                original.cape(), original.elytra(), original.model(), original.secure()));
    }

    @Unique
    private static ClientAsset.ResourceTexture[] reflectiveSuit$createVariants() {
        ClientAsset.ResourceTexture[] variants =
                new ClientAsset.ResourceTexture[REFLECTIVE_SUIT_VARIANT_COUNT];
        for (int i = 0; i < variants.length; i++) {
            String path = String.format(java.util.Locale.ROOT, "skin_%02d", i);
            variants[i] = new ClientAsset.ResourceTexture(
                    Identifier.fromNamespaceAndPath("reflective_suit", path));
        }
        return variants;
    }

    /**
     * Minecraft brightness is 0..15. It includes sky and block light, so daytime
     * remains bright even when the block-light level is zero. Low light maps to
     * stronger emission; high light maps to the original, non-emissive grey.
     */
    @Unique
    private static int reflectiveSuit$variant() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return REFLECTIVE_SUIT_VARIANT_COUNT - 1;
        }

        Player player = level.getPlayerByUUID(REFLECTIVE_SUIT_UUID);
        if (player == null) {
            return REFLECTIVE_SUIT_VARIANT_COUNT - 1;
        }

        BlockPos pos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        int targetLight = level.getRawBrightness(pos, level.getSkyDarken());
        targetLight = Math.max(0, Math.min(15, targetLight));

        long now = System.nanoTime();
        if (reflectiveSuit$smoothedLight < 0.0F || reflectiveSuit$lastUpdateNanos == 0L) {
            reflectiveSuit$smoothedLight = targetLight;
        } else {
            double elapsed = Math.max(0.0, (now - reflectiveSuit$lastUpdateNanos) / 1_000_000_000.0);
            double blend = 1.0 - Math.exp(-elapsed / REFLECTIVE_SUIT_SMOOTHING_SECONDS);
            reflectiveSuit$smoothedLight += (float) ((targetLight - reflectiveSuit$smoothedLight) * blend);
        }
        reflectiveSuit$lastUpdateNanos = now;

        float normalized = reflectiveSuit$smoothedLight / 15.0F;
        int variant = Math.round(normalized * (REFLECTIVE_SUIT_VARIANT_COUNT - 1));
        return Math.max(0, Math.min(REFLECTIVE_SUIT_VARIANT_COUNT - 1, variant));
    }
}
