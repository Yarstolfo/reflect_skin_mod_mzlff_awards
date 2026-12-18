package lv.reflective.suit.client;

import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/** Shared skin swap used by every mixin layer that can expose the owner's skin. */
public final class SuitSkin {
    private static final ClientAsset.ResourceTexture TEXTURE =
            new ClientAsset.ResourceTexture(
                    Identifier.fromNamespaceAndPath("reflective_suit", "skin_00"));

    private SuitSkin() {}

    public static PlayerSkin swap(PlayerSkin original) {
        return new PlayerSkin(
                TEXTURE,
                original.cape(),
                original.elytra(),
                original.model(),
                original.secure());
    }
}
