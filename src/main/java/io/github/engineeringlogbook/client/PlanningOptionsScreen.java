package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.*;
import java.util.*;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Recipe comparisons operate on a disposable calculation, never on the saved recipe selections. */
final class PlanningOptionsScreen extends Screen {
    private final LogbookScreen parent; private final RecipeCatalog recipes; private final Project project;
    private final String material; private final Runnable changed; private final List<Method> methods;
    private final Map<String,Metrics> cache=new HashMap<>();
    private Result current; private Font bookFont; private int page,rows,x,w,listY; private boolean edited;
    PlanningOptionsScreen(LogbookScreen parent,RecipeCatalog recipes,Project project,String material,Runnable changed){
        super(UiText.component("Planificación inteligente"));this.parent=parent;this.recipes=recipes;this.project=project;this.material=material;this.changed=changed;this.methods=Planner.alternatives(recipes.catalog,material).stream().filter(m->!m.probabilistic()).toList();
    }
    static String goalLabel(Goal goal){return switch(goal==null?Goal.BALANCED:goal){case BALANCED->UiText.t("Equilibrado");case MATERIALS->UiText.t("Menos materiales");case SPEED->UiText.t("Menos trabajo");case STRESS->UiText.t("Menos estrés");case MACHINES->UiText.t("Menos máquinas");};}
    @Override protected void init(){bookFont=BookTypography.create(font);w=Math.min(440,width-20);x=(width-w)/2;listY=123;rows=Math.max(1,(height-listY-28)/32);page=Math.min(page,Math.max(0,(methods.size()-1)/rows));
        if(current==null||cache.isEmpty())current=Planner.calculate(recipes.catalog,project);
        int bw=(w-6)/2;Goal[] goals=Goal.values();
        for(int i=0;i<goals.length;i++){Goal goal=goals[i];add(x+(i%2)*(bw+6),25+(i/2)*18,bw,goalLabel(goal),()->{project.goal=goal;project.automatic=true;edited=true;cache.clear();refresh();},project.automatic&&project.goal==goal);}
        add(x+bw+6,61,bw,UiText.t("MANUAL"),()->{project.automatic=false;edited=true;cache.clear();refresh();},!project.automatic);
        add(x,79,w,UiText.t(project.expandBases?"Desarrollar bases: sí":"Desarrollar bases: no"),()->{project.expandBases=!project.expandBases;edited=true;cache.clear();refresh();},project.expandBases);
        int nav=(w-9)/4;add(x,height-23,nav,UiText.t("Anterior"),()->{page=Math.max(0,page-1);refresh();},false);
        add(x+nav+3,height-23,nav,UiText.t("Siguiente"),()->{page=Math.min(Math.max(0,(methods.size()-1)/rows),page+1);refresh();},false);
        add(x+2*(nav+3),height-23,nav,UiText.t("Automático"),()->{if(project.methods.remove(material)!=null|project.external.remove(material)){edited=true;cache.clear();}refresh();},false);
        add(x+3*(nav+3),height-23,nav,UiText.t("Volver"),this::onClose,false);
        for(int i=0;i<rows&&page*rows+i<methods.size();i++){Method method=methods.get(page*rows+i);int y=listY+i*32;
            add(x+w-65,y+2,65,UiText.t("Elegir"),()->{Planner.selectMethod(recipes.catalog,project,material,method.id());edited=true;cache.clear();refresh();},method.id().equals(project.methods.get(material)));
            cache.computeIfAbsent(method.id(),id->Planner.metrics(Planner.previewMethod(recipes.catalog,project,material,id)));
        }
    }
    private void refresh(){clearWidgets();init();}
    private void add(int x,int y,int w,String label,Runnable run,boolean selected){addRenderableWidget(new OptionButton(x,y,w,label,run,selected));}
    private final class OptionButton extends Button {
        private final boolean selected;
        OptionButton(int x,int y,int w,String label,Runnable run,boolean selected){super(x,y,w,16,Component.literal(label),b->run.run(),DEFAULT_NARRATION);this.selected=selected;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.control(g,getX(),getY(),getWidth(),getHeight(),selected?0xffbbcead:isHovered?0xfff3e7c5:0xffdfd1ae,BookPalette.EDGE,isHovered||isFocused()||selected,false);String s=bookFont.plainSubstrByWidth(getMessage().getString(),getWidth()-4);g.drawString(bookFont,s,getX()+(getWidth()-bookFont.width(s))/2,getY()+4,BookPalette.INK,false);}
    }
    private void text(GuiGraphics g,String s,int xx,int yy,int max,int color){g.drawString(bookFont,bookFont.plainSubstrByWidth(s,Math.max(0,max)),xx,yy,color,false);}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float dt){}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){BookSkin.draw(g,width,height,width/2,8,true);BookSkin.heading(g,x,7,w,15);text(g,UiText.t("Planificación inteligente"),x+4,10,w-8,BookPalette.GOLD);
        text(g,UiText.t("Comparar recetas")+" · "+(material.isBlank()?"—":recipes.name(material)),x,99,w,BookPalette.GOLD);
        text(g,UiText.t("Estimaciones del plano completo")+" · "+(page+1)+"/"+Math.max(1,(methods.size()+rows-1)/rows),x,111,w,BookPalette.MUTED);
        if(methods.isEmpty())text(g,UiText.t("Sin método admitido"),x,listY+4,w,BookPalette.MUTED);
        for(int i=0;i<rows&&page*rows+i<methods.size();i++){Method m=methods.get(page*rows+i);Metrics a=cache.get(m.id());int y=listY+i*32;BookSkin.panel(g,x,y,w,30,BookPalette.PAPER);text(g,UiText.machine(m.machine())+" · "+m.id(),x+4,y+4,w-74,BookPalette.INK);
            text(g,a.items()+" "+UiText.t("objetos")+" · "+a.fluid()+" mB · "+a.machines()+" "+UiText.t("máquinas"),x+4,y+14,w-8,BookPalette.MUTED);
            text(g,String.format(Locale.ROOT,"%.0f SU · %.1f s",a.stress(),a.workSeconds())+(a.unresolved()>0?" · ! "+a.unresolved():""),x+4,y+22,w-8,BookPalette.GOLD);
        }super.render(g,mx,my,dt);
    }
    @Override public void onClose(){if(edited)changed.run();minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
