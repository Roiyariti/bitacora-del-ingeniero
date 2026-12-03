package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.core.Planner.Node;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;

/** Always show a labelled, local recipe diagram if an external widget cannot be resolved. */
final class RecipeFallback {
    static boolean draw(GuiGraphics g,RecipeCatalog recipes,Node n,int x,int y,int w,int h,double mx,double my,Consumer<List<Component>> hover){
        if(n==null||n.method==null||w<30||h<23)return false;
        int baseW=190,baseH=92;
        float scale=Math.min(1.7f,Math.min((w-4f)/baseW,(h-4f)/baseH));
        if(scale<.15f)return false;
        Font font=BookTypography.create(Minecraft.getInstance().font);
        var pose=g.pose();pose.pushPose();
        try{
            double dx=x+(w-baseW*scale)/2,dy=y+(h-baseH*scale)/2;pose.translate(dx,dy,0);pose.scale(scale,scale,1);double px=(mx-dx)/scale,py=(my-dy)/scale;
            centered(g,font,UiText.t("Vista propia · no EMI"),95,2,184,0xff795122);
            centered(g,font,UiText.machine(n.method.machine())+(n.method.probabilistic()?" ~":""),95,14,184,0xff292e2b);
            int count=Math.min(6,n.method.inputs().size());
            for(int i=0;i<count;i++){
                var in=n.method.inputs().get(i);String key=i<n.chosenInputs.size()?n.chosenInputs.get(i):in.options().getFirst();
                slot(g,font,recipes,key,in.amount(),4+(i%3)*27,27+(i/3)*27,false,1,px,py,hover);
            }
            if(n.method.inputs().size()>count)centered(g,font,"+"+(n.method.inputs().size()-count),43,81,75,0xff795122);
            List<String> equipment=recipes.equipment(n.method);
            for(int i=0;i<Math.min(2,equipment.size());i++){var stack=recipes.icon(equipment.get(i));if(!stack.isEmpty())g.renderItem(stack,87+i*17,33);if(px>=87+i*17&&px<103+i*17&&py>=33&&py<49)hover.accept(List.of(Component.literal(recipes.name(equipment.get(i)))));}
            BookSkin.recipeArrow(g,84,55,39,17);
            List<RecipeCatalog.Yield> outs=new ArrayList<>(recipes.yields(n.method));outs.sort(Comparator.comparing(o->!o.key().equals(n.material)));for(int i=0;i<Math.min(4,outs.size());i++){var o=outs.get(i);slot(g,font,recipes,o.key(),o.amount(),134+i%2*27,26+i/2*28,true,o.chance(),px,py,hover);}
            if(outs.size()>4)centered(g,font,"+"+(outs.size()-4),148,82,80,0xff795122);
            return true;
        }finally{pose.popPose();}
    }
    private static void slot(GuiGraphics g,Font f,RecipeCatalog c,String key,long amount,int x,int y,boolean out,double chance,double mx,double my,Consumer<List<Component>> hover){
        BookSkin.recipeSlot(g,x,y,20,20,out,out&&chance!=1);if(mx>=x&&mx<x+20&&my>=y&&my<y+20)hover.accept(RecipeTooltip.material(c,key,amount,chance,out));var stack=c.icon(key);
        if(!stack.isEmpty())g.renderItem(stack,x+2,y+2);else centered(g,f,c.name(key),x+10,y+5,18,0xff292e2b);
        centered(g,f,amount+c.unit(key),x+10,y+20,26,0xff292e2b);
    }
    private static void centered(GuiGraphics g,Font f,String s,int x,int y,int width,int color){String t=f.plainSubstrByWidth(s,width);g.drawString(f,t,x-f.width(t)/2,y,color,false);}
}
