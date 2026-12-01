package io.github.engineeringlogbook.mixin.client;
import io.github.engineeringlogbook.client.WorkshopRenderTime;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.base.KineticBlockEntity",remap=false)
public abstract class WorkshopSpeedMixin {
    @Shadow(remap=false) public abstract float getTheoreticalSpeed();
    @Inject(method="getSpeed()F",at=@At("HEAD"),cancellable=true,require=0)
    private void engineeringlogbook$virtualSpeed(CallbackInfoReturnable<Float> ci){
        if((Object)this instanceof BlockEntity be&&WorkshopRenderTime.active(be.getLevel()))ci.setReturnValue(getTheoreticalSpeed());
    }
}
