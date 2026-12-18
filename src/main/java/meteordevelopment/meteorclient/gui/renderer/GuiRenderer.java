package meteordevelopment.meteorclient.gui.renderer;

import it.unimi.dsi.fastutil.Stack;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.operations.TextOperation;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.Texture;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.utils.misc.Pool;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The LB theme owns the screen. A resource handle also gives icon-only actions a readable name. */
public class GuiRenderer {
    private static final Map<Identifier, GuiTexture> icons = new ConcurrentHashMap<>();
    // Optional atlas for regions supplied by add-ons. Native icons use individual LB/MC resources.
    private static Texture TEXTURE;
    public static GuiTexture CIRCLE, TRIANGLE, EDIT, RESET, FAVORITE_NO, FAVORITE_YES, COPY, PASTE;
    public GuiTheme theme;
    public String tooltip, lastTooltip;
    public WWidget tooltipWidget;

    private GuiGraphicsExtractor graphics, previous;
    private final Renderer2D r = new Renderer2D(false);
    private final Renderer2D rTex = new Renderer2D(true);
    private final Stack<Scissor> scissorStack = new ObjectArrayList<>();
    private final List<TextOperation> texts = new ObjectArrayList<>();
    private final Pool<TextOperation> textPool = new Pool<>(TextOperation::new);
    private final ArrayDeque<Runnable> tasks = new ArrayDeque<>();

    static { init(); }

    public static GuiTexture addTexture(Identifier id) {
        return icons.computeIfAbsent(id, GuiTexture::new);
    }

    private static GuiTexture icon(String name) {
        return addTexture(Identifier.fromNamespaceAndPath("meteor-client", "textures/icons/gui/" + name + ".png"));
    }

    public static void init() {
        CIRCLE = icon("circle");
        TRIANGLE = icon("triangle");
        EDIT = icon("edit");
        RESET = icon("reset");
        FAVORITE_NO = icon("favorite_no");
        FAVORITE_YES = icon("favorite_yes");
        COPY = icon("copy");
        PASTE = icon("paste");
    }

    public void begin(GuiGraphicsExtractor target) {
        previous = Renderer2D.graphics;
        Renderer2D.graphics = graphics = target;
        beginRender();
    }

    public void end() {
        if (graphics == null) return;
        try {
            while (!scissorStack.isEmpty()) scissorEnd();
            endRender();
            if (!tasks.isEmpty()) {
                beginRender();
                while (!tasks.isEmpty()) tasks.removeFirst().run();
                endRender();
            }
        } finally {
            while (!scissorStack.isEmpty()) scissorStack.pop().pop();
            texts.clear();
            tasks.clear();
            Renderer2D.graphics = previous;
            previous = graphics = null;
        }
    }

    public void beginRender() { r.begin(); }
    public void endRender() { endRender(null); }
    public void endRender(Scissor area) {
        if (area != null) area.push();
        try {
            r.render();
            if (texts.isEmpty()) return;
            var font = font();
            for (var text : texts) {
                font.begin(graphics, text.title ? GuiTheme.TITLE_TEXT_SCALE : 1);
                try { text.run(textPool); }
                finally { font.end(); }
            }
        } finally {
            texts.clear();
            if (area != null) area.pop();
        }
    }

    // LB captures the current scissor when it accepts a batch. Flush before changing it.
    public void scissorStart(double x, double y, double width, double height) {
        if (graphics == null) return;
        endRender();
        var area = new Scissor().set(x, y, width, height);
        area.push();
        scissorStack.push(area);
        beginRender();
    }
    public void scissorEnd() {
        if (scissorStack.isEmpty()) return;
        var area = scissorStack.pop();
        try {
            endRender();
            if (!area.postTasks.isEmpty()) {
                beginRender();
                area.postTasks.forEach(Runnable::run);
                endRender();
            }
        } finally {
            area.pop();
            beginRender();
        }
    }
    public void tooltip(String text) { tooltip = text; }
    public boolean renderTooltip(GuiGraphicsExtractor target, double x, double y, double delta) {
        if (tooltip == null || tooltip.isBlank()) return false;
        target.setTooltipForNextFrame(Component.literal(tooltip), (int)x, (int)y);
        lastTooltip = tooltip;
        tooltip = null;
        return true;
    }
    public void setAlpha(double alpha) { r.setAlpha(alpha); rTex.setAlpha(alpha); }
    public void quad(double x, double y, double w, double h, Color a, Color b, Color c, Color d) {
        r.quad(x, y, w, h, a, b, c, d);
    }
    public void quad(double x, double y, double w, double h, Color left, Color right) {
        quad(x, y, w, h, left, right, right, left);
    }
    public void quad(double x, double y, double w, double h, Color color) { r.quad(x, y, w, h, color); }
    public void quad(WWidget widget, Color color) { quad(widget.x, widget.y, widget.width, widget.height, color); }
    public void fill(WWidget widget, Color color) { quad(widget, color); }
    public void quad(double x, double y, double w, double h, GuiTexture icon, Color color) {
        rotatedQuad(x, y, w, h, 0, icon, color);
    }
    public void rotatedQuad(double x, double y, double w, double h, double rotation, GuiTexture icon, Color color) {
        if (graphics == null || icon == null) return;
        var image = icon.resource == null ? (icon.atlas() == null ? TEXTURE : icon.atlas()) : Minecraft.getInstance().getTextureManager().getTexture(icon.resource);
        var region = icon.get(w, h);
        if (image == null || region == null) return;
        r.render();
        r.begin();
        rTex.begin();
        rTex.texQuad(x, y, w, h, rotation, region, color);
        rTex.render(image.getTextureView(), image.getSampler());
    }
    public void triangle(double x1, double y1, double x2, double y2, double x3, double y3, Color color) {
        r.triangle(x1, y1, x2, y2, x3, y3, color);
    }
    private TextRenderer font() { return theme == null ? TextRenderer.get() : theme.textRenderer(); }
    public void text(String text, double x, double y, Color color, boolean title) {
        if (graphics == null) return;
        var op = textPool.get().set(text, font(), title);
        op.set(x, y, color);
        texts.add(op);
    }
    public void texture(double x, double y, double w, double h, double rotation, Texture texture) {
        if (graphics == null || texture == null) return;
        r.render();
        r.begin();
        rTex.begin();
        rTex.texQuad(x, y, w, h, rotation, 0, 0, 1, 1, new Color(255, 255, 255));
        rTex.render(texture.getTextureView(), texture.getSampler());
    }
    public void item(ItemStack stack, int x, int y, float scale, boolean overlay) {
        if (graphics == null) return;
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x, y);
            pose.scale(scale);
            graphics.item(stack, 0, 0);
            if (overlay) graphics.itemDecorations(Minecraft.getInstance().font, stack, 0, 0);
        } finally { pose.popMatrix(); }
    }
    public void post(Runnable task) {
        if (scissorStack.isEmpty()) tasks.addLast(task);
        else scissorStack.top().postTasks.add(task);
    }
    public void absolutePost(Runnable task) { tasks.addLast(task); }
}
