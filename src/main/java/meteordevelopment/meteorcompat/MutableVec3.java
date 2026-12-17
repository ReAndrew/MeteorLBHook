package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.mixininterface.IVec3;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;

/**
 * A Vec3 whose coordinates add-ons may rewrite through Meteor's IVec3 interface (Meteor adds that interface to
 * Vec3 with a mixin). Writes go to the final fields via reflection.
 */
public final class MutableVec3 extends Vec3 implements meteordevelopment.meteorclient.mixininterface.IVec3d {
    private static final Field X, Y, Z;

    static {
        try {
            X = Vec3.class.getDeclaredField("x");
            Y = Vec3.class.getDeclaredField("y");
            Z = Vec3.class.getDeclaredField("z");
            X.setAccessible(true);
            Y.setAccessible(true);
            Z.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public MutableVec3(Vec3 from) { super(from.x, from.y, from.z); }

    @Override
    public Vec3 meteor$set(double x, double y, double z) {
        try {
            X.setDouble(this, x);
            Y.setDouble(this, y);
            Z.setDouble(this, z);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        return this;
    }

    @Override
    public Vec3 meteor$setXZ(double x, double z) { return meteor$set(x, this.y, z); }

    @Override
    public Vec3 meteor$setY(double y) { return meteor$set(this.x, y, this.z); }
}
