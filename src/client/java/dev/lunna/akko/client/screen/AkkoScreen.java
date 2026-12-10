package dev.lunna.akko.client.screen;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.lunna.akko.client.AkkoClientClient;
import dev.lunna.mcef.MCEF;
import dev.lunna.mcef.MCEFAccelerationSupport;
import dev.lunna.mcef.MCEFPlatform;
import dev.lunna.mcef.cef.MCEFBrowser;
import dev.lunna.mcef.cef.MCEFBrowserSettings;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AkkoScreen extends Screen {
    private static final int BROWSER_DRAW_OFFSET = 20;
    private static final Logger log = LoggerFactory.getLogger(AkkoScreen.class);
    private final Minecraft client = Minecraft.getInstance();

    private static final RenderPipeline GUI_TEXTURED_BGRA = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("akko-client", "pipeline/gui_textured_bgra"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("akko-client", "core/position_tex_color_bgra"))
            .build();

    public AkkoScreen(Component title) {
        super(title);
    }

    private int mouseX(double x) {
        return (int) ((x - BROWSER_DRAW_OFFSET) * minecraft.getWindow().getGuiScale());
    }

    private int mouseY(double y) {
        return (int) ((y - BROWSER_DRAW_OFFSET) * minecraft.getWindow().getGuiScale());
    }

    private int scaleX(double x) {
        return (int) ((x - BROWSER_DRAW_OFFSET * 2) * minecraft.getWindow().getGuiScale());
    }

    private int scaleY(double y) {
        return (int) ((y - BROWSER_DRAW_OFFSET * 2) * minecraft.getWindow().getGuiScale());
    }

    private void resizeBrowser() {
        if (width > 100 && height > 100) {
            int finalWidth = scaleX(width);
            int finalHeight = scaleY(height);

            if (finalWidth > 0 && finalHeight > 0) {
                AkkoClientClient.INSTANCE.getBrowser().resize(finalWidth, finalHeight);
            }
        }
    }

    @Override
    protected void init() {
        MCEFBrowser browser = AkkoClientClient.INSTANCE.getBrowser();
        super.init();

        if (browser == null) {
            if (AkkoClientClient.INSTANCE.getUrl() == null) {
                log.info("URL is null, cannot initialize browser.");
                return;
            }

            String url = AkkoClientClient.INSTANCE.getUrl();
            boolean transparent = true;
            boolean accelerated = shouldUseHardwareAcceleration();
            log.info("Creating MCEF browser (hardware acceleration: {})", accelerated);
            MCEFBrowserSettings settings = new MCEFBrowserSettings(60, accelerated);
            browser = MCEF.INSTANCE.createBrowser(url, transparent, settings, null);
            AkkoClientClient.INSTANCE.setBrowser(browser);
            resizeBrowser();
        } else {
            resizeBrowser();
        }
    }

    private static boolean shouldUseHardwareAcceleration() {
        if (!MCEFAccelerationSupport.getAccelerationSupport().isSupported()) {
            return false;
        }

        if (MCEFPlatform.getPlatform().isLinux() && isNvidiaGpu()) {
            log.info("Disabling MCEF shared texture acceleration on Linux NVIDIA (unsupported DMA-BUF OSR)");
            return false;
        }

        return true;
    }

    private static boolean isNvidiaGpu() {
        try {
            String vendor = GL11.glGetString(GL11.GL_VENDOR);
            String renderer = GL11.glGetString(GL11.GL_RENDERER);
            String combined = ((vendor == null ? "" : vendor) + " " + (renderer == null ? "" : renderer))
                    .toLowerCase(Locale.ROOT);
            return combined.contains("nvidia") || combined.contains("geforce") || combined.contains("quadro");
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        MCEFBrowser browser = AkkoClientClient.INSTANCE.getBrowser();

        super.extractRenderState(graphics, mouseX, mouseY, a);

        if (browser == null && AkkoClientClient.INSTANCE.getUrl() == null) {
            graphics.text(minecraft.font, "No URL provided by the server", width / 2, height / 2, 0xFFFFFFFF);
            return;
        }

        if (!browser.isTextureReady()) {
            graphics.text(minecraft.font, "Loading...", width / 2, height / 2, 0xFFFFFFFF);
            return;
        }

        int x = BROWSER_DRAW_OFFSET;
        int y = BROWSER_DRAW_OFFSET;
        int drawWidth = this.width - (BROWSER_DRAW_OFFSET * 2);
        int drawHeight = this.height - (BROWSER_DRAW_OFFSET * 2);

        RenderPipeline pipeline =
                browser.getRenderer().isBGRA() ? GUI_TEXTURED_BGRA : RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;

        graphics.blit(
                pipeline,
                browser.getRenderer().getIdentifier(),
                x,
                y,
                0,
                0,
                drawWidth,
                drawHeight,
                drawWidth,
                drawHeight);
    }

    @Override
    public void onClose() {
        super.onClose();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        resizeBrowser();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MCEFBrowser browser = AkkoClientClient.INSTANCE.getBrowser();
        browser.sendMousePress(mouseX(event.x()), mouseY(event.y()), event.button());
        browser.setFocus(true);
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        MCEFBrowser browser = AkkoClientClient.INSTANCE.getBrowser();
        browser.sendMouseRelease(mouseX(event.x()), mouseY(event.y()), event.button());
        browser.setFocus(true);
        return super.mouseReleased(event);
    }

    @Override
    public void mouseMoved(double x, double y) {
        MCEFBrowser browser = AkkoClientClient.INSTANCE.getBrowser();
        browser.sendMouseMove(mouseX(x), mouseY(y));
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        MCEFBrowser browser = AkkoClientClient.INSTANCE.getBrowser();
        browser.sendMouseMove(mouseX(event.x()), mouseY(event.y()));
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        double scrollAmount = scrollY > 0 ? 1 : -1;

        AkkoClientClient.INSTANCE.getBrowser().sendMouseWheel(mouseX(x), mouseY(y), scrollAmount);
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        AkkoClientClient.INSTANCE.getBrowser().sendKeyPress(event.key(), event.keycode(), event.modifiers());
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        AkkoClientClient.INSTANCE.getBrowser().sendKeyRelease(event.key(), event.keycode(), event.modifiers());
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (event.codepoint() == (char) 0) return false;
        AkkoClientClient.INSTANCE.getBrowser().sendKeyTyped(event.codepoint());
        return super.charTyped(event);
    }
}
