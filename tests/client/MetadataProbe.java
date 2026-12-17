package test.mcl;

import com.sun.net.httpserver.HttpServer;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.AddonManager;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import meteordevelopment.meteorclient.utils.network.Http;
import meteordevelopment.meteorclient.utils.player.TitleScreenCredits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/** Use the test add-on's metadata and an HTTP echo server inside the private network namespace. */
final class MetadataProbe {
    static void checkModuleOwner(ClientProbe owner) {
        var broken = new MeteorAddon() {
            int calls;
            @Override public void onInitialize() {}
            @Override public String getPackage() {
                calls++;
                throw new NullPointerException("test package");
            }
        };
        broken.name = "MCL_EXPECTED_Package";
        AddonManager.ADDONS.addFirst(broken);
        try {
            var module = new Module(StandIns.CATEGORY, "module-owner-fixture", "Test") {};
            if (module.addon != owner || AddonManager.getAddonFor(module) != owner || broken.calls != 1)
                throw new AssertionError("Broken add-on interfered with another module");
        } finally {
            AddonManager.ADDONS.remove(broken);
        }
        MeteorClient.LOG.info("MCL TEST isolated add-on package lookup passed");
    }

    static void check(Minecraft mc, ClientProbe addon) throws IOException {
        int index = AddonManager.ADDONS.indexOf(addon);
        var rows = new ArrayList<String>();
        var graphics = new GuiGraphicsExtractor(mc, new GuiRenderState(), 0, 0) {
            @Override public void text(Font font, Component text, int x, int y, int color) { rows.add(text.getString()); }
        };
        int x = mc.gui.screen().width - 4, y = 3 + index * (mc.font.lineHeight + 2);
        TitleScreenCredits.render(graphics);
        if (index < 0 || !rows.get(index).equals(addon.name) || !TitleScreenCredits.onClicked(x, y))
            throw new AssertionError("credit name");
        rows.clear();
        TitleScreenCredits.render(graphics);
        if (!rows.get(index).equals(addon.name + " (Test author)") || !TitleScreenCredits.onClicked(x, y))
            throw new AssertionError("expanded credit");

        var local = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        local.createContext("/echo", request -> {
            try (request) {
                var body = new String(request.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                byte[] answer = (request.getRequestMethod() + body).getBytes(StandardCharsets.UTF_8);
                request.sendResponseHeaders(200, answer.length);
                request.getResponseBody().write(answer);
            }
        });
        local.start();
        try {
            String url = "http://127.0.0.1:" + local.getAddress().getPort() + "/echo";
            if (!"GET".equals(Http.get(url).sendString()) || !"POSTтест".equals(Http.post(url).bodyString("тест").sendString()))
                throw new AssertionError("Meteor Http methods");
        } finally {
            local.stop(0);
        }
        MeteorClient.LOG.info("MCL TEST local add-on credits and HTTP methods passed");
    }
}
