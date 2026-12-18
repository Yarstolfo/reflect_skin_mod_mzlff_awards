package lv.reflective.suit.network;

import lv.reflective.suit.ReflectiveSuitMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record EmissionPayload(float emission) implements CustomPacketPayload {
    public static final Type<EmissionPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(ReflectiveSuitMod.MOD_ID, "emission"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EmissionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT,
                    EmissionPayload::emission,
                    EmissionPayload::new);

    public EmissionPayload {
        emission = Math.max(0.0F, Math.min(1.0F, emission));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
