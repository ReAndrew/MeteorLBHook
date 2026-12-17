package meteordevelopment.meteorclient.systems;

import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.accounts.Accounts;
import meteordevelopment.meteorclient.systems.proxies.Proxies;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.waypoints.Waypoints;

/** Registry of Meteor systems; only the ones the shim provides. */
public class Systems {
    @SuppressWarnings("unchecked")
    public static <T extends System<?>> T get(Class<T> klass) {
        Object o = null;
        if (klass == Hud.class) o = Hud.get();
        else if (klass == Accounts.class) o = Accounts.get();
        else if (klass == Proxies.class) o = Proxies.get();
        else if (klass == Modules.class) o = Modules.get();
        else if (klass == Friends.class) o = Friends.get();
        else if (klass == Waypoints.class) o = Waypoints.get();
        return (T) o;
    }
}
