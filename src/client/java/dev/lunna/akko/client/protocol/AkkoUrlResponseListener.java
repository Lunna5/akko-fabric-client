package dev.lunna.akko.client.protocol;

import dev.lunna.akko.client.AkkoClientClient;
import dev.lunna.akko.client.screen.AkkoScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AkkoUrlResponseListener implements ClientPlayNetworking.PlayPayloadHandler<AkkoUrlResponsePayload> {
    private static final Logger log = LoggerFactory.getLogger(AkkoUrlResponseListener.class);

    @Override
    public void receive(AkkoUrlResponsePayload payload, ClientPlayNetworking.Context context) {
        if (payload.url() == null || payload.url().isEmpty()) {
            log.error("Received empty URL from server");
            return;
        }

        if (AkkoClientClient.INSTANCE.getUrl() == null) {
            AkkoClientClient.INSTANCE.setUrl(payload.url());
            Minecraft.getInstance().gui.setScreen(new AkkoScreen(Component.literal("Akko Client")));
        } else {
            AkkoClientClient.INSTANCE.setUrl(payload.url());
        }
    }
}
