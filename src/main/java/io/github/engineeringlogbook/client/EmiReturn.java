package io.github.engineeringlogbook.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;

/** EMI may create a temporary inventory when called from a non-container screen. */
final class EmiReturn {
    private static Screen origin,temporaryInventory;private static ClientLevel level;
    static boolean track(Minecraft mc,Screen before,Class<?> api){
        if(mc.screen==before||mc.screen==null||!mc.screen.getClass().getName().startsWith("dev.emi."))return false;
        if(before instanceof GuidedPlanScreen||before instanceof LogbookScreen||before instanceof ProcessGuideScreen||before instanceof PlanSummaryScreen||before instanceof AlternativeRecipesScreen){
            origin=before;level=mc.level;temporaryInventory=null;
            try{Object screen=api.getMethod("getHandledScreen").invoke(null);if(screen instanceof Screen s)temporaryInventory=s;}catch(ReflectiveOperationException|RuntimeException ignored){}
        }
        return true;
    }
    static void tick(Minecraft mc){
        if(origin==null)return;
        if(mc.level!=level||mc.player==null){clear();return;}
        Screen current=mc.screen;
        if(current!=null&&current.getClass().getName().startsWith("dev.emi."))return;
        if(current==temporaryInventory||current==null){Screen back=origin;clear();mc.setScreen(back);}else clear();
    }
    private static void clear(){origin=null;temporaryInventory=null;level=null;}
}
