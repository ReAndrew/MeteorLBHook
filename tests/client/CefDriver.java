package test.mcl;

import net.ccbluex.liquidbounce.cef.browser.CefBackedBrowser;
import net.ccbluex.liquidbounce.integration.screen.ScreenManager;
import net.ccbluex.liquidbounce.integration.screen.impl.CustomStandaloneMinecraftScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/** Runs the theme test on the main in-game Chromium page. No remote debugging port. */
final class CefDriver {
    private static final Path REQUEST = Path.of("cef.request");
    private static final Path RESPONSE = Path.of("cef.response");
    private static CompletableFuture<String> pending;
    private static int sequence;
    private static String marker;
    private static String readinessCheck;

    static boolean enabled() {
        return "cef".equals(System.getenv("LB_BROWSER_BACKEND"));
    }

    static void tick(Minecraft mc) throws IOException {
        var main = mc.gui.screen() instanceof CustomStandaloneMinecraftScreen cached
                ? cached.getBrowser() : ScreenManager.INSTANCE.getMainBrowser();
        if (!(main instanceof CefBackedBrowser page) || !page.isInitialized()) return;
        var api = page.getBrowserApi$net_ccbluex_liquidbounce_cef();
        if (api.isLoading()) return;
        if (pending != null) {
            if (pending.isDone()) {
                String output = pending.join();
                if (marker != null) {
                    int at = output.indexOf(marker);
                    if (at < 0) {
                        // A navigation can discard the first document and its response marker.
                        // Only the read-only panel check can run again. Never replay a click.
                        if (readinessCheck != null) api.executeJavaScript(readinessCheck, "mcl-test.js", 1);
                        pending = new CompletableFuture<>();
                        api.getSource(pending::complete);
                        return;
                    }
                    int start = at + marker.length();
                    output = URLDecoder.decode(output.substring(start, output.indexOf('"', start)), StandardCharsets.UTF_8);
                    marker = null;
                    readinessCheck = null;
                }
                Path file = Files.writeString(Path.of("cef.tmp"), output);
                Files.move(file, RESPONSE);
                pending = null;
            }
            return;
        }
        if (!Files.exists(REQUEST)) return;
        String input = Files.readString(REQUEST);
        Files.delete(REQUEST);
        if (input.equals("clickgui-quick") || input.equals("clickgui-rpc") || input.equals("clickgui-hontun")
                || input.equals("clickgui-hud") || input.equals("clickgui-walker") || input.equals("clickgui-error")) {
            var saved = new CompletableFuture<String>();
            pending = saved;
            Screenshot.grab(mc.gameDirectory, input + ".png", mc.gameRenderer.mainRenderTarget(),
                    1, component -> saved.complete("{}"));
        } else {
            // This JCEF build exposes executeJavaScript and getSource, but no native DevTools observer.
            boolean checking = input.startsWith("probe:");
            if (checking) input = input.substring("probe:".length());
            marker = "data-mcl-test=\"" + (++sequence) + ":";
            String script = """
                    (() => {
                        let response;
                        try { response = {result: {value: %s}}; }
                        catch (e) { response = {exceptionDetails: String(e)}; }
                        document.documentElement.setAttribute('data-mcl-test',
                            '%d:' + encodeURIComponent(JSON.stringify(response)));
                    })();
                    """.formatted(input, sequence);
            if (checking) readinessCheck = script;
            api.executeJavaScript(script, "mcl-test.js", 1);
            pending = new CompletableFuture<>();
            api.getSource(pending::complete);
        }
    }
}
