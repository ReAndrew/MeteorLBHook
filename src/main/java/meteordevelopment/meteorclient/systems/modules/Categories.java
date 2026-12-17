package meteordevelopment.meteorclient.systems.modules;

/** Meteor's built-in module categories; used by the stand-in copies of Meteor modules. */
public class Categories {
    public static final Category Combat = new Category("Combat");
    public static final Category Player = new Category("Player");
    public static final Category Movement = new Category("Movement");
    public static final Category Render = new Category("Render");
    public static final Category World = new Category("World");
    public static final Category Misc = new Category("Misc");

    public static void init() {}
}
