package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.EngineeringLogbook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;

public final class BookModels {
    public static final ModelResourceLocation CLOSED=model("engineers_logbook"), FRONT=model("engineers_logbook_firstperson"), OPEN=model("engineers_logbook_open"), LECTERN=model("engineers_logbook_lectern"), BELT=model("engineers_logbook_belt");
    private static ModelResourceLocation model(String id){return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(EngineeringLogbook.ID,"item/"+id));}
    public static BakedModel get(ModelResourceLocation id){return Minecraft.getInstance().getModelManager().getModel(id);}
    // Punchy 3.2b renders its first-person hands using THIRD_PERSON_* transforms.
    // Only its active item capture is treated as first-person; never alter ordinary third-person players.
    private static final java.lang.reflect.Method PUNCHY_CAPTURE=findPunchyCapture();
    private static java.lang.reflect.Method findPunchyCapture(){
        try{return Class.forName("punchy.client.render.PunchyArmRenderer",false,BookModels.class.getClassLoader()).getMethod("isCapturingItemRenderer");}
        catch(ReflectiveOperationException|LinkageError|RuntimeException e){return null;}
    }
    private static boolean punchyCapture(){if(PUNCHY_CAPTURE==null)return false;try{return Boolean.TRUE.equals(PUNCHY_CAPTURE.invoke(null));}catch(ReflectiveOperationException|LinkageError|RuntimeException e){return false;}}
    public static BakedModel select(ItemStack s,ItemDisplayContext context,BakedModel original){
        if(!s.is(EngineeringLogbook.BOOK.get()))return original;
        boolean first=context==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND||context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        boolean hand=first||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        if(!hand)return original;
        Minecraft mc=Minecraft.getInstance();
        if(mc.player!=null&&(s==mc.player.getMainHandItem()||s==mc.player.getOffhandItem())&&activeScreen(mc.screen)){BakedModel opened=get(OPEN);if(opened!=mc.getModelManager().getMissingModel())return opened;}
        boolean captured=!first&&punchyCapture();
        BakedModel chosen=first||captured?get(FRONT):get(CLOSED);
        return chosen==mc.getModelManager().getMissingModel()?original:chosen;
    }
    private static boolean activeScreen(net.minecraft.client.gui.screens.Screen s){return s instanceof LogbookScreen||s instanceof WorkshopScreen||s instanceof PlanSummaryScreen||s instanceof ProcessGuideScreen;}
    private BookModels(){}
}
