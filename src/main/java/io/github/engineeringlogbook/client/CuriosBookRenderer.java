package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.EngineeringLogbook;
import io.github.engineeringlogbook.core.BeltBookPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import top.theillusivec4.curios.api.CuriosApi;

/** Own player layer: no reliance on Curios' item renderer registry/load order. */
final class CuriosBookRenderer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
 private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("engineeringlogbook/belt");
 private boolean warned;
 CuriosBookRenderer(RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> parent){super(parent);}
 private static ItemStack visibleBook(AbstractClientPlayer player){
  var inventory=CuriosApi.getCuriosInventory(player);if(inventory.isEmpty())return ItemStack.EMPTY;
  var h=inventory.get().getStacksHandler("belt");if(h.isEmpty())return ItemStack.EMPTY;
  var handler=h.get();var real=handler.getStacks();var cosmetic=handler.getCosmeticStacks();var flags=handler.getRenders();
  for(int i=0;i<Math.min(1024,real.getSlots());i++){
   if(!inventory.get().isSlotActive("belt",i))continue;
   ItemStack decoration=i<cosmetic.getSlots()?cosmetic.getStackInSlot(i):ItemStack.EMPTY;
   boolean visible=i<flags.size()&&Boolean.TRUE.equals(flags.get(i));
   ItemStack actual=real.getStackInSlot(i);
   int choice=BeltBookPose.choose(true,visible,!decoration.isEmpty(),decoration.is(EngineeringLogbook.BOOK.get()),actual.is(EngineeringLogbook.BOOK.get()));
   if(choice==2)return decoration;if(choice==1)return actual;
  }return ItemStack.EMPTY;
 }
 @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,float limbSwing,float limbAmount,float partial,float age,float yaw,float pitch){
  if(player.isInvisible())return;try{ItemStack book=visibleBook(player);if(book.isEmpty())return;
  var mc=Minecraft.getInstance();var model=BookModels.get(BookModels.BELT);if(model==mc.getModelManager().getMissingModel())model=BookModels.get(BookModels.CLOSED);if(model==mc.getModelManager().getMissingModel())return;
  boolean armored=!player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()||!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();var mount=BeltBookPose.mount(armored);
  pose.pushPose();try{getParentModel().body.translateAndRotate(pose);pose.translate(mount.x(),mount.y(),mount.z());pose.mulPose(Axis.ZP.rotationDegrees(180));pose.mulPose(Axis.YP.rotationDegrees(mount.yaw()));pose.scale(mount.scale(),mount.scale(),mount.scale());
   mc.getItemRenderer().render(book,ItemDisplayContext.NONE,false,pose,buffers,light,OverlayTexture.NO_OVERLAY,model);
  }finally{pose.popPose();}
  }catch(RuntimeException|LinkageError error){if(!warned){warned=true;LOG.warn("Belt book layer failed; check Curios and renderer compatibility",error);}}
 }
}
