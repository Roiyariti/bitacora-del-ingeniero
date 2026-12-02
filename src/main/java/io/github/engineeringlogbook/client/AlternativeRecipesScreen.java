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

/** Browse real catalog recipes, preview a disposable plan, then explicitly commit a single lock. */
final class AlternativeRecipesScreen extends Screen {
    private final LogbookScreen parent; private final RecipeCatalog recipes; private final Project project;
    private final String material; private final Runnable changed; private final List<Method> methods;
    private final EmiRecipePreview preview=new EmiRecipePreview();
    private final Result baseline; private final Metrics before; private final Map<String,Result> trials=new LinkedHashMap<>(8,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<String,Result> e){return size()>8;}
    };
    private Font bookFont; private int index,offset,rows,x,w,left,detail,detailW; private String notice=""; private boolean dataView;
    AlternativeRecipesScreen(LogbookScreen parent,RecipeCatalog recipes,Project project,String material,Runnable changed){
        super(UiText.component("Procesos alternativos"));this.parent=parent;this.recipes=recipes;this.project=project;this.material=material;this.changed=changed;
        methods=Planner.alternatives(recipes.catalog,material);baseline=Planner.calculate(recipes.catalog,project);before=Planner.metrics(baseline);
        Node active=baseline.nodes().get(material);if(active!=null&&active.method!=null)for(int i=0;i<methods.size();i++)if(methods.get(i).id().equals(active.method.id()))index=i;
    }
    private Result trial(){return trials.computeIfAbsent(methods.get(index).id(),id->Planner.previewMethod(recipes.catalog,project,material,id));}
    private Node candidate(){return trial().nodes().get(material);}
    private boolean usable(){Node n=candidate();return n!=null&&n.method!=null&&n.method.id().equals(methods.get(index).id());}
    @Override protected void init(){bookFont=BookTypography.create(font);w=Math.min(570,width-20);x=(width-w)/2;left=Math.max(75,Math.min(170,w/3));detail=x+left+7;detailW=w-left-7;
        rows=Math.max(1,(height-65)/26);offset=Math.max(0,Math.min(offset,Math.max(0,methods.size()-rows)));if(index<offset)offset=index;if(index>=offset+rows)offset=index-rows+1;
        for(int i=offset;i<Math.min(methods.size(),offset+rows);i++){final int j=i;Method m=methods.get(i);String input=m.inputs().isEmpty()?"":recipes.name(m.inputs().getFirst().options().getFirst());
            add(x,31+(i-offset)*26,left,24,methodLabel(m)+"\n"+input,()->{index=j;notice="";refresh();},i==index);}
        int nav=(left-3)/2;add(x,height-30,nav,18,"‹",()->move(-1),false);add(x+nav+3,height-30,left-nav-3,18,"›",()->move(1),false);
        int bw=(detailW-4)/2;Button apply=add(detail,height-30,bw,18,UiText.t("Usar este proceso"),()->{Planner.selectMethod(recipes.catalog,project,material,methods.get(index).id());changed.run();onClose();},true);apply.active=usable();
        add(detail+bw+4,height-30,detailW-bw-4,18,UiText.t("Volver"),this::onClose,false);
        int tw=(detailW-6)/3;
        add(detail,31,tw,16,UiText.t("Automático"),()->{project.methods.remove(material);project.external.remove(material);changed.run();onClose();},false);
        Button emi=add(detail+tw+3,31,tw,16,"EMI",()->{notice=recipes.emiMethod(candidate());},false);emi.active=usable();
        add(detail+2*(tw+3),31,detailW-2*(tw+3),16,dataView?UiText.t("Receta"):UiText.t("Datos"),()->{dataView=!dataView;refresh();},dataView);
    }
    private String methodLabel(Method m){return m.machine().equals("Molino")?UiText.t("Fresado"):UiText.machine(m.machine());}
    private void move(int d){index=Math.max(0,Math.min(methods.size()-1,index+d));notice="";refresh();}
    private void refresh(){clearWidgets();init();}
    private Button add(int x,int y,int w,int h,String label,Runnable action,boolean selected){return addRenderableWidget(new ChoiceButton(x,y,w,h,label,action,selected));}
    private final class ChoiceButton extends Button {
        private final boolean selected;
        ChoiceButton(int x,int y,int w,int h,String label,Runnable action,boolean selected){super(x,y,w,h,Component.literal(label),b->action.run(),DEFAULT_NARRATION);this.selected=selected;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.control(g,getX(),getY(),getWidth(),getHeight(),selected?0xffc1d1ae:isHovered?0xfff3e7c5:0xffdfd1ae,0xffa38b62,isHovered||isFocused()||selected,false);String[] lines=getMessage().getString().split("\n",2);for(int i=0;i<lines.length;i++){String s=bookFont.plainSubstrByWidth(lines[i],getWidth()-6);g.drawString(bookFont,s,getX()+3,getY()+(lines.length==1?(getHeight()-9)/2:3+i*10),active?0xff292e2b:0xff807667,false);}}
    }
    private void text(GuiGraphics g,String s,int x,int y,int max,int color){g.drawString(bookFont,bookFont.plainSubstrByWidth(s,Math.max(0,max)),x,y,color,false);}
    private void item(GuiGraphics g,String key,int x,int y,int mx,int my,List<Component> tip){var stack=recipes.icon(key);if(!stack.isEmpty())g.renderItem(stack,x,y);if(mx>=x&&mx<x+16&&my>=y&&my<y+16)tip.add(Component.literal(recipes.name(key)));}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float dt){}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        BookSkin.draw(g,width,height,width/2,8,true);BookSkin.heading(g,x,7,w,17);text(g,UiText.t("Procesos alternativos")+" · "+recipes.name(material)+" · "+(index+1)+"/"+methods.size(),x+4,11,w-8,0xff795122);
        Method m=methods.get(index);Node n=candidate();Metrics a=Planner.metrics(trial());Node active=baseline.nodes().get(material);boolean current=active!=null&&active.method!=null&&active.method.id().equals(m.id());
        List<Component> tip=new ArrayList<>();int y=51;BookSkin.panel(g,detail,y,detailW,height-y-35,0xfff4e8cc);text(g,methodLabel(m)+(current?" · "+UiText.t("Proceso actual"):""),detail+4,y+4,detailW-8,0xff795122);
        y+=17;int xx=detail+5;for(int i=0;i<m.inputs().size()&&xx+39<detail+detailW-52;i++){Input in=m.inputs().get(i);String key=n!=null&&i<n.chosenInputs.size()?n.chosenInputs.get(i):in.options().getFirst();item(g,key,xx,y,mx,my,tip);text(g,"x"+in.amount(),xx+17,y+4,23,0xff292e2b);xx+=42;}
        text(g,"→",detail+detailW-52,y+4,12,0xff795122);item(g,material,detail+detailW-39,y,mx,my,tip);text(g,"x"+m.yield(),detail+detailW-22,y+4,20,0xff292e2b);y+=19;
        int end=height-36;int ph=Math.max(0,end-y-(height<225?0:49));if(!dataView&&ph>=25&&usable()) {BookSkin.panel(g,detail+3,y,detailW-6,ph,0xfff9edcf);if(!preview.draw(g,recipes,n,detail+3,y,detailW-6,ph,mx,my,dt))text(g,UiText.t("Vista EMI no disponible"),detail+7,y+4,detailW-14,0xff53605a);y+=ph+3;}
        if(y+9<end){text(g,UiText.t("Plano completo")+" · "+a.items()+" "+UiText.t("objetos")+" ("+delta(a.items()-before.items())+")",detail+5,y,detailW-10,0xff292e2b);y+=11;}
        if(y+9<end){text(g,a.machines()+" "+UiText.t("máquinas")+" · "+String.format(Locale.ROOT,"%.0f SU · %.1f s",a.stress(),a.workSeconds()),detail+5,y,detailW-10,0xff292e2b);y+=11;}
        if(y+9<end){text(g,a.fluid()+" mB · "+UiText.t("Pendientes: ")+a.unresolved(),detail+5,y,detailW-10,0xff53605a);y+=11;}
        if(y+9<end){String warning=!notice.isEmpty()?notice:a.infestedDemand()>0?UiText.t("Requiere bloques infestados"):a.unresolved()>0?UiText.t("Revisar dependencias"):m.id();text(g,warning,detail+5,y,detailW-10,0xff795122);}
        if(mx>=x&&mx<x+left&&my>=31&&my<31+rows*26){int row=(my-31)/26;int i=offset+row;if(i<methods.size()){Method hovered=methods.get(i);tip.add(Component.literal(methodLabel(hovered)));for(Input in:hovered.inputs().stream().limit(8).toList())tip.add(Component.literal(in.amount()+" × "+recipes.name(in.options().getFirst())));tip.add(Component.literal(hovered.id()));}}
        super.render(g,mx,my,dt);if(!tip.isEmpty())g.renderComponentTooltip(bookFont,tip,mx,my);
    }
    private static String delta(long v){return (v>0?"+":"")+v;}
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){if(sy!=0){move(sy>0?-1:1);return true;}return super.mouseScrolled(mx,my,sx,sy);}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
