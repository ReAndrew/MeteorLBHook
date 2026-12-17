package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;

/** Stand-in for Meteor's built-in module; exists so add-ons can query it. Does nothing. */
public class AutoReconnect extends Module {
    public AutoReconnect() {
        super(StandIns.CATEGORY, "auto-reconnect", "Stand-in for Meteor's built-in module.");
    }
}
