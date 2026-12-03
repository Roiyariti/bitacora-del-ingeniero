package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.Node;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

/** Read-only, scrollable process explanation, available from both book and sheet. */
final class ProcessGuideScreen extends Screen {
    private net.minecraft.client.gui.Font bookFont;
    private static final int INK=BookPalette.INK,MUTED=BookPalette.MUTED,GOLD=BookPalette.GOLD,PAPER=BookPalette.PAPER;
    private record Line(String text,String key,boolean heading){}
    private final Screen parent;private final RecipeCatalog recipes;private final Node node;
    private final List<Line> lines=new ArrayList<>();private final List<Hit> hits=new ArrayList<>();
    private record Hit(int x,int y,int w,int h,String key){boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
    private int scroll,maxScroll,left,right,top,bottom;private String message="";
    ProcessGuideScreen(LogbookScreen parent,RecipeCatalog recipes,Node node){this(parent,recipes,node,parent);}
    ProcessGuideScreen(LogbookScreen book,RecipeCatalog recipes,Node node,Screen parent){super(Component.literal(UiText.t("Guía del proceso")));this.parent=parent;this.recipes=recipes;this.node=node;build();}
    private static String f(double v){return String.format(Locale.ROOT,"%.1f",v);}
    private String amount(String key,long value){return value+(key.startsWith("fluid/")?" mB":UiText.t(" unidades"));}
    private void heading(String s){lines.add(new Line(s,"",true));}private void line(String s){lines.add(new Line(s,"",false));}private void item(String k,String s){lines.add(new Line(s,k,false));}
    private void build(){
        heading(UiText.t("Objetivo"));item(node.material,recipes.name(node.material)+" · "+amount(node.material,node.demand));
        if(node.method==null){heading(UiText.t("Suministro"));line(UiText.legacy(node.reason));line(node.reason.equals("Elegir método")?UiText.t("Selecciona un método en el panel de detalles de la bitácora para desarrollar esta rama."):UiText.t("Consigue este material fuera de esta etapa y suminístralo al proceso que lo necesita."));return;}
        var m=node.method;heading(UiText.t("Equipo necesario · ")+UiText.machine(m.machine()));
        Map<String,Long> equipment=new LinkedHashMap<>();for(String k:recipes.equipment(m))equipment.merge(k,Math.max(1,node.machines),Long::sum);equipment.forEach((k,v)->item(k,recipes.name(k)+" · ×"+v+UiText.t(" (estimado)")));
        line(node.machines>0?node.machines+UiText.t(" estaciones estimadas")+(m.kinetic()?" · "+node.rpm+" RPM":""):UiText.t("Proceso manual / sin estación cinética."));
        heading(UiText.t("Preparación y ejecución"));if(!m.note().isBlank())line(m.note());int step=1;for(String s:ProcessGuide.steps(m.machine()))line((step++)+". "+UiText.t(s));
        heading(UiText.t("Entradas por operación y total del proyecto"));
        for(int i=0;i<m.inputs().size();i++){var in=m.inputs().get(i);String k=node.chosenInputs.get(i);item(k,recipes.name(k)+" · "+amount(k,in.amount())+UiText.t(" por operación · ")+amount(k,Planner.timesForDisplay(node.operations,in.amount()))+UiText.t(" en total")+(in.options().size()>1?UiText.t(" · alternativa seleccionada"):""));}
        if(m.inputs().isEmpty())line(UiText.t("Sin ingredientes consumidos por operación en el modelo de planificación."));
        for(String k:m.reusable())item(k,UiText.t("Preparación / reutilizable: ")+recipes.name(k));
        heading(UiText.t("Resultados"));if(m.probabilistic())item(node.material,recipes.name(node.material)+" · ~"+f(m.expectedYield())+UiText.t(" por operación · ")+"~"+f(Planner.expectedOutput(node))+" · "+UiText.t("Resultado esperado; no garantizado"));else item(node.material,recipes.name(node.material)+" · "+amount(node.material,m.yield())+UiText.t(" por operación · ")+amount(node.material,node.produced)+UiText.t(" producidas en total"));
        line(UiText.t("Sobrante previsto: ")+amount(node.material,node.surplus));
        for(var out:recipes.yields(m))if(Double.isFinite(out.chance())&&out.chance()!=1)item(out.key(),recipes.name(out.key())+" ×"+out.amount()+" · "+UiText.t("Probabilidad: ")+String.format(Locale.ROOT,"%.3f%%",out.chance()*100)+" · "+UiText.t("Esperado por operación: ")+String.format(Locale.ROOT,"%.4f",out.amount()*out.chance()));
        for(var co:m.coproducts().entrySet())item(co.getKey(),UiText.t("Coproducto garantizado: ")+recipes.name(co.getKey())+" · "+amount(co.getKey(),Planner.timesForDisplay(node.operations,co.getValue()))+UiText.t(" en total (crédito externo si procede)"));
        heading(UiText.t("Capacidad estimada"));line(UiText.t("Operaciones: ")+node.operations+UiText.t(" · Tiempo/op: ")+f(node.seconds)+" s");
        line(UiText.t("Capacidad por estación: ")+f(node.rate)+UiText.t("/min · Total: ")+f(node.rate*Math.max(1,node.machines))+"/min");
        line(UiText.t("Ocupación: ")+f(node.utilization*100)+UiText.t("% · Estrés: ")+f(node.stress)+" SU");
        heading(UiText.t("Receta y limitaciones"));line(m.id());if(!m.note().isBlank())line(m.note());line(UiText.t("Guía general de montaje y operación. Verifica la receta, condiciones y orientación en EMI/Ponder. No simula físicamente el mecanismo."));
    }
    @Override protected void init(){bookFont=BookTypography.create(this.font);left=Math.max(12,width/12);right=width-left;top=39;bottom=height-37;
        int w=(right-left-6)/3;addRenderableWidget(new GuideButton(left,height-26,w,UiText.t("Volver"),this::onClose));addRenderableWidget(new GuideButton(left+w+3,height-26,w,UiText.t("Receta en EMI"),()->{String status=recipes.emiMethod(node);if(!status.isEmpty())message=UiText.legacy(status);}));addRenderableWidget(new GuideButton(left+2*w+6,height-26,w,UiText.t("Copiar guía"),()->{StringBuilder s=new StringBuilder();for(Line l:lines)s.append(l.text()).append('\n');minecraft.keyboardHandler.setClipboard(s.toString());message=UiText.t("Guía copiada");}));}
    private final class GuideButton extends Button {
        GuideButton(int x,int y,int w,String label,Runnable action){super(x,y,w,18,Component.literal(label),b->action.run(),DEFAULT_NARRATION);}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.control(g,getX(),getY(),getWidth(),getHeight(),isHovered?0xfff3e7c5:0xffdfd1ae,BookPalette.EDGE,isHovered||isFocused(),false);String s=bookFont.plainSubstrByWidth(getMessage().getString(),getWidth()-4);g.drawString(bookFont,s,getX()+(getWidth()-bookFont.width(s))/2,getY()+5,INK,false);}
    }
    private void show(String key){if(!recipes.emi(key))message=UiText.t("EMI no disponible para ")+recipes.name(key);}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float dt){}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        BookSkin.draw(g,width,height,width/2,8,true);BookSkin.heading(g,left,12,right-left,20);g.drawString(bookFont,UiText.t("Guía del proceso"),left+5,17,GOLD,false);BookSkin.panel(g,left,top,right-left,bottom-top,PAPER);
        int x=left+6,w=right-left-19,y=top+4-scroll;hits.clear();g.enableScissor(left+2,top+1,right-3,bottom-1);
        for(Line l:lines){if(l.heading()){y+=3;if(y+14>=top&&y<bottom){BookSkin.heading(g,x,y,w,14);g.drawString(bookFont,l.text(),x+3,y+3,GOLD,false);}y+=18;continue;}
            boolean icon=!l.key().isEmpty();int tx=x+(icon?23:1);var text=bookFont.split(Component.literal(l.text()),Math.max(20,w-(icon?24:2)));int height=Math.max(icon?21:12,text.size()*12+3);
            if(y+height>=top&&y<bottom){if(icon){ItemStack stack=recipes.icon(l.key());if(stack.isEmpty()&&l.key().startsWith("fluid/"))stack=new ItemStack(Items.BUCKET);if(!stack.isEmpty())g.renderItem(stack,x+1,y+1);int yy=Math.max(y,top+1);int end=Math.min(y+height,bottom-1);if(end>yy)hits.add(new Hit(x,yy,w,end-yy,l.key()));}
                int yy=y+3;for(var part:text){if(yy+9>=top&&yy<bottom)g.drawString(bookFont,part,tx,yy,INK,false);yy+=12;}}
            y+=height;
        }g.disableScissor();maxScroll=Math.max(0,y+scroll-bottom+5);scroll=Math.min(maxScroll,scroll);
        if(maxScroll>0){int h=bottom-top-4,thumb=Math.max(8,(int)((long)h*h/(h+maxScroll))),pos=(int)((long)(h-thumb)*scroll/maxScroll);g.fill(right-6,top+2,right-3,bottom-2,0xffc6ae80);g.fill(right-6,top+2+pos,right-3,top+2+pos+thumb,GOLD);}
        String footer=message.isBlank()?UiText.t("Rueda: desplazar · Clic en una entrada: EMI"):message;g.drawString(bookFont,bookFont.plainSubstrByWidth(footer,right-left),left,bottom+3,MUTED,false);
        super.render(g,mx,my,dt);for(Hit h:hits)if(h.contains(mx,my)){g.renderComponentTooltip(bookFont,List.of(Component.literal(recipes.name(h.key())),Component.literal(UiText.t("Clic: consultar en EMI"))),mx,my);break;}
    }
    @Override public boolean mouseClicked(double x,double y,int b){if(super.mouseClicked(x,y,b))return true;if(b==0)for(Hit h:hits)if(h.contains(x,y)){show(h.key());return true;}return false;}
    @Override public boolean mouseScrolled(double x,double y,double sx,double sy){scroll=Math.max(0,Math.min(maxScroll,scroll-(int)Math.signum(sy)*36));return true;}
}
