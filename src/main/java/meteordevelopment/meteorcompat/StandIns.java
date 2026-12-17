package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.systems.modules.Category;

/** Category for stand-in copies of Meteor's built-in modules. */
public final class StandIns {
    public static final Category CATEGORY = new Category("Meteor");

    private StandIns() {}
}
