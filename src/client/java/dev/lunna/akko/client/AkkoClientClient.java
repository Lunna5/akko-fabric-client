package dev.lunna.akko.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lunna.akko.AkkoClient;
import dev.lunna.akko.client.protocol.AkkoUrlRequestPayload;
import dev.lunna.akko.client.protocol.AkkoUrlResponseListener;
import dev.lunna.akko.client.protocol.AkkoUrlResponsePayload;
import dev.lunna.akko.client.protocol.KeyPayload;
import dev.lunna.akko.client.screen.AkkoScreen;
import dev.lunna.mcef.MCEF;
import dev.lunna.mcef.MCEFDownloadManager;
import dev.lunna.mcef.cef.MCEFBrowser;
import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.cef.CefApp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AkkoClientClient implements ClientModInitializer {
    public static AkkoClientClient INSTANCE;
    private static final Minecraft client = Minecraft.getInstance();
    private static final Logger log = LoggerFactory.getLogger(AkkoClientClient.class);
    private String url;
    private MCEFBrowser browser;

    KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(AkkoClient.MOD_ID, "akko_client_category"));

    KeyMapping openAkkoMenuKeybind = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.akko.open_menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, this.CATEGORY));

    @Override
    public void onInitializeClient() {
        INSTANCE = this;
        MCEFDownloadManager downloadManager;

        try {
            MCEF.INSTANCE.getSettings().setReleaseTag("1.0.3");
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
        PayloadTypeRegistry.serverboundPlay().register(AkkoUrlRequestPayload.TYPE, AkkoUrlRequestPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AkkoUrlResponsePayload.TYPE, AkkoUrlResponsePayload.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(AkkoUrlResponsePayload.TYPE, new AkkoUrlResponseListener());

        log.info(
                "Platform directory: {}", downloadManager.getPlatformDirectory().getAbsolutePath());

        MCEF.INSTANCE.initialize();
        log.info("CEF Version: {}", CefApp.getInstance().getVersion().getCefVersion());

        org.cef.browser.CefMessageRouter.CefMessageRouterConfig config =
                new org.cef.browser.CefMessageRouter.CefMessageRouterConfig("cefQuery", "cefQueryCancel");
        org.cef.browser.CefMessageRouter msgRouter = org.cef.browser.CefMessageRouter.create(config);
        msgRouter.addHandler(new dev.lunna.akko.client.protocol.KeyMessageListener(), true);
        MCEF.INSTANCE.getClient().getHandle().addMessageRouter(msgRouter);

        ClientTickEvents.START_CLIENT_TICK.register(client -> onTick());

        ClientPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            url = null;
            if (browser != null) {
                client.execute(() -> {
                    try {
                        browser.close();
                        browser = null;
                        url = null;
                    } catch (Exception e) {
                        log.error("Error while closing MCEF browser", e);
                        log.error(e.getMessage());
                    }
                });
            }
        });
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
            if (url == null) {
                if (ClientPlayNetworking.canSend(AkkoUrlRequestPayload.TYPE)) {
                    ClientPlayNetworking.send(new AkkoUrlRequestPayload());
                } else {
                    log.error("Cannot send Akko URL request to server, networking channel not available");
                }
            } else {
                client.gui.setScreen(new AkkoScreen(Component.literal("Akko Client")));
            }
        }
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
        if (browser != null) {
            browser.loadURL(url);
        }
    }

    public MCEFBrowser getBrowser() {
        return browser;
    }

    public void setBrowser(MCEFBrowser browser) {
        this.browser = browser;
    }
}
