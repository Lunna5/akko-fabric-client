package dev.lunna.akko.client.cef;

import com.mojang.serialization.Codec;
import dev.lunna.akko.AkkoClient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.nio.charset.StandardCharsets;

public record KeyPayload(String key) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<KeyPayload> TYPE = new Type<>(AkkoClient.id("key"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KeyPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeBytes(value.key().getBytes(StandardCharsets.UTF_8));
            },
            buf -> {
                byte[] bytes = new byte[buf.readableBytes()];
                buf.readBytes(bytes);
                return new KeyPayload(new String(bytes, StandardCharsets.UTF_8));
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}