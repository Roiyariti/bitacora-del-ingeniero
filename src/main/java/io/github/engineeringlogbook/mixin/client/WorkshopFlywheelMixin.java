package io.github.engineeringlogbook.mixin.client;
import io.github.engineeringlogbook.client.WorkshopRenderTime;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** The workshop has no Flywheel visual manager; use native BERs for its isolated scene. */
@Pseudo
@Mixin(targets="dev.engine_room.flywheel.impl.FlwApiLinkImpl",remap=false)
public abstract class WorkshopFlywheelMixin {
    @Inject(method="supportsVisualization(Lnet/minecraft/world/level/LevelAccessor;)Z",at=@At("HEAD"),cancellable=true,require=0)
    private void engineeringlogbook$manual(LevelAccessor level,CallbackInfoReturnable<Boolean> ci){if(WorkshopRenderTime.active(level))ci.setReturnValue(false);}
}
