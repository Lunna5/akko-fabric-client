package dev.lunna.akko.client.protocol;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.callback.CefQueryCallback;
import org.cef.handler.CefMessageRouterHandlerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KeyMessageListener extends CefMessageRouterHandlerAdapter {
    private static final Logger log = LoggerFactory.getLogger(KeyMessageListener.class);

    @Override
    public boolean onQuery(
            CefBrowser browser,
            CefFrame frame,
            long queryId,
            String request,
            boolean persistent,
            CefQueryCallback callback) {
        if (request.startsWith("akko://key/")) {
            String key = request.substring("akko://key/".length());
            log.info("Key event received: {}", key);
            sendKeyToServer(key);

            callback.success("");
        }

        return true;
    }

    public void sendKeyToServer(String key) {
        if (ClientPlayNetworking.canSend(KeyPayload.TYPE)) {
            ClientPlayNetworking.send(new KeyPayload(key));
            log.info("Sent key event to server: {}", key);
        } else {
            log.warn("Cannot send key event to server: {}", key);
        }
    }
}
