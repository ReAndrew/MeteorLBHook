package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;

/** Stand-in for Meteor's built-in module; exists so add-ons can query it. Does nothing. */
public class BedAura extends Module {
    public BedAura() {
        super(StandIns.CATEGORY, "bed-aura", "Stand-in for Meteor's built-in module.");
    }
}
