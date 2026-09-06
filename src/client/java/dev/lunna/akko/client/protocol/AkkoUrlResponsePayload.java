package dev.lunna.akko.client.protocol;

import dev.lunna.akko.AkkoClient;
import java.nio.charset.StandardCharsets;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AkkoUrlResponsePayload(String url) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AkkoUrlResponsePayload> TYPE =
            new CustomPacketPayload.Type<>(AkkoClient.id("url"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AkkoUrlResponsePayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeBytes(value.url().getBytes(StandardCharsets.UTF_8));
            },
            buf -> {
                byte[] data = new byte[buf.readableBytes()];
                buf.readBytes(data);
                return new AkkoUrlResponsePayload(new String(data, StandardCharsets.UTF_8));
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
