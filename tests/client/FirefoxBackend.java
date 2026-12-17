package test.mcl;

import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import net.ccbluex.liquidbounce.integration.backend.BrowserBackend;
import net.ccbluex.liquidbounce.integration.backend.BrowserBackendManager;
import net.ccbluex.liquidbounce.integration.backend.BrowserBackendProvider;
import net.ccbluex.liquidbounce.integration.backend.BrowserTexture;
import net.ccbluex.liquidbounce.integration.backend.browser.Browser;
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserSettings;
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserState;
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserViewport;
import net.ccbluex.liquidbounce.integration.backend.input.InputAcceptor;
import net.ccbluex.liquidbounce.integration.task.TaskManager;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Run LB's integration page in the sandbox's WebDriver, keeping the normal virtual screen events. */
final class FirefoxBackend implements BrowserBackend {
    private final List<Browser> pages = new ArrayList<>();

    static void register() {
        BrowserBackendManager.INSTANCE.registerBackend(new BrowserBackendProvider("test-firefox",
                "Firefox", "Test browser", false, FirefoxBackend::new));
    }

    public boolean isInitialized() { return true; }
    public boolean getSupportsIncognito() { return false; }
    public List<Browser> getBrowsers() { return pages; }
    public void makeDependenciesAvailable(TaskManager tasks, Function0<Unit> ready) { ready.invoke(); }
    public void start() {}
    public void stop() { pages.clear(); }
    public void update() {}

    public Browser createBrowser(String url, BrowserViewport viewport, BrowserSettings settings, short priority,
                                 boolean incognito, InputAcceptor input) {
        var page = new Page();
        page.setPriority(priority);
        page.setViewport(viewport);
        pages.add(page);
        page.setUrl(url);
        return page;
    }

    private final class Page implements Browser {
        private String url;
        private short priority;
        private boolean visible = true;
        private BrowserViewport viewport;
        private final boolean main = pages.isEmpty();

        public boolean isInitialized() { return true; }
        public boolean isIncognito() { return false; }
        public BrowserState getState() {
            if (Files.exists(Path.of("theme.failed"))) return new BrowserState.Failure(-1, "WebDriver failed", "");
            if (main && Files.exists(Path.of("firefox.ready"))) return new BrowserState.Success(200);
            return main ? BrowserState.Loading.INSTANCE : BrowserState.Stateless.INSTANCE;
        }
        public BrowserViewport getViewport() { return viewport; }
        public void setViewport(BrowserViewport value) { viewport = value; }
        public boolean getVisible() { return visible; }
        public void setVisible(boolean value) { visible = value; }
        public short getPriority() { return priority; }
        public void setPriority(short value) { priority = value; }
        public String getUrl() { return url; }
        public void setUrl(String value) {
            url = value;
            if (main && !Files.exists(Path.of("firefox.ready"))) {
                try { Files.writeString(Path.of("firefox.url"), url); }
                catch (IOException e) { throw new UncheckedIOException(e); }
            }
        }
        public BrowserTexture getTexture() { return null; }
        public void forceReload() { reload(); }
        public void reload() {
            if (main && Files.exists(Path.of("firefox.ready"))) {
                try { Files.writeString(Path.of("firefox.reload"), ""); }
                catch (IOException e) { throw new UncheckedIOException(e); }
            } else setUrl(url);
        }
        public void goForward() {}
        public void goBack() {}
        public void update(int width, int height) {}
        public void invalidate() {}
        public void close() { pages.remove(this); }
    }
}
