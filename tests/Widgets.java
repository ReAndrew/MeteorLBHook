import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.DefaultSettingsWidgetFactory;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.LongSetting;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WMultiLabel;
import meteordevelopment.meteorclient.gui.widgets.input.WDropdown;
import meteordevelopment.meteorclient.gui.widgets.input.WSlider;
import meteordevelopment.meteorclient.systems.accounts.types.SessionAccount;
import meteordevelopment.meteorclient.systems.accounts.Accounts;
import meteordevelopment.meteorclient.systems.proxies.Proxies;
import meteordevelopment.meteorclient.systems.proxies.Proxy;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.ccbluex.liquidbounce.utils.input.InputBind;
import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorcompat.WidgetBridge;
import net.ccbluex.liquidbounce.config.types.Value;

class Widgets {
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        for (var dimension : meteordevelopment.meteorclient.utils.world.Dimension.values()) {
            assert dimension.opposite().opposite() == dimension;
            assert dimension.toString().equals(dimension.name()) && dimension.toIdentifier().startsWith("minecraft:");
        }
        for (var direction : meteordevelopment.meteorclient.utils.misc.HorizontalDirection.values()) {
            assert direction.opposite().opposite() == direction && direction.rotateLeft().rotateRight() == direction;
            assert meteordevelopment.meteorclient.utils.misc.HorizontalDirection.get(direction.yaw) == direction;
        }
        assert meteordevelopment.meteorclient.utils.entity.EntityAgeTest.Baby.negate()
                == meteordevelopment.meteorclient.utils.entity.EntityAgeTest.Adult;
        assert meteordevelopment.meteorclient.systems.hud.elements.TextHud.Shown.WhenTrue.toString().equals("When True");
        var chat = meteordevelopment.meteorclient.utils.player.ChatUtils.class;
        var format = chat.getDeclaredMethod("formatMsg", String.class, net.minecraft.ChatFormatting.class);
        format.setAccessible(true);
        var styled = (net.minecraft.network.chat.Component)format.invoke(null,
                "(highlight)(bold)MCL(default) 50% (underline)ok (ordinary)", net.minecraft.ChatFormatting.RED);
        assert styled.getString().equals("MCL 50% ok (ordinary)");
        var spans = styled.getSiblings();
        assert spans.size() == 3 && spans.getFirst().getStyle().isBold();
        assert spans.getFirst().getStyle().getColor().getValue() == 0xffffff;
        assert !spans.get(1).getStyle().isBold() && net.minecraft.network.chat.TextColor.RED.equals(spans.get(1).getStyle().getColor());
        assert spans.getLast().getStyle().isUnderlined();
        var prefix = meteordevelopment.meteorclient.utils.player.ChatUtils.getMeteorPrefix();
        prefix.getSiblings().clear();
        assert meteordevelopment.meteorclient.utils.player.ChatUtils.getMeteorPrefix().getString().equals("[Meteor] ");
        var packets = meteordevelopment.meteorclient.utils.network.PacketUtils.getPackets();
        assert !packets.isEmpty();
        assert packets.stream().allMatch(packet -> meteordevelopment.meteorclient.utils.network.PacketUtils
                .getPacket(packet.id()) != null);
        var family = meteordevelopment.meteorclient.renderer.Fonts.getFamily("Inter");
        for (var style : new String[] {"Regular", "Bold"}) {
            var face = family.get(meteordevelopment.meteorclient.renderer.text.FontInfo.Type.valueOf(style));
            meteordevelopment.meteorclient.renderer.Fonts.load(face);
            assert new meteordevelopment.meteorclient.settings.FontFaceSetting.Builder().name("font").build().get() == face;
            var file = face.readToDirectByteBuffer();
            assert file.isDirect() && file.remaining() >= 4 && file.order(java.nio.ByteOrder.BIG_ENDIAN).getInt(0) == 0x00010000;
        }
        meteordevelopment.meteorclient.renderer.Fonts.refresh();
        assert meteordevelopment.meteorclient.renderer.Fonts.DEFAULT_FONT.info.type()
                == meteordevelopment.meteorclient.renderer.text.FontInfo.Type.Regular;
        GuiThemes.init();
        GuiThemes.postInit();
        var theme = GuiThemes.get();
        var fonts = new Settings();
        var faceSetting = fonts.getDefaultGroup().add(new meteordevelopment.meteorclient.settings.FontFaceSetting.Builder()
                .name("font").build());
        var fontControl = (net.ccbluex.liquidbounce.config.types.list.ChoiceListValue<?>)
                WidgetBridge.group("Font", theme.settings(fonts), Runnable::run).getContainedValues()[0];
        assert java.util.Arrays.equals(fontControl.getChoicesStrings(), new String[]{"Inter-Regular", "Inter-Bold"});
        fontControl.setByString("Inter-Bold");
        assert faceSetting.get().info.type().name().equals("Bold");
        faceSetting.reset();
        assert fontControl.get().getTag().equals("Inter-Regular");
        var compat = (meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme) theme;
        assert compat.scale(2) == 2 && compat.accentColor.get() != null;
        assert compat.backgroundColor.get(true, false) != compat.backgroundColor.get();
        assert compat.textColor() == compat.textColor.get();
        var standalone = new meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme();
        var view = standalone.view();
        var nested = view.add(standalone.checkbox(true)).widget();
        view.height = 80;
        nested.height = 10;
        assert view.isWidgetInView(nested);
        nested.y = 100;
        assert !view.isWidgetInView(nested);
        assert theme.label("A\nB") instanceof WMultiLabel;
        assert theme.label("wrapped", 50.0) instanceof WMultiLabel;
        assert GuiThemes.getNames()[0].equals("LiquidBounce");
        var settings = new Settings();
        var distance = settings.getDefaultGroup().add(new DoubleSetting.Builder()
                .name("distance").defaultValue(4.0).min(0.0).build());
        var offset = settings.getDefaultGroup().add(new DoubleSetting.Builder()
                .name("offset").defaultValue(-1.0).build());
        var seed = settings.getDefaultGroup().add(new LongSetting.Builder()
                .name("seed").defaultValue(9_007_199_254_740_993L).build());
        var bounded = settings.getDefaultGroup().add(new LongSetting.Builder().name("bounded").range(12L, -8L).build());
        Value[] fields = WidgetBridge.group("Numbers", theme.settings(settings), Runnable::run).getContainedValues();
        assert fields.length == 4 && fields[0].isPersistent();
        assert fields[2].isPersistent() && fields[2].get().equals("9007199254740993");
        fields[2].set(" 9223372036854775807 ");
        assert seed.get() == Long.MAX_VALUE;
        var savedSeed = seed.toTag();
        assert seed.parse("-9223372036854775808") && fields[2].get().equals("-9223372036854775808");
        fields[2].set("9223372036854775808");
        fields[2].set("1.5");
        assert seed.get() == Long.MIN_VALUE && fields[2].get().equals("-9223372036854775808");
        seed.fromTag(savedSeed);
        assert seed.get() == Long.MAX_VALUE && fields[2].get().equals("9223372036854775807");
        seed.reset();
        assert fields[2].get().equals("9007199254740993");
        assert bounded.min == -8 && bounded.max == 12 && !bounded.set(13L);
        fields[3].set("-100");
        assert bounded.get() == -8L && fields[3].get().equals("-8");
        fields[0].set("1.0000000000000002");
        fields[0].set("NaN");
        fields[0].set("1e400");
        fields[0].set("-");
        assert distance.get() == Math.nextUp(1.0) && fields[0].get().equals("1.0000000000000002");
        fields[0].set("-2.0");
        assert distance.get() == 0.0;
        fields[1].set("-3.5e100");
        assert offset.get() == -3.5e100;
        var filtered = new DefaultSettingsWidgetFactory(theme).create(theme, settings, "Off");
        var matches = WidgetBridge.group("Filtered", filtered, Runnable::run).getContainedValues();
        assert matches.length == 1 && matches[0].getName().equals("offset");
        offset.set(2.125);
        assert fields[1].get().equals("2.125") && matches[0].get().equals("2.125");
        fields[1].set("5");
        assert matches[0].get().equals("5.0") && offset.get() == 5.0;
        offset.reset();
        assert fields[1].get().equals("-1.0") && matches[0].get().equals("-1.0");
        var changes = new int[1];
        var palette = new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("palette")
                .defaultValue(new meteordevelopment.meteorclient.utils.render.color.SettingColor(12, 34, 56)).build();
        palette.get().r = 89;
        assert palette.getDefaultValue().r == 12 && palette.wasChanged();
        palette.reset();
        assert palette.get().r == 12 && !palette.wasChanged();
        var lines = settings.getDefaultGroup().add(new StringListSetting.Builder().name("lines")
                .defaultValue("first").onChanged(value -> changes[0]++).build());
        Value[] firstPanel = WidgetBridge.group("Lines", theme.settings(settings, "lines"), Runnable::run).getContainedValues();
        Value[] otherPanel = WidgetBridge.group("Other", theme.settings(settings, "lines"), Runnable::run).getContainedValues();
        firstPanel[0].set(new java.util.ArrayList<>(java.util.List.of("edited")));
        assert changes[0] == 1 && otherPanel[0].get().equals(java.util.List.of("edited"));
        lines.get().add("another");
        lines.onChanged();
        assert changes[0] == 2 && firstPanel[0].get().equals(lines.get()) && otherPanel[0].get().equals(lines.get());
        assert firstPanel[0].get() != lines.get() && firstPanel[0].get() != otherPanel[0].get();
        var savedLines = lines.toTag();
        lines.reset();
        assert lines.get().equals(java.util.List.of("first")) && !lines.wasChanged();
        lines.fromTag(savedLines);
        assert changes[0] == 4 && lines.get().equals(java.util.List.of("edited", "another"));
        assert firstPanel[0].get().equals(lines.get()) && otherPanel[0].get().equals(lines.get());
        var flag = new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("flag")
                .defaultValue(false).onChanged(value -> changes[0]++).build();
        var savedFlag = flag.toTag();
        flag.set(true);
        flag.fromTag(savedFlag);
        assert !flag.get() && changes[0] == 6;
        var list = theme.verticalList();
        var table = list.add(theme.table()).expandX().widget();
        table.add(theme.label("Count"));
        var text = table.add(theme.textBox("2", (s,c) -> Character.isDigit(c))).widget();
        table.row();
        var box = table.add(theme.checkbox(false)).widget();
        var slider = list.add(theme.slider(1,0,10)).widget();
        var button = list.add(theme.button("Run")).widget();
        int[] calls = {0};
        button.action = () -> calls[0]++;
        list.add(theme.button("Run")).widget().action = button.action;
        var choice = list.add(theme.dropdown(new String[]{"One","Two"},"One")).widget();
        assert choice instanceof meteordevelopment.meteorclient.gui.themes.meteor.widgets.input.WMeteorDropdown;
        assert ((meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget)choice).theme() == theme;
        var copy = list.add(theme.button(GuiRenderer.COPY)).widget();
        copy.action = button.action;
        var reset = list.add(theme.button(GuiRenderer.RESET)).widget();
        reset.tooltip = "Reset settings";
        reset.action = button.action;
        var group = WidgetBridge.group("Test", list, Runnable::run);
        Value[] values = group.getContainedValues();
        assert values.length == 8;
        assert values[0].getName().equals("Count") && values[4].getName().equals("Run 2");
        for (var value: values) assert !value.isPersistent();
        values[0].set("42");
        values[0].set("xyz");
        assert text.get().equals("42");
        values[1].set(true);
        assert box.checked;
        values[2].set(3f);
        assert slider.get()==3;
        assert calls[0]==0;
        values[3].set(true);
        values[3].set(true);
        assert calls[0] == 1 && Boolean.TRUE.equals(values[3].get());
        values[3].set(false);
        assert calls[0]==2 && Boolean.FALSE.equals(values[3].get());
        assert values[5].getValueType().name().equals("CHOOSE");
        ((net.ccbluex.liquidbounce.config.types.list.ChoiceListValue<?>)values[5]).setByString("Two");
        assert choice.get().equals("Two");
        assert values[6].getName().equals("copy");
        assert values[7].getName().equals("Reset settings");
        values[7].set(true);
        assert calls[0] == 3;
        var custom = theme.verticalList();
        var range = custom.add(new WSlider(100, 2, 10) {}).widget();
        var menu = custom.add(new WDropdown<String>(new String[] {"A", "B"}, "A") {
            protected WDropdownRoot createRootWidget() { return new WDropdownRoot() {}; }
            protected WDropdownValue createValueWidget() { return new WDropdownValue() {}; }
        }).widget();
        var favorite = custom.add(theme.favorite(true)).widget();
        var plus = custom.add(theme.plus()).widget();
        var minus = custom.add(theme.minus()).widget();
        range.actionOnRelease = menu.action = favorite.action = plus.action = minus.action = button.action;
        Value[] controls = WidgetBridge.group("Custom", custom, Runnable::run).getContainedValues();
        assert range.get() == 10 && controls.length == 5;
        controls[0].set(7f);
        ((net.ccbluex.liquidbounce.config.types.list.ChoiceListValue<?>)controls[1]).setByString("B");
        controls[2].set(false);
        controls[3].set(true);
        controls[4].set(true);
        assert range.get() == 7 && menu.get().equals("B") && !favorite.checked;
        assert calls[0] == 8;
        var inputs = theme.verticalList();
        var keyboard = Keybind.fromKeys(InputConstants.KEY_G, InputConstants.MOD_CONTROL | InputConstants.MOD_SHIFT);
        var mouse = Keybind.fromButton(InputConstants.MOUSE_BUTTON_MIDDLE);
        inputs.add(theme.keybind(keyboard));
        inputs.add(theme.keybind(mouse));
        var integer = inputs.add(theme.intEdit(4, 0, 20, 0, 10)).widget();
        var decimal = inputs.add(theme.doubleEdit(0, -1, 1)).widget();
        var large = inputs.add(theme.longEdit(5, 0, Long.MAX_VALUE)).widget();
        integer.action = decimal.actionOnRelease = large.action = button.action;
        Value[] edits = WidgetBridge.group("Inputs", inputs, Runnable::run).getContainedValues();
        assert edits.length == 5;
        var first = (InputBind) edits[0].get();
        assert first.modifiers().equals(java.util.Set.of(InputBind.Modifier.CONTROL, InputBind.Modifier.SHIFT));
        assert ((InputBind) edits[1].get()).boundKey().getType() == InputConstants.Type.MOUSE;
        edits[0].set(edits[1].get());
        assert keyboard.equals(mouse);
        edits[1].set(first);
        assert mouse.key.equals(first.boundKey()) && mouse.hasMods();
        edits[2].set(8);
        edits[3].set(0.5f);
        edits[4].set("9223372036854775807");
        edits[4].set("9223372036854775808");
        assert large.get() == Long.MAX_VALUE && decimal.get() == 0.5 && integer.get() == 8;
        assert calls[0] == 11;
        var actions = theme.verticalList();
        actions.add(theme.confirmedButton("Clear", "Confirm")).widget().action = button.action;
        actions.add(theme.confirmedMinus()).widget().action = button.action;
        Value[] prompts = WidgetBridge.group("Actions", actions, Runnable::run).getContainedValues();
        assert prompts.length == 2 && prompts[0].getName().contains("twice");
        prompts[0].set(true);
        prompts[0].set(true);
        prompts[1].set(true);
        prompts[0].set(false);
        assert calls[0] == 11;
        prompts[0].set(true);
        assert calls[0] == 12;
        var proxy = new Proxy.Builder().address("example.invalid").port(1234).name("Example")
                .username("omitted").password("omitted").build();
        var tag = NbtUtils.listToTag(java.util.List.of(proxy));
        assert !tag.toString().contains("omitted");
        var restored = NbtUtils.listFromTag(tag, Proxy::new).getFirst();
        assert proxy.equals(restored) && restored.name.get().equals("Example");
        var proxies = new Proxies();
        assert proxies.add(proxy) && !proxies.add(restored);
        assert proxies.getEnabled() == proxy;
        proxies.setEnabled(proxy, false);
        assert new Proxies().fromTag(proxies.toTag()).getEnabled() == null;
        var session = new SessionAccount("Example");
        assert !session.fetchInfo() && !session.login();
        assert new SessionAccount("").fromTag(session.toTag()).getUsername().equals("Example");
        var accounts = new Accounts();
        accounts.add(session);
        var copyOfAccounts = new Accounts().fromTag(accounts.toTag());
        assert copyOfAccounts.size() == 1 && copyOfAccounts.iterator().next().getUsername().equals("Example");
        assert accounts.getFile() == null && proxies.getFile() == null;
        System.out.println("Widget test passed");
    }
}
