package meteordevelopment.meteorclient.addons;

import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorcompat.BugNotifier;

/** Base class every Meteor addon extends. Loaded from the {@code meteor} entrypoint. */
public abstract class MeteorAddon {
    public String name;
    public String[] authors;
    public final Color color;
    private String modulePrefix;

    public MeteorAddon() {
        this.color = Color.fromHsv(Utils.random(0, 360), 0.35, 1);
    }

    public abstract void onInitialize();

    public void onRegisterCategories() {}

    public abstract String getPackage();

    // Module construction consults every earlier add-on, even when the module belongs to another one.
    final String modulePrefix() {
        if (modulePrefix == null) {
            modulePrefix = ""; // Also guards against a getPackage() that constructs a module itself.
            try {
                var prefix = getPackage();
                if (prefix != null) modulePrefix = prefix;
            } catch (Throwable failure) {
                BugNotifier.report(name + " / getPackage", failure);
            }
        }
        return modulePrefix;
    }

    public String getWebsite() {
        return "";
    }

    public GithubRepo getRepo() {
        return null;
    }

    public String getCommit() {
        return "";
    }
}
