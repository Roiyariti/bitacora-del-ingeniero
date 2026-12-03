package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.BookNetwork;
import io.github.engineeringlogbook.core.GuideFlow;
import io.github.engineeringlogbook.core.Planner.*;
import io.github.engineeringlogbook.core.Planner;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Route tab; the physical sheet shares one session and progress with its graph tab. */
final class GuidedPlanScreen extends EngineeringPanel {
    private final LogbookScreen book;private final RecipeCatalog recipes;private final Project project;private final Result result;private final boolean sheet,valid;
    private final List<Node> steps;private final EmiRecipePreview preview=new EmiRecipePreview();
    private Map<String,Long> stock=Map.of();private int index,offset,ticks,detailOffset;private boolean detail;
    private Button confirm,export,guide,emi;private Set<String> revealed=Set.of();private int split,top,bottom;
    GuidedPlanScreen(LogbookScreen book,RecipeCatalog recipes,Project project,Result result,boolean sheet){super(book,"Ruta de fabricación");this.book=book;this.recipes=recipes;this.project=project;this.result=result;this.sheet=sheet;steps=GuideFlow.order(result,project);valid=!project.guided||project.guideSignature.equals(GuideFlow.signature(result));snapshot();nextOpen();}
    void receive(BookNetwork.Reply reply){book.receive(reply);if(reply.ok()&&sheet)nextOpen();}
    private boolean progressive(){return sheet&&book.progressiveSheet();}
    private Set<String> done(){return project.guided?project.done:Set.of();}
    private void snapshot(){Map<String,Long> m=new HashMap<>();var mc=net.minecraft.client.Minecraft.getInstance();if(mc.player!=null){var inv=mc.player.getInventory();for(int i=0;i<Math.min(36,inv.getContainerSize());i++){var s=inv.getItem(i);if(!s.isEmpty())m.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),(long)s.getCount(),Long::sum);}var s=mc.player.getOffhandItem();if(!s.isEmpty())m.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),(long)s.getCount(),Long::sum);}stock=Map.copyOf(m);}
    private Node current(){return steps.get(index);}
    private int rows(){return Math.max(1,(bottom-top-3)/26);}
    private void select(int i){index=Math.max(0,Math.min(steps.size()-1,i));detailOffset=0;if(index<offset)offset=index;if(index>=offset+rows())offset=index-rows()+1;}
    private void nextOpen(){for(int i=0;i<steps.size();i++)if(!done().contains(steps.get(i).key)){select(i);return;}select(steps.size()-1);}
    private String state(Node n){if(progressive()&&!valid)return UiText.t("Esperando etapas previas");return UiText.t(switch(progressive()?GuideFlow.serialState(steps,n,done(),revealed,stock):GuideFlow.state(n,done(),stock)){case DONE->"Completado";case LOCKED->"Esperando etapas previas";case READY->"Resultado en inventario";case AVAILABLE->"Por conseguir";});}
    @Override protected void init(){prepare();if(progressive()){int inset=width>=400?16:width>=320?12:8;for(var t:BookHeaderLayout.of(width,inset,true,true).tabs()){Runnable action=switch(t.key()){case "Nodos"->book::showGuideGraph;case "Detalle"->book::showGuideDetails;case "Útiles"->book::showGuideTools;default->()->{};};tab(t.x(),t.width(),t.key(),t.key().equals("Ruta de fabricación"),action);}}split=Math.max(105,width/3);top=61;bottom=height-53;int w=Math.max(20,(width-32)/5);button(12,27,w,"Anterior",()->select(index-1));button(14+w,27,w,"Siguiente",()->select(index+1));button(16+2*w,27,w,"Próxima pendiente",this::nextOpen);button(18+3*w,27,w,"Actualizar",this::snapshot);button(20+4*w,27,w,progressive()?"Cerrar":"Volver",this::onClose);
        int bw=Math.max(20,(width-32)/4);confirm=button(12,height-44,bw,"Marcar completada",()->{if(valid&&Planner.guideable(result)&&book.guideEditable()&&GuideFlow.canAdvance(steps,current().key,done())&&done().containsAll(current().children.keySet()))book.updateGuide(GuideFlow.serialToggle(steps,current().key,done()));});
        export=button(14+bw,height-44,bw,sheet?"Desmarcar etapa":"Exportar proceso",()->{if(sheet){if(revealed.contains(current().key))book.updateGuide(GuideFlow.serialToggle(steps,current().key,done()));}else book.exportProcess();});
        if(progressive())export.setTooltip(net.minecraft.client.gui.components.Tooltip.create(UiText.component("Desmarcar elimina esta etapa y las posteriores")));
        guide=button(16+2*bw,height-44,bw,"Guía del proceso",()->{if(!book.guidePending())minecraft.setScreen(new ProcessGuideScreen(book,recipes,current(),this));});
        emi=button(18+3*bw,height-44,bw,"Receta / Datos",()->{detail=!detail;detailOffset=0;});select(index);
    }
    @Override public void tick(){book.guideTick();if(++ticks>=10){ticks=0;snapshot();}}
    @Override public void onClose(){if(book.guidePending())return;if(progressive())book.closeGuideSheet();else super.onClose();}
    private void tab(int x,int w,String label,boolean selected,Runnable action){RouteTab tab=new RouteTab(x,w,label,selected,action);tab.setTooltip(net.minecraft.client.gui.components.Tooltip.create(UiText.component(label)));addRenderableWidget(tab);}
    @Override void background(GuiGraphics g){if(!progressive()){super.background(g);return;}BookSkin.draw(g,width,height,width/2,8,true);BookSkin.heading(g,12,8,width-24,15);int inset=width>=400?16:width>=320?12:8;line(g,getTitle().getString(),inset+4,12,BookHeaderLayout.of(width,inset,true,true).titleWidth(),GOLD);}
    private final class RouteTab extends Button {private final String label;private final boolean selected;RouteTab(int x,int w,String label,boolean selected,Runnable action){super(x,4,w,17,UiText.component(label),b->action.run(),DEFAULT_NARRATION);this.label=label;this.selected=selected;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.bookmark(g,getX(),getY(),getWidth(),getHeight(),BookSkin.bookmarkColor(label),isHovered?1:0,selected);String title=bookFont.plainSubstrByWidth(UiText.t(label.equals("Ruta de fabricación")?"Ruta":label),Math.max(0,getWidth()-6));g.drawString(bookFont,title,getX()+(getWidth()-bookFont.width(title))/2,getY()+3,0xffffedcf,false);}
    }
    private void item(GuiGraphics g,String key,int x,int y,int mx,int my,List<Component> tip,String context){var stack=recipes.icon(key);if(!stack.isEmpty())g.renderItem(stack,x,y);if(mx>=x&&mx<x+16&&my>=y&&my<y+16){tip.add(Component.literal(recipes.name(key)));tip.add(Component.literal(context));}}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){background(g);preview.beginFrame();Node n=current();revealed=progressive()&&valid?GuideFlow.revealed(steps,done()):Set.of();long complete=progressive()?revealed.size():steps.stream().filter(a->done().contains(a.key)).count();int bw=width-24;line(g,project.name+" · "+complete+" / "+steps.size()+" · "+UiText.t("Etapas"),12,49,bw-100,GOLD);g.fill(width-102,49,width-12,55,0xffd7c7a5);g.fill(width-102,49,width-102+(int)(90*complete/Math.max(1,steps.size())),55,0xff4b805d);
        BookSkin.panel(g,12,top,split-16,Math.max(1,bottom-top),PAPER);BookSkin.panel(g,split,top,width-split-12,Math.max(1,bottom-top),PAPER);List<Component> tip=new ArrayList<>();
        g.enableScissor(13,top+1,split-5,bottom-1);for(int i=offset;i<Math.min(steps.size(),offset+rows());i++){Node step=steps.get(i);int y=top+2+(i-offset)*26;boolean completed=progressive()?revealed.contains(step.key):done().contains(step.key);boolean locked=progressive()&&!completed&&!GuideFlow.canAdvance(steps,step.key,done());int color=completed?0xffc6d8b1:i==index?0xffe6c98f:locked?0xffe2dac9:0xffeee0c1;g.fill(14,y,split-6,y+24,color);g.fill(14,y,16,y+24,i==index?GOLD:EDGE);item(g,step.material,19,y+4,mx,my,tip,step.demand+recipes.unit(step.material));line(g,(completed?"✓ ":locked?"· ":"→ ")+(i+1)+". "+recipes.name(step.material),39,y+3,split-49,INK);line(g,state(step),39,y+14,split-49,MUTED);}g.disableScissor();
        int x=split+5,w=width-x-17,y=top+5;g.enableScissor(split+1,top+1,width-13,bottom-1);
        line(g,(index+1)+" / "+steps.size()+" · "+recipes.name(n.material),x,y,w,GOLD);y+=13;item(g,n.material,x,y,mx,my,tip,n.demand+recipes.unit(n.material));long own=stock.getOrDefault(n.material,0L);line(g,n.demand+recipes.unit(n.material)+" · "+(n.material.startsWith("fluid/")?UiText.t("Fluido: revisión manual"):UiText.t("Inventario: ")+own),x+20,y+4,w-20,INK);y+=21;
        line(g,state(n),x,y,w,INK);y+=13;if(!valid){line(g,UiText.t("Las recetas cambiaron; exporta una guía nueva"),x,y,w,GOLD);y+=13;}
        if(n.method==null){line(g,UiText.legacy(n.reason),x,y,w,INK);y+=13;line(g,UiText.t("Consigue el material antes de continuar"),x,y,w,MUTED);}
        else{line(g,UiText.machine(n.method.machine())+" · "+n.machines+" · "+n.operations+" op"+(n.method.kinetic()?" · "+n.rpm+" RPM":""),x,y,w,INK);y+=13;
            if(n.method.probabilistic()){line(g,UiText.t("Resultado esperado; no garantizado"),x,y,w,GOLD);y+=12;}
            if(!detail&&bottom-y>=45){int h=Math.min(118,Math.max(24,bottom-y-28));preview.draw(g,recipes,n,x,y,w,h,mx,my,dt);y+=h+4;line(g,UiText.t("Consulta la guía para el montaje y los ingredientes"),x,y,w,MUTED);}
            else{List<String> lines=new ArrayList<>();lines.add(UiText.t("Equipo necesario"));Map<String,Long> equip=new LinkedHashMap<>();for(String k:recipes.equipment(n.method))equip.merge(k,Math.max(1,n.machines),Long::sum);for(var e:equip.entrySet())lines.add(recipes.name(e.getKey())+" ×"+e.getValue()+" · "+UiText.t("Inventario: ")+stock.getOrDefault(e.getKey(),0L));for(String k:n.method.reusable())lines.add(UiText.t("Preparación / reutilizable: ")+recipes.name(k));lines.add(UiText.t("Entradas / total bruto"));for(var e:n.children.entrySet()){Node child=result.nodes().get(e.getKey());lines.add(recipes.name(child.material)+" ×"+Planner.timesForDisplay(n.operations,e.getValue())+recipes.unit(child.material)+(child.material.startsWith("fluid/")?"":" · "+UiText.t("Inventario: ")+stock.getOrDefault(child.material,0L)));}for(String s:ProcessGuide.steps(n.method.machine()))lines.addAll(bookFont.split(Component.literal(UiText.t(s)),Math.max(20,w)).stream().map(f->plain(f)).toList());for(int i=detailOffset;i<lines.size()&&y+10<bottom;i++,y+=12)line(g,lines.get(i),x,y,w,INK);}
        }g.disableScissor();boolean pending=book.guidePending();confirm.active=sheet&&valid&&Planner.guideable(result)&&!pending&&book.guideEditable()&&GuideFlow.canAdvance(steps,n.key,done())&&done().containsAll(n.children.keySet());export.active=!pending&&(!sheet||valid&&book.guideEditable()&&revealed.contains(n.key));guide.active=!pending;emi.active=!pending;
        String note=book.guideMessage();if(note.isBlank()&&!Planner.guideable(result))note=UiText.t("Resuelve los ciclos o métodos pendientes antes de exportar");if(note.isBlank())note=UiText.t(progressive()?"Completa las etapas en orden; consulta Nodos para ver tu progreso":sheet?"La comprobación no consume objetos; confirma la etapa":"Exporta a una hoja en blanco del inventario");line(g,note,12,height-19,width-24,MUTED);super.render(g,mx,my,dt);if(!preview.renderHover(g,bookFont,mx,my)&&!tip.isEmpty()&&my>=top&&my<bottom)g.renderComponentTooltip(bookFont,tip,mx,my);
    }
    private static String plain(net.minecraft.util.FormattedCharSequence seq){StringBuilder b=new StringBuilder();seq.accept((i,style,cp)->{b.appendCodePoint(cp);return true;});return b.toString();}
    @Override public boolean mouseClicked(double mx,double my,int button){if(super.mouseClicked(mx,my,button))return true;if(button==0&&mx>=12&&mx<split-4&&my>=top+2&&my<bottom){int i=offset+(int)(my-top-2)/26;if(i<steps.size())select(i);return true;}return false;}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx<split)offset=Math.max(0,Math.min(Math.max(0,steps.size()-rows()),offset-(int)Math.signum(dy)*2));else{detail=true;detailOffset=Math.max(0,Math.min(200,detailOffset-(int)Math.signum(dy)*2));}return true;}
}
