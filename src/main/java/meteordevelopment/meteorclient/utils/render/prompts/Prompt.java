package meteordevelopment.meteorclient.utils.render.prompts;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorcompat.BugNotifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Meteor's modal prompts, shown through vanilla's {@link ConfirmScreen}. */
public abstract class Prompt<T> {
    private static final Set<String> DISMISSED = ConcurrentHashMap.newKeySet();

    protected final GuiTheme theme;
    protected final Screen parent;
    protected String title = "";
    protected final List<String> messages = new ArrayList<>();
    protected boolean dontShowAgainCheckboxVisible = true;
    protected String id;

    protected Prompt(GuiTheme theme, Screen parent) {
        this.theme = theme;
        this.parent = parent;
    }

    @SuppressWarnings("unchecked")
    private T self() {
        return (T) this;
    }

    public T title(String title) {
        this.title = title;
        return self();
    }

    public T message(String message) {
        messages.add(message);
        return self();
    }

    public T message(String message, Object... args) {
        messages.add(String.format(message, args));
        return self();
    }

    public T dontShowAgainCheckboxVisible(boolean visible) {
        dontShowAgainCheckboxVisible = visible;
        return self();
    }

    public T id(String id) {
        this.id = id;
        return self();
    }

    /** Remembers the prompt as dismissed so it is not shown again for the same id (this session only). */
    protected void dontShowAgain() {
        if (id != null) DISMISSED.add(id);
    }

    protected abstract ConfirmScreen build(Component title, Component message);

    final ConfirmScreen dialog(Component title, Component message, Runnable yes, Runnable no) {
        String dismissId = dontShowAgainCheckboxVisible ? id : null;
        class Response implements BooleanConsumer {
            ConfirmScreen screen;
            Checkbox remember;
            boolean handled;

            @Override public void accept(boolean confirmed) {
                var gui = Minecraft.getInstance().gui;
                if (handled || gui.screen() != screen) return;
                handled = true;
                try {
                    var action = confirmed ? yes : no;
                    if (action == null) return; // Escape on a one-button prompt.
                    if (remember != null && remember.selected()) {
                        if (dismissId.equals(id)) dontShowAgain();
                        else DISMISSED.add(dismissId);
                    }
                    action.run();
                } catch (Throwable error) {
                    BugNotifier.report("Prompt / " + Prompt.this.getClass().getSimpleName(), error);
                } finally {
                    if (gui.screen() == screen) close();
                }
            }
        }

        var response = new Response();
        response.screen = new ConfirmScreen(response, title, message) {
            @Override protected void addAdditionalText() {
                if (dismissId == null) return;
                var label = Component.translatable("multiplayerWarning.check");
                response.remember = layout.addChild(Checkbox.builder(label, font).build());
            }

            @Override protected void addButtons(LinearLayout buttons) {
                if (no != null) {
                    super.addButtons(buttons);
                } else {
                    // Vanilla's delay timer updates both references.
                    var ok = Button.builder(CommonComponents.GUI_OK, b -> callback.accept(true)).build();
                    yesButton = noButton = buttons.addChild(ok);
                }
            }

            @Override public void onClose() { callback.accept(false); }
        };
        return response.screen;
    }

    /** Direct requests for the legacy screen use the same native dialog as show(). */
    public class PromptScreen extends WindowScreen {
        protected WCheckbox dontShowAgainCheckbox;
        protected WHorizontalList list;

        public PromptScreen(GuiTheme theme) {
            super(theme, Prompt.this.title);
            parent = Prompt.this.parent;
        }

        @Override public void initWidgets() {
            if (minecraft != null && minecraft.gui.screen() == this) {
                if (!Prompt.this.show()) Prompt.this.close();
            } else {
                for (var message : messages) add(theme.label(message)).expandX();
                list = add(theme.horizontalList()).expandX().widget();
                list.add(theme.button("Open")).widget().action = Prompt.this::show;
            }
        }
    }

    public boolean show() {
        if (id != null && DISMISSED.contains(id)) return false;
        Minecraft mc = Minecraft.getInstance();
        Component t = Component.literal(title);
        Component m = Component.literal(String.join("\n", messages));
        mc.execute(() -> mc.gui.setScreen(build(t, m)));
        return true;
    }

    protected void close() {
        Minecraft.getInstance().gui.setScreen(parent);
    }
}
