package ace.actually.sableinbottle.mixin;

import ace.actually.sableinbottle.ship.ReleaseGuard;
import com.simibubi.create.content.contraptions.bearing.ClockworkBearingBlockEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.piston.LinearActuatorBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = {MechanicalBearingBlockEntity.class, ClockworkBearingBlockEntity.class,
    LinearActuatorBlockEntity.class}, remap = false)
abstract class ReleasedControllerMixin implements ReleaseGuard {
    @Shadow(remap = false) protected boolean assembleNextTick;
    @Unique private long sableinbottle$guardUntil = Long.MIN_VALUE;

    @Override
    public void sableinbottle$guardRelease() {
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level == null || level.isClientSide) return;
        assembleNextTick = false;
        sableinbottle$guardUntil = level.getGameTime() + SETTLING_TICKS;
    }

    // A speed update and controller tick can run in the same server tick.
    // Suppress only the automatic request, leaving manual interaction alone.
    @Inject(method = "onSpeedChanged(F)V", at = @At("RETURN"), require = 1)
    private void sableinbottle$afterSpeedChange(float previousSpeed, CallbackInfo ci) {
        if (sableinbottle$guardUntil == Long.MIN_VALUE) return;
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level != null && level.getGameTime() <= sableinbottle$guardUntil) {
            assembleNextTick = false;
        } else {
            sableinbottle$guardUntil = Long.MIN_VALUE;
        }
    }
}
