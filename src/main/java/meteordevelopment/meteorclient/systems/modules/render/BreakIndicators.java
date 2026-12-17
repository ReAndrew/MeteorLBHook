package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import java.lang.reflect.Modifier;

/** Add-ons supply the overlay and its controls. LiquidBounce owns the toggle and bind. */
public class BreakIndicators extends Module {
    public BreakIndicators() {
        super(Categories.Render, "break-indicators", "Shows block breaking progress supplied by an add-on.");
    }

    public boolean hasExtension() {
        if (settings.groups.stream().noneMatch(group -> group.iterator().hasNext())) return false;
        // A merged @Unique handler may be renamed. Orbit uses its annotation and event type.
        for (var method : BreakIndicators.class.getDeclaredMethods()) {
            if (!Modifier.isStatic(method.getModifiers()) && method.getReturnType() == void.class
                    && method.getParameterCount() == 1 && method.getParameterTypes()[0] == Render2DEvent.class
                    && method.isAnnotationPresent(EventHandler.class)) return true;
        }
        return false;
    }
}
