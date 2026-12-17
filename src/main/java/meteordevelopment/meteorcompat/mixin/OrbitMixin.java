package meteordevelopment.meteorcompat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import meteordevelopment.meteorcompat.BugNotifier;
import meteordevelopment.meteorcompat.ReportingEventBus;
import meteordevelopment.orbit.EventBus;
import meteordevelopment.orbit.listeners.IListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep Orbit's priority and cancellation logic intact if one add-on listener fails. */
@Mixin(value = EventBus.class, remap = false)
abstract class OrbitMixin {
    @WrapOperation(method = {"post(Ljava/lang/Object;)Ljava/lang/Object;",
            "post(Lmeteordevelopment/orbit/ICancellable;)Lmeteordevelopment/orbit/ICancellable;"},
            at = @At(value = "INVOKE", target = "Lmeteordevelopment/orbit/listeners/IListener;call(Ljava/lang/Object;)V"),
            require = 0, remap = false)
    private void meteorCompatDispatch(IListener listener, Object event, Operation<Void> original) {
        if (!((Object) this instanceof ReportingEventBus)) {
            original.call(listener, event);
            return;
        }
        try { original.call(listener, event); }
        catch (Throwable failure) {
            var frames = failure.getStackTrace();
            String context = event.getClass().getSimpleName();
            if (frames.length > 0) context += " / " + frames[0].getClassName() + "." + frames[0].getMethodName();
            BugNotifier.report(context, failure);
        }
    }
}
