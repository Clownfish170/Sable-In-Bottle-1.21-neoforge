package ace.actually.sableinbottle.mixin;

import ace.actually.sableinbottle.ship.ReleaseGuard;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CreativeMotorBlockEntity.class, remap = false)
abstract class ReleasedMotorMixin implements ReleaseGuard {
    @Unique private boolean sableinbottle$wasStopped;

    @Override
    public void sableinbottle$guardRelease() {
        var motor = (CreativeMotorBlockEntity) (Object) this;
        // Overstressed networks report zero effective speed even when powered.
        sableinbottle$wasStopped = !motor.hasSource() && motor.getTheoreticalSpeed() == 0;
    }

    // Let the superclass register the kinetic network. Skip only the initial
    // speed generation, preserving the dial and subsequent player adjustments.
    @Inject(method = "initialize", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/kinetics/motor/CreativeMotorBlockEntity;updateGeneratedRotation()V"),
        cancellable = true, require = 1)
    private void sableinbottle$keepStopped(CallbackInfo ci) {
        if (!sableinbottle$wasStopped) return;
        sableinbottle$wasStopped = false;
        var motor = (CreativeMotorBlockEntity) (Object) this;
        if (!motor.hasSource() && motor.getTheoreticalSpeed() == 0) ci.cancel();
    }
}
