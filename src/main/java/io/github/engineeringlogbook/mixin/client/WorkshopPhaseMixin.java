package io.github.engineeringlogbook.mixin.client;
import io.github.engineeringlogbook.client.WorkshopRenderTime;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer",remap=false)
public abstract class WorkshopPhaseMixin {
 @Inject(method="getAngleForBe",at=@At("RETURN"),cancellable=true,require=0)
 private static void engineeringlogbook$phase(@Coerce Object kinetic,BlockPos pos,Direction.Axis axis,CallbackInfoReturnable<Float> ci){
  if(!(kinetic instanceof BlockEntity be)||!WorkshopRenderTime.active(be.getLevel()))return;
  try{double rpm=WorkshopRenderTime.rpm(be.getBlockPos());double correction=(WorkshopRenderTime.angle(be.getBlockPos())-WorkshopRenderTime.time()*rpm*.3)%360;ci.setReturnValue((float)((ci.getReturnValue()+Math.toRadians(correction))%(Math.PI*2)));}catch(RuntimeException ignored){}
 }
}
