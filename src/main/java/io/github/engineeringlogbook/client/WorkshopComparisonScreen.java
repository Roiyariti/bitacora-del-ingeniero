package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.core.IndustrialLab;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;
final class WorkshopComparisonScreen extends EngineeringPanel {
 private final Map<String,Long> before,after,required;private boolean equipment;private int scroll;private List<String> lines=List.of();
 WorkshopComparisonScreen(WorkshopScreen parent,Map<String,Long> before,Map<String,Long> after,Map<String,Long> required){super(parent,"Comparador industrial");this.before=Map.copyOf(before);this.after=Map.copyOf(after);this.required=Map.copyOf(required);rebuild();}
 private void rebuild(){List<String> list=new ArrayList<>();if(equipment){IndustrialLab.needs(required,after).forEach((k,n)->list.add(k+" · "+n.owned()+" / "+n.required()+" · -"+n.missing()));}else IndustrialLab.diff(before,after).forEach((k,d)->list.add(k+" · +"+d.added()+" / -"+d.removed()));lines=List.copyOf(list);scroll=0;}
 @Override protected void init(){prepare();int w=(width-28)/3;button(12,27,w,"Ampliación",()->{equipment=false;rebuild();});button(14+w,27,w,"Proyecto",()->{equipment=true;rebuild();});button(16+2*w,27,w,"Volver",this::onClose);}
 private int rows(){return Math.max(1,(height-79)/14);}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){background(g);line(g,UiText.t(equipment?"Equipo colocado / requerido / faltante":"Materiales añadidos y retirados desde la carga"),14,51,width-28,GOLD);for(int i=0;i<rows()&&i+scroll<lines.size();i++)line(g,lines.get(i+scroll),14,66+i*14,width-28,INK);if(lines.isEmpty())line(g,UiText.t("Sin elementos"),14,66,width-28,MUTED);super.render(g,mx,my,dt);}
 @Override public boolean mouseScrolled(double x,double y,double dx,double dy){scroll=Math.max(0,Math.min(Math.max(0,lines.size()-rows()),scroll-(int)Math.signum(dy)*3));return true;}
}
