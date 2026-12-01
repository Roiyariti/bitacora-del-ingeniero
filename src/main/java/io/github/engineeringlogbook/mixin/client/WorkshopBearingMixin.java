package io.github.engineeringlogbook.mixin.client;
import io.github.engineeringlogbook.client.WorkshopRenderTime;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Use the local accumulated phase instead of interpolating an unticked virtual bearing. */
@Pseudo
@Mixin(targets="com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity",remap=false)
public abstract class WorkshopBearingMixin {
 @Inject(method="getInterpolatedAngle",at=@At("HEAD"),cancellable=true,require=0)
 private void engineeringlogbook$bearingPhase(float partial,CallbackInfoReturnable<Float> ci){
  if((Object)this instanceof BlockEntity be&&WorkshopRenderTime.active(be.getLevel()))ci.setReturnValue((float)WorkshopRenderTime.angle(be.getBlockPos()));
 }
}
