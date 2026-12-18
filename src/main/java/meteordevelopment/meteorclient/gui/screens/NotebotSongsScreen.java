package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.Notebot;

public class NotebotSongsScreen extends WindowScreen {
    public NotebotSongsScreen(GuiTheme theme) { super(theme, "Notebot"); }
    @Override public void initWidgets() {
        add(Modules.get().get(Notebot.class).getWidget(theme)).expandX();
    }
}
