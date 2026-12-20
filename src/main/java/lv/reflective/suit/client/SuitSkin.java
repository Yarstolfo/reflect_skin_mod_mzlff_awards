package lv.reflective.suit.client;

import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

/** Shared skin swap used by every mixin layer that can expose the owner's skin. */
public final class SuitSkin {
    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("reflective_suit", "textures/skin_00.png");

    private static final String FORCED_MODEL =
            System.getProperty("reflective_suit.model", "").trim().toLowerCase(Locale.ROOT);

    private SuitSkin() {}

    public static PlayerSkin swap(PlayerSkin original) {
        PlayerSkin.Model model = switch (FORCED_MODEL) {
            case "wide" -> PlayerSkin.Model.WIDE;
            case "slim" -> PlayerSkin.Model.SLIM;
            default -> original != null ? original.model() : PlayerSkin.Model.WIDE;
        };
        if (original == null) {
            return new PlayerSkin(TEXTURE, null, null, null, model, true);
        }
        return new PlayerSkin(TEXTURE, null, original.capeTexture(), original.elytraTexture(),
                model, original.secure());
    }
}
