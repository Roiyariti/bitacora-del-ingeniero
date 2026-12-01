import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.WorkshopDesign.Link;
import io.github.engineeringlogbook.core.KineticPreviewGraph.Edge;
import io.github.engineeringlogbook.core.PowerSources.Kind;
import java.util.*;
public class PowerStageTest {
 static int checks;
 static void check(boolean v){checks++;if(!v)throw new AssertionError("check "+checks);}
 static Cell c(int x,int y,int z){return new Cell(x,y,z);}
 public static void main(String[] args){
  check(PowerSources.initial(Kind.LARGE_WATER,32)==4);check(PowerSources.initial(Kind.WATER,32)==8);check(PowerSources.initial(Kind.CRANK,32)==0);
  for(Kind k:List.of(Kind.LARGE_WATER,Kind.WATER,Kind.CRANK)){int n=PowerSources.toggle(k,0,32);check(n>0);check(PowerSources.toggle(k,n,32)==0);check(PowerSources.reverse(k,n,32)==-n);check(PowerSources.normalize(k,-256,32)==-n);}
  var a=c(3,3,3);var b=c(4,3,3);var d=c(5,3,3);var x=c(8,3,3);var y=c(9,3,3);
  Map<Cell,List<Edge>> graph=Map.of(a,List.of(new Edge(b,1)),b,List.of(new Edge(a,1),new Edge(d,-2)),d,List.of(new Edge(b,-.5)),x,List.of(new Edge(y,1)),y,List.of(new Edge(x,1)));
  var sources=Map.of(a,4d,x,32d);var rpm=KineticPreviewGraph.solve(graph,sources,256).rpm();check(rpm.get(d)==-8);check(rpm.get(y)==32);
  var impacts=Map.of(a,0d,b,0d,d,20d,x,0d,y,1d);var capacities=Map.of(a,16d,x,32d);
  var nets=KineticNetworks.inspect(graph,rpm,Set.of(),sources,impacts,capacities);check(nets.get(a).overloaded());check(nets.get(a).impact()==160);check(nets.get(a).capacity()==64);check(!nets.get(x).overloaded());
  var stopped=PowerSources.stopOverloaded(rpm,nets,true);check(stopped.get(a)==0);check(stopped.get(b)==0);check(stopped.get(d)==0);check(stopped.get(y)==32);check(PowerSources.stopOverloaded(rpm,nets,false).equals(rpm));
  var unknown=KineticNetworks.inspect(graph,rpm,Set.of(),sources,impacts,Map.of(x,32d));check(unknown.get(a).unknown());check(PowerSources.stopOverloaded(rpm,unknown,true).get(a)==4);
  var recovered=KineticNetworks.inspect(graph,rpm,Set.of(),sources,impacts,Map.of(a,64d,x,32d));check(PowerSources.stopOverloaded(rpm,recovered,true).get(d)==-8);
  for(var axis:KineticPlacement.Axis.values()){var footprint=WheelSpace.footprint(a,axis);check(footprint.size()==9);check(WheelSpace.fits(a,axis,Set.of(a)));for(Cell p:footprint)if(!p.equals(a))check(!WheelSpace.fits(a,axis,Set.of(p)));check(!WheelSpace.fits(c(0,0,0),axis,Set.of()));}
  var selection=Set.of(a,b);var link=new Link(a,b);var dup=GroupEdit.plan(selection,Set.of(link),selection,true);check(dup.mapping().get(a).equals(d));check(dup.internalLinks().contains(new Link(d,c(6,3,3))));var rot=GroupEdit.plan(selection,Set.of(link),selection,false);check(rot.mapping().get(b).equals(c(3,3,4)));check(rot.internalLinks().size()==1);
  try{GroupEdit.plan(selection,Set.of(link),Set.of(a),false);throw new AssertionError();}catch(IllegalArgumentException ok){checks++;}
  WorkshopDesign<String> design=new WorkshopDesign<>();design.paintLineChecked(c(0,1,0),c(4,1,0),"shaft",p->p.x()!=2);check(design.cells().size()==4);check(design.get(c(2,1,0))==null);
  System.out.println("PowerStageTest: "+checks+" checks passed");
 }
}
