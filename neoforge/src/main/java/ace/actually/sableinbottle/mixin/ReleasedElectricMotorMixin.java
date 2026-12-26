package ace.actually.sableinbottle.mixin;

import ace.actually.sableinbottle.ship.ReleaseGuard;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.mrh0.createaddition.blocks.electric_motor.ElectricMotorBlockEntity", remap = false)
abstract class ReleasedElectricMotorMixin implements ReleaseGuard {
    @Unique private long sableinbottle$guardUntil = Long.MIN_VALUE;

    @Override
    public void sableinbottle$guardRelease() {
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level != null && !level.isClientSide) {
            sableinbottle$guardUntil = level.getGameTime() + SETTLING_TICKS;
        }
    }

    // Create Crafts & Additions 1.7.2 checks stored energy here only when
    // inactive, immediately before starting if the redstone signal is absent.
    // Let the ship's redstone settle, without changing energy or configured RPM.
    @Inject(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/mrh0/createaddition/energy/InternalEnergyStorage;getEnergyStored()I"),
        cancellable = true, require = 0)
    private void sableinbottle$waitForRedstone(CallbackInfo ci) {
        if (sableinbottle$guardUntil == Long.MIN_VALUE) return;
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level != null && level.getGameTime() <= sableinbottle$guardUntil) {
            ci.cancel();
        } else {
            sableinbottle$guardUntil = Long.MIN_VALUE;
        }
    }
}
