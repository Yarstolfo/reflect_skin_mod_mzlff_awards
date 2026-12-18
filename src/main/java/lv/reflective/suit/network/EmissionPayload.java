package lv.reflective.suit.network;

import lv.reflective.suit.ReflectiveSuitMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server-authoritative local-light coefficient: 0 = dark, 1 = bright. */
public record EmissionPayload(float brightness) implements CustomPacketPayload {
    public static final Type<EmissionPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(ReflectiveSuitMod.MOD_ID, "emission"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EmissionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT,
                    EmissionPayload::brightness,
                    EmissionPayload::new);

    public EmissionPayload {
        brightness = Math.max(0.0F, Math.min(1.0F, brightness));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
