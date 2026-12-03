package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Full scrollable requirements, with direct links to the selected process or EMI. */
final class PlanSummaryScreen extends Screen {
    private net.minecraft.client.gui.Font bookFont;
    private final LogbookScreen parent; private final RecipeCatalog recipes; private final PlanSummary summary;
    private record Row(String label,String key,boolean heading,Runnable action){}
    private record Hit(int x,int y,int w,int h,Runnable action){boolean at(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
    private final List<Row> rows=new ArrayList<>();private final List<Hit> hits=new ArrayList<>();
    private int scroll,maxScroll,section; private String message="";
    PlanSummaryScreen(LogbookScreen parent,RecipeCatalog recipes,PlanSummary summary,int section){super(Component.literal(UiText.t("Resumen del plano")));this.parent=parent;this.recipes=recipes;this.summary=summary;this.section=section;build();}
    private void heading(String s){rows.add(new Row(s,"",true,null));}
    private void items(Map<String,Long> values){if(values.isEmpty())rows.add(new Row(UiText.t("Sin elementos"),"",false,null));for(var e:values.entrySet()){String k=e.getKey();rows.add(new Row(recipes.name(k)+" · "+e.getValue()+recipes.unit(k),k,false,()->show(k)));}}
    private void build(){rows.clear();scroll=0;message="";if(summary.processes().stream().anyMatch(n->n.method.probabilistic()))heading(UiText.t("Plan probabilístico: rendimiento esperado, no garantizado"));if(section==0){heading(UiText.t("Procesos en orden de dependencias · ")+summary.processes().size());for(var n:summary.processes()){rows.add(new Row(recipes.name(n.material)+" · "+n.demand+recipes.unit(n.material)+" · "+UiText.machine(n.method.machine())+" · "+n.machines+UiText.t(" est."),n.material,false,()->minecraft.setScreen(new ProcessGuideScreen(parent,recipes,n,this))));}if(summary.processes().isEmpty())rows.add(new Row(UiText.t("No hay procesos calculados"),"",false,null));heading(UiText.t("Equipo estimado para los procesos"));items(summary.equipment());heading(UiText.t("No incluye toda la instalación ni la transmisión cinética"));}else{heading(UiText.t("Materiales externos necesarios"));items(summary.materials());heading(UiText.t("Sobrantes previstos (sin descontar coproductos)"));items(summary.surplus());}}
    private void show(String k){if(!recipes.emi(k))message=UiText.t("EMI no disponible para ")+recipes.name(k);}
    @Override protected void init(){bookFont=BookTypography.create(this.font);int w=Math.max(40,(width-28)/3);addRenderableWidget(new SummaryButton(12,25,w,UiText.t("Procesos y equipo"),()->{section=0;build();}));addRenderableWidget(new SummaryButton(14+w,25,w,UiText.t("Materiales"),()->{section=1;build();}));addRenderableWidget(new SummaryButton(16+2*w,25,w,UiText.t("Volver"),this::onClose));}
    private final class SummaryButton extends Button {
        SummaryButton(int x,int y,int w,String label,Runnable r){super(x,y,w,18,Component.literal(label),b->r.run(),DEFAULT_NARRATION);}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.control(g,getX(),getY(),getWidth(),getHeight(),isHovered?0xfff3e7c5:0xffdfd1ae,BookPalette.EDGE,isHovered||isFocused(),false);String s=bookFont.plainSubstrByWidth(getMessage().getString(),getWidth()-4);g.drawString(bookFont,s,getX()+(getWidth()-bookFont.width(s))/2,getY()+5,BookPalette.INK,false);}
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){BookSkin.draw(g,width,height,width/2,8,true);BookSkin.heading(g,12,9,width-24,14);g.drawString(bookFont,UiText.t("Resumen del plano"),17,12,BookPalette.GOLD,false);int top=47,bottom=height-21,x=14,w=width-30,y=top+3-scroll;BookSkin.panel(g,12,top,width-24,bottom-top,BookPalette.PAPER);hits.clear();List<Component> tooltip=new ArrayList<>();g.enableScissor(x,top+1,x+w,bottom-1);for(Row r:rows){int tx=x+(!r.key().isEmpty()?22:3);var parts=bookFont.split(Component.literal(r.label()),Math.max(20,x+w-tx-3));int h=Math.max(r.heading()?15:21,parts.size()*12+5);if(y+h>top&&y<bottom){if(r.heading())BookSkin.heading(g,x,y,w,h);else if(r.action()!=null&&mx>=x&&mx<x+w&&my>=Math.max(y,top)&&my<Math.min(y+h,bottom))g.fill(x,y,x+w,y+h,0xffe1c796);if(!r.key().isEmpty()){var item=recipes.icon(r.key());if(item.isEmpty()&&r.key().startsWith("fluid/"))item=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET);if(!item.isEmpty())g.renderItem(item,x+2,y+2);if(mx>=x+2&&mx<x+18&&my>=Math.max(top+1,y+2)&&my<Math.min(bottom-1,y+18)){tooltip.add(Component.literal(recipes.name(r.key())));tooltip.add(Component.literal(r.label()));}}int ty=y+3;for(var p:parts){g.drawString(bookFont,p,tx,ty,r.heading()?BookPalette.GOLD:BookPalette.INK,false);ty+=12;}if(r.action()!=null)hits.add(new Hit(x,Math.max(y,top+1),w,Math.min(y+h,bottom-1)-Math.max(y,top+1),r.action()));}y+=h+2;}g.disableScissor();maxScroll=Math.max(0,y+scroll-bottom+2);scroll=Math.min(scroll,maxScroll);g.drawString(bookFont,bookFont.plainSubstrByWidth(message.isBlank()?UiText.t("Clic: abrir proceso o consultar EMI · Rueda: desplazar"):message,width-24),12,bottom+3,BookPalette.MUTED,false);super.render(g,mx,my,dt);if(!tooltip.isEmpty())g.renderComponentTooltip(bookFont,tooltip,mx,my);}
    @Override public boolean mouseClicked(double x,double y,int b){if(super.mouseClicked(x,y,b))return true;if(b==0)for(Hit h:hits)if(h.at(x,y)){h.action().run();return true;}return false;}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){scroll=Math.max(0,Math.min(maxScroll,scroll-(int)Math.signum(dy)*36));return true;}
}
