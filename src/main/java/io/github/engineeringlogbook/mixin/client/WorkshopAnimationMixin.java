package io.github.engineeringlogbook.mixin.client;
import io.github.engineeringlogbook.client.WorkshopRenderTime;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo
@Mixin(targets="net.createmod.catnip.animation.AnimationTickHolder",remap=false)
public abstract class WorkshopAnimationMixin {
    @Inject(method="getRenderTime(Lnet/minecraft/world/level/LevelAccessor;)F",at=@At("HEAD"),cancellable=true,require=0)
    private static void engineeringlogbook$time(LevelAccessor level,CallbackInfoReturnable<Float> ci){if(WorkshopRenderTime.active(level))ci.setReturnValue(WorkshopRenderTime.time());}
    @Inject(method="getTicks(Lnet/minecraft/world/level/LevelAccessor;)I",at=@At("HEAD"),cancellable=true,require=0)
    private static void engineeringlogbook$ticks(LevelAccessor level,CallbackInfoReturnable<Integer> ci){if(WorkshopRenderTime.active(level))ci.setReturnValue(WorkshopRenderTime.ticks());}
    @Inject(method="getPartialTicks(Lnet/minecraft/world/level/LevelAccessor;)F",at=@At("HEAD"),cancellable=true,require=0)
    private static void engineeringlogbook$partial(LevelAccessor level,CallbackInfoReturnable<Float> ci){if(WorkshopRenderTime.active(level))ci.setReturnValue(WorkshopRenderTime.partial());}
    @Inject(method="getRenderTime()F",at=@At("HEAD"),cancellable=true,require=0)
    private static void engineeringlogbook$globalTime(CallbackInfoReturnable<Float> ci){if(WorkshopRenderTime.active())ci.setReturnValue(WorkshopRenderTime.time());}
}
