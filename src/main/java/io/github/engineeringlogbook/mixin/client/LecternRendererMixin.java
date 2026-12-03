package io.github.engineeringlogbook.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.engineeringlogbook.EngineeringLogbook;
import io.github.engineeringlogbook.client.BookModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LecternRenderer.class)
public abstract class LecternRendererMixin {
    @Inject(method="render(Lnet/minecraft/world/level/block/entity/LecternBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",at=@At("HEAD"),cancellable=true)
    private void engineeringlogbook$open(LecternBlockEntity lectern,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay,CallbackInfo ci){
        if(!lectern.getBook().is(EngineeringLogbook.BOOK.get())||!lectern.getBlockState().getValue(LecternBlock.HAS_BOOK))return;
        var mc=Minecraft.getInstance();var model=BookModels.get(BookModels.LECTERN);
        if(model==mc.getModelManager().getMissingModel())return;
        pose.pushPose();try{
            pose.translate(.5,1.045,.5);
            pose.mulPose(Axis.YP.rotationDegrees(-lectern.getBlockState().getValue(LecternBlock.FACING).toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(22.5f));
            pose.scale(.94f,.94f,.94f);
            mc.getItemRenderer().render(lectern.getBook(),ItemDisplayContext.NONE,false,pose,buffers,light,overlay,model);
        }finally{pose.popPose();}ci.cancel();
    }
}
