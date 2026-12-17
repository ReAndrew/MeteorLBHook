package meteordevelopment.meteorclient.systems.modules.player;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;

/** Stand-in for Meteor's built-in module; exists so add-ons can query it. Does nothing. */
public class EXPThrower extends Module {
    public EXPThrower() {
        super(StandIns.CATEGORY, "exp-thrower", "Stand-in for Meteor's built-in module.");
    }
}
