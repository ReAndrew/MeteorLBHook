package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;

/** Optional module identity for add-ons that query this type. No such module ships with stock LB. */
public class AnchorAura extends Module {
    public AnchorAura() { super(StandIns.CATEGORY, "anchor-aura", "Optional AnchorAura module"); }
}
