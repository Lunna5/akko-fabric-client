package dev.lunna.akko.client.protocol;

import dev.lunna.akko.AkkoClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AkkoUrlRequestPayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AkkoUrlRequestPayload> TYPE =
            new CustomPacketPayload.Type<>(AkkoClient.id("url"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AkkoUrlRequestPayload> CODEC =
            StreamCodec.of((buf, value) -> {}, buf -> new AkkoUrlRequestPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
