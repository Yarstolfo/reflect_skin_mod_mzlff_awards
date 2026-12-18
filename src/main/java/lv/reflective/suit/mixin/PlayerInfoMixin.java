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
 * For one UUID, selects one of 32 LabPBR emission maps.
 * Low local light produces strong white emission; bright surroundings retain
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
     * getRawBrightness combines block light with sky light after sky-darkening.
     * This is intentionally based on local brightness, not the clock: a dark
     * room stays emissive during daytime, while a lit room can suppress emission.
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

        // Sample near the player's body rather than at eye height, where a
        // skylight/window can make an otherwise dark room look artificially bright.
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
        // Smoothstep eases the response near both ends while retaining all 32
        // LabPBR levels in the middle of the range.
        float eased = normalized * normalized * (3.0F - 2.0F * normalized);
        int variant = Math.round(eased * (REFLECTIVE_SUIT_VARIANT_COUNT - 1));
        return Math.max(0, Math.min(REFLECTIVE_SUIT_VARIANT_COUNT - 1, variant));
    }
}
