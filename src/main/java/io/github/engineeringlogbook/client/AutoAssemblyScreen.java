package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.core.AssemblyPlan;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.*;
/** Recipe-derived preview, no changes until the player chooses to install. */
final class AutoAssemblyScreen extends EngineeringPanel {
 private final LogbookScreen book;private final RecipeCatalog catalog;private final AssemblyPlan plan;private int scroll;
 AutoAssemblyScreen(LogbookScreen book,RecipeCatalog catalog,AssemblyPlan plan){super(book,"Montaje automático");this.book=book;this.catalog=catalog;this.plan=plan;}
 @Override protected void init(){prepare();int w=(width-32)/2;button(12,height-35,w,"Montar en taller",()->book.buildAssembly(plan));button(16+w,height-35,w,"Volver",this::onClose);}
 private record Row(String item,String title,String detail){}
 private List<Row> rows(){List<Row> out=new ArrayList<>();out.add(new Row(plan.base().options().getFirst(),UiText.t("Pieza inicial"),names(plan.base().options())));int i=0;for(var step:plan.steps()){String detail=step.additions().isEmpty()?UiText.t("Sin ingrediente adicional"):String.join(" + ",step.additions().stream().map(a->names(a.options())+" ×"+a.amount()).toList());out.add(new Row(step.machine(),(++i)+" · "+catalog.name(step.machine()),detail));}for(var reward:plan.rewards())out.add(new Row(reward.item(),catalog.name(reward.item())+" ×"+reward.count(),String.format(Locale.ROOT,"%.2f%%",100*plan.chance(reward))));return out;}
 private String names(List<String> ids){return String.join(" / ",ids.stream().map(catalog::name).toList());}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){background(g);line(g,catalog.name(plan.rewards().getFirst().item())+" · "+plan.steps().size()+" × "+plan.loops(),15,30,width-30,GOLD);line(g,UiText.t("Una estación por paso; retorno virtual entre ciclos."),15,44,width-30,MUTED);line(g,UiText.t("Motores creativos de prueba; no consume recursos reales."),15,57,width-30,MUTED);var rows=rows();int max=Math.max(1,(height-112)/25);List<Component> tip=null;for(int i=0;i<max&&i+scroll<rows.size();i++){Row r=rows.get(i+scroll);int y=72+i*25;g.fill(14,y,width-14,y+23,0xffe4d3ae);var icon=catalog.icon(r.item());if(!icon.isEmpty())g.renderItem(icon,17,y+3);line(g,r.title(),38,y+3,width-55,INK);line(g,r.detail(),38,y+13,width-55,MUTED);if(mx>=14&&mx<width-14&&my>=y&&my<y+23)tip=List.of(Component.literal(r.title()),Component.literal(r.detail()));}super.render(g,mx,my,dt);if(tip!=null)g.renderComponentTooltip(bookFont,tip,mx,my);}
 @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){scroll=Math.max(0,Math.min(Math.max(0,rows().size()-Math.max(1,(height-112)/25)),scroll-(int)Math.signum(dy)));return true;}
}
