import java.util.*;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPreviewGraph.Edge;
public class EngineeringFoundationIII {
 static int n;
 static void check(boolean b){n++;if(!b)throw new AssertionError("check "+n);}
 static Cell p(int x){return new Cell(x,0,0);}
 static Map<Cell,List<Edge>> graph(int n){var g=new LinkedHashMap<Cell,List<Edge>>();for(int i=0;i<n;i++)g.put(p(i),new ArrayList<>());return g;}
 static void edge(Map<Cell,List<Edge>> g,int a,int b,double r){g.get(p(a)).add(new Edge(p(b),r));g.get(p(b)).add(new Edge(p(a),1/r));}
 static RegulatedNetwork.Regulator r(int a,int b,int v){return new RegulatedNetwork.Regulator(p(a),p(b),v);}
 static double rpm(RegulatedNetwork.Result s,int i){return s.motion().rpm().get(p(i));}
 static void eq(double a,double b){check(Math.abs(a-b)<1e-7);}
 public static void main(String[] args){
  var g=graph(6);edge(g,0,1,1);edge(g,2,3,-2);edge(g,4,5,1);
  for(int input:new int[]{-128,-32,4,16,64,128})for(int target=-128;target<=128;target+=8){
   var s=RegulatedNetwork.solve(g,Map.of(p(0),(double)input),List.of(r(1,2,target)),256);eq(rpm(s,0),input);eq(rpm(s,2),target);eq(rpm(s,3),-2*target);eq(rpm(s,4),0);check(s.motion().conflicts().isEmpty());check(g.get(p(1)).size()==1);}
  var chain=RegulatedNetwork.solve(g,Map.of(p(0),8d),List.of(r(1,2,32),r(3,4,-128)),256);eq(rpm(chain,5),-128);check(chain.active()==2);
  var reverse=RegulatedNetwork.solve(g,Map.of(p(3),-64d),List.of(r(1,2,16)),256);eq(rpm(reverse,0),16);eq(rpm(reverse,2),32);
  var empty=RegulatedNetwork.solve(g,Map.of(),List.of(r(1,2,64)),256);check(empty.active()==0&&empty.unresolved()==1);eq(rpm(empty,3),0);
  var conflict=RegulatedNetwork.solve(g,Map.of(p(0),32d,p(2),16d),List.of(r(1,2,64)),256);check(conflict.motion().conflicts().containsAll(List.of(p(0),p(1),p(2),p(3))));eq(rpm(conflict,0),0);
  var tooFast=RegulatedNetwork.solve(g,Map.of(p(0),8d),List.of(r(1,2,256)),256);check(tooFast.motion().conflicts().contains(p(3)));
  var stress=KineticNetworks.inspect(chain.graph(),chain.motion().rpm(),chain.motion().conflicts(),Map.of(p(0),8d),Map.of(p(0),0d,p(1),0d,p(2),0d,p(3),0d,p(4),0d,p(5),8d),Map.of(p(0),64d));eq(stress.get(p(5)).capacity(),512);eq(stress.get(p(5)).impact(),1024);check(stress.get(p(5)).overloaded());eq(PowerSources.stopOverloaded(chain.motion().rpm(),stress,true).get(p(5)),0);
  check(PowerSources.initial(PowerSources.Kind.CUSTOM,64)==0);check(PowerSources.toggle(PowerSources.Kind.CUSTOM,0,32)==32);check(PowerSources.normalize(PowerSources.Kind.CUSTOM,-200,32)==-200);
  var cyclic=RegulatedNetwork.solve(g,Map.of(),List.of(r(1,2,64),r(3,4,32),r(5,0,16)),256);check(cyclic.active()==0);check(cyclic.unresolved()==3);check(cyclic.motion().rpm().values().stream().allMatch(v->v==0));
  var design=new WorkshopDesign<String>(v->v.equals("controller")?16:null);design.put(p(0),"controller");check(design.motorSettings().get(p(0))==16);design.setMotor(p(0),-96);check(design.undo()&&design.motorSettings().get(p(0))==16);check(design.redo()&&design.motorSettings().get(p(0))==-96);var saved=design.motorSettings();var loaded=new WorkshopDesign<String>(v->v.equals("controller")?16:null);loaded.replace(design.cells());loaded.loadMotorSettings(saved);check(loaded.motorSettings().get(p(0))==-96);
  var blocks=new HashSet<Cell>();for(int x=0;x<8;x++)for(int y=0;y<8;y++)for(int z=0;z<8;z++)blocks.add(new Cell(x,y,z));
  check(WorkshopSelection.box(blocks,List.of(new Cell(1,2,3),new Cell(4,5,6))).size()==64);check(WorkshopSelection.box(blocks,List.of()).isEmpty());
  check(WorkshopSelection.network(p(0),c->chain.graph().get(c).stream().map(Edge::to).toList(),blocks).size()==6);
  for(int yaw=0;yaw<360;yaw+=15){var camera=new WorkshopCamera(8,8,8,100,100,20,yaw,-30);for(Cell cell:blocks){var v=camera.project(cell.x()+.5,cell.y()+.5,cell.z()+.5);check(WorkshopVisibility.intersects(camera,cell,2,v.x()-1,v.y()-1,v.x()+1,v.y()+1));check(!WorkshopVisibility.intersects(camera,cell,2,v.x()+100,v.y()+100,v.x()+110,v.y()+110));}}
  System.out.println("Engineering Foundation III: "+n+" checks passed");
 }
}
