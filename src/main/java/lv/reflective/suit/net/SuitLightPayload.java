package lv.reflective.suit.net;

import java.util.UUID;

import lv.reflective.suit.SuitConstants;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server -> client: effective light level (0..15) at the suit owner's position.
 * The server computes it once, so every viewer sees the same glow.
 */
public record SuitLightPayload(UUID player, byte light) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SuitLightPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    Identifier.fromNamespaceAndPath(SuitConstants.MOD_ID, "suit_light"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SuitLightPayload> CODEC =
            StreamCodec.composite(
                    UUIDUtil.STREAM_CODEC, SuitLightPayload::player,
                    ByteBufCodecs.BYTE, SuitLightPayload::light,
                    SuitLightPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
