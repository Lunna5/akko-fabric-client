package dev.lunna.akko.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lunna.akko.AkkoClient;
import dev.lunna.akko.client.protocol.KeyPayload;
import dev.lunna.akko.client.screen.AkkoScreen;
import dev.lunna.mcef.MCEF;
import dev.lunna.mcef.MCEFDownloadManager;
import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.cef.CefApp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AkkoClientClient implements ClientModInitializer {
    private static final Minecraft client = Minecraft.getInstance();
    private static final Logger log = LoggerFactory.getLogger(AkkoClientClient.class);

    KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(AkkoClient.MOD_ID, "akko_client_category"));

    KeyMapping openAkkoMenuKeybind = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.akko.open_menu", InputConstants.Type.KEYSYM, InputConstants.KEY_J, this.CATEGORY));

    @Override
    public void onInitializeClient() {
        MCEFDownloadManager downloadManager;

        try {
            downloadManager = MCEF.INSTANCE.newResourceManager();
        } catch (Exception e) {
            log.error("Failed to initialize MCEF download manager", e);
            return;
        }

        try {
            if (downloadManager.requiresDownload()) {
                downloadManager.downloadJcef();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        PayloadTypeRegistry.serverboundPlay().register(KeyPayload.TYPE, KeyPayload.CODEC);

        log.info(
                "Platform directory: {}", downloadManager.getPlatformDirectory().getAbsolutePath());

        MCEF.INSTANCE.initialize();
        log.info("CEF Version: {}", CefApp.getInstance().getVersion().getCefVersion());
        ClientTickEvents.START_CLIENT_TICK.register(client -> onTick());
    }

    public void onTick() {
        if (MCEF.INSTANCE.isInitialized()) {
            try {
                MCEF.INSTANCE.getApp().getHandle().N_DoMessageLoopWork();
            } catch (Exception e) {
                log.error("Error while processing MCEF message loop work", e);
            }
        }

        if (openAkkoMenuKeybind.consumeClick()) {
            client.gui.setScreen(new AkkoScreen(Component.literal("Akko Client")));
        }
    }
}
