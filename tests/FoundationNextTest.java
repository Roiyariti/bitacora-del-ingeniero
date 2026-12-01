import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.WorkshopDesign.Link;
import io.github.engineeringlogbook.core.KineticPlacement.*;
import io.github.engineeringlogbook.core.GroupEdit.Operation;
import io.github.engineeringlogbook.core.PowerSources.Kind;
import java.util.*;
public class FoundationNextTest {
 static int checks;
 static void check(boolean v){checks++;if(!v)throw new AssertionError("check "+checks);}
 static Cell c(int x,int y,int z){return new Cell(x,y,z);}
 public static void main(String[] a){
  Cell root=c(10,10,10), other=c(11,10,11);for(Axis ax:Axis.values())for(int sign:new int[]{-1,1}){Face f=new Face(ax,sign);Cell shaft=SteamLayout.target(root,f);check(shaft.equals(KineticPlacement.offset(root,ax,2*sign)));for(Axis out:Axis.values())check(SteamLayout.accepts(root,f,shaft,out)==(ax!=out));check(!SteamLayout.accepts(root,f,root,ax));}
  check(!SteamLayout.accepts(c(0,0,0),new Face(Axis.X,-1),c(-2,0,0),Axis.Y));
  check(PowerSources.initial(Kind.WINDMILL,32)==0);check(PowerSources.initial(Kind.STEAM,32)==48);for(int n=-256;n<=256;n++){check(Math.abs(PowerSources.normalize(Kind.WINDMILL,n,32))<=16);check(PowerSources.normalize(Kind.STEAM,n,32)==Integer.signum(n)*48);}
  int rpm=0;Set<Integer> speeds=new HashSet<>();for(int i=0;i<13;i++){speeds.add(rpm);rpm=PowerSources.cycleWindmill(rpm);}check(speeds.size()==13&&rpm==0);
  WorkshopDesign<String> d=new WorkshopDesign<>(s->s.equals("motor")?32:null);check(d.put(root,"motor"));check(d.motorSettings().get(root)==32);check(d.setMotor(root,-128));check(d.undo());check(d.motorSettings().get(root)==32);check(d.redo());check(d.motorSettings().get(root)==-128);
  d.beginStroke();d.put(root,null);d.put(other,"motor");d.setMotor(other,-128);d.endStroke();check(!d.motorSettings().containsKey(root)&&d.motorSettings().get(other)==-128);check(d.undo());check(d.get(root).equals("motor")&&d.get(other)==null&&d.motorSettings().get(root)==-128);check(d.redo());check(d.motorSettings().get(other)==-128);d.put(other,null);d.put(other,"motor");check(d.motorSettings().get(other)==32);d.replace(Map.of(root,"motor"));d.loadMotorSettings(Map.of(root,64));check(d.motorSettings().get(root)==64&&!d.undo());
  Set<Cell> group=Set.of(root,other);Set<Link> links=Set.of(new Link(root,other));for(Operation op:Operation.values()){var plan=GroupEdit.plan(group,links,group,op);check(plan.mapping().size()==2&&new HashSet<>(plan.mapping().values()).size()==2);check(plan.internalLinks().contains(new Link(plan.mapping().get(root),plan.mapping().get(other))));}
  check(GroupEdit.plan(group,links,group,Operation.MIRROR_X).mapping().get(root).equals(c(11,10,10)));check(GroupEdit.plan(group,links,group,Operation.MOVE_UP).mapping().get(root).equals(c(10,11,10)));
  try{GroupEdit.plan(Set.of(c(0,0,0)),Set.of(),Set.of(c(0,0,0)),Operation.MOVE_DOWN);throw new AssertionError();}catch(IllegalArgumentException ok){checks++;}
  check(WorkshopView.extent(group).equals(new WorkshopView.Extent(2,1,2,2)));check(WorkshopView.extent(Set.of()).blocks()==0);for(var l:WorkshopView.Layers.values())for(int y=0;y<32;y++){check(l.contains(c(0,y,0),10)==(l==WorkshopView.Layers.ALL||l==WorkshopView.Layers.BELOW&&y<=10||l==WorkshopView.Layers.SINGLE&&y==10));}
  System.out.println("FoundationNextTest: "+checks+" checks passed");
 }
}
