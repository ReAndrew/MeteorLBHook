package meteordevelopment.meteorclient.systems.modules;

import meteordevelopment.meteorcompat.BugNotifier;
import meteordevelopment.meteorcompat.SettingBridge;
import meteordevelopment.meteorclient.events.meteor.ModuleBindChangedEvent;
import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.AddonManager;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorcompat.CompatCategories;
import net.ccbluex.liquidbounce.features.module.ClientModule;
import net.ccbluex.liquidbounce.features.module.ModuleManager;
import net.ccbluex.liquidbounce.utils.input.InputBind;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * A Meteor module is a real LiquidBounce {@link ClientModule}: enabling it here flips the
 * LiquidBounce toggle, and LiquidBounce's GUI drives {@link #onEnabled()} / {@link #onDisabled()}.
 */
public abstract class Module extends ClientModule implements Comparable<Module>, ISerializable<Module> {
    protected final Minecraft mc = Minecraft.getInstance();

    public final Category category;
    public final String name;
    public final String title;
    public final String description;
    public final String[] aliases;
    public final Color color;
    public final MeteorAddon addon;
    public final Settings settings;

    private boolean active, registered, subscribed;
    public boolean serialize = true;
    public boolean runInMainMenu = false;
    public boolean autoSubscribe = true;
    public final Keybind keybind;
    public boolean toggleOnBindRelease = false;
    public boolean chatFeedback = true;
    public boolean favorite = false;

    public Module(Category category, String name, String description, String... aliases) {
        super(uniqueName(name), CompatCategories.get(category), InputConstants.UNKNOWN.getValue(),
                InputBind.BindAction.TOGGLE, false, false, false, false, List.of(aliases), false);

        this.category = category;
        this.name = name;
        this.title = Utils.nameToTitle(name);
        this.description = description;
        literalDescription(() -> description);
        this.aliases = aliases;
        this.color = Color.fromHsv(Utils.random(0, 360), 0.35, 1);
        this.addon = AddonManager.getAddonFor(this);
        this.settings = new Settings();
        this.keybind = Keybind.linked(this::writeBind);
        getBindValue().onChanged(this::readBind);
    }

    private void writeBind(Keybind keys) {
        var target = proxy == null ? this : proxy;
        var action = target.getBind().action();
        if (toggleOnBindRelease) action = InputBind.BindAction.HOLD;
        else if (action == InputBind.BindAction.HOLD) action = InputBind.BindAction.TOGGLE;
        // LB ignores unchanged values. Only its change listener publishes the Orbit event.
        target.getBindValue().set(SettingBridge.liquidBind(keys, action));
    }

    private void readBind(InputBind bind) {
        toggleOnBindRelease = bind.action() == InputBind.BindAction.HOLD;
        keybind.set(SettingBridge.meteorBind(bind));
        MeteorClient.EVENT_BUS.post(ModuleBindChangedEvent.get(this));
    }

    final void attachProxy(ClientModule target) {
        proxy = target;
        if (target == null) return;
        toggleOnBindRelease = target.getBind().action() == InputBind.BindAction.HOLD;
        keybind.set(SettingBridge.meteorBind(target.getBind()));
        target.getBindValue().onChanged(this::readBind);
    }

    final void attachLifecycle() {
        registered = true;
        writeBind(keybind);
        // LB runs onToggled before committing the value, and skips it altogether in menus.
        // Apply Meteor callbacks after commit so one-shot modules can disable themselves.
        getEnabledValue().onChanged(enabled -> {
            syncLifecycle(Utils.canUpdate());
            MeteorClient.EVENT_BUS.post(meteordevelopment.meteorclient.events.meteor.ActiveModulesChangedEvent.get());
        });
        syncLifecycle(Utils.canUpdate());
    }

    final void syncLifecycle(boolean inWorld) {
        if (getEnabled() && (inWorld || runInMainMenu)) onEnabled();
        else stopCallbacks();
    }

    public Module(Category category, String name, String description) {
        this(category, name, description, new String[0]);
    }

    /** LiquidBounce keys modules by name; keep a Meteor module from displacing a built-in one. */
    private static String uniqueName(String name) {
        try {
            return ModuleManager.INSTANCE.get(name) == null ? name : name + " (Meteor)";
        } catch (Throwable t) {
            return name;
        }
    }

    @Override
    public void onEnabled() {
        if (active || (registered && !getEnabled())) return;
        active = true;
        try {
            settings.onActivated();
            if (!active) return;
            if (autoSubscribe) {
                MeteorClient.EVENT_BUS.subscribe(this);
                subscribed = true;
            }
            onActivate();
        } catch (Throwable t) {
            BugNotifier.report(name + " / включение", t);
        }
    }

    @Override
    public void onDisabled() {
        if (!registered || !getEnabled()) stopCallbacks();
    }

    final void stopCallbacks() {
        if (!active) return;
        active = false;
        try {
            if (subscribed) {
                subscribed = false;
                MeteorClient.EVENT_BUS.unsubscribe(this);
            }
            onDeactivate();
        } catch (Throwable t) {
            BugNotifier.report(name + " / выключение", t);
        }
    }

    public void onActivate() {}

    public void onDeactivate() {}

    /** For stand-ins of Meteor's built-in modules: the LiquidBounce module that does the same job. */
    ClientModule proxy;

    public final String mcl$registeredName() {
        return proxy == null ? getName() : proxy.getName();
    }

    /** Called every tick for built-in stand-ins so they can mirror LiquidBounce state. */
    public void refreshProxy() {}

    @Override public boolean getEnabled() {
        return proxy == null ? super.getEnabled() : proxy.getEnabled();
    }

    @Override public void setEnabled(boolean enabled) {
        if (proxy == null) super.setEnabled(enabled);
        else proxy.setEnabled(enabled);
    }

    public void toggle() { setEnabled(!getEnabled()); }
    public void enable() { setEnabled(true); }
    public void disable() { setEnabled(false); }

    public void sendToggledMsg() {
        if (chatFeedback) {
            ChatUtils.info("(highlight)%s(default) %s.", title, getEnabled() ? "enabled" : "disabled");
        }
    }

    public void info(Component component) {
        ChatUtils.sendMsg(component);
    }

    public void info(String message, Object... args) {
        ChatUtils.info(message, args);
    }

    public void warning(String message, Object... args) {
        ChatUtils.warning(message, args);
    }

    public void error(String message, Object... args) {
        ChatUtils.error(message, args);
    }

    public boolean isActive() {
        return proxy != null || registered ? getEnabled() : active;
    }

    public String getInfoString() {
        return proxy == null ? null : proxy.getTag();
    }

    @Override
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.put("settings", settings.toTag());
        return tag;
    }

    @Override
    public Module fromTag(CompoundTag tag) {
        // Older MCL snapshots put changed settings directly under their names.
        if (tag.get("settings") instanceof CompoundTag grouped && (grouped.isEmpty() || grouped.contains("groups"))) {
            settings.fromTag(grouped);
            return this;
        }
        for (SettingGroup group : settings) {
            for (Setting<?> setting : group) {
                tag.getCompound(setting.name).ifPresent(setting::fromTag);
            }
        }
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Module other && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public int compareTo(Module o) {
        return name.compareTo(o.name);
    }

    /** Add-ons can supply controls for the LiquidBounce settings panel. */
    public meteordevelopment.meteorclient.gui.widgets.WWidget getWidget(meteordevelopment.meteorclient.gui.GuiTheme theme) {
        return null;
    }
}
