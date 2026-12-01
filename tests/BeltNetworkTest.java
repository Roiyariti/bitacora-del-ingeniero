import java.util.*;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.KineticPreviewGraph.Edge;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public class BeltNetworkTest {
 static int checks;
 static void check(boolean ok){checks++;if(!ok)throw new AssertionError("check "+checks);}
 static void link(Map<Cell,List<Edge>> g,Cell a,Cell b){g.get(a).add(new Edge(b,1));g.get(b).add(new Edge(a,1));}
 static void lanes(Axis axis,boolean pulley,boolean aligned,boolean reverse){
  Map<Cell,BeltNetwork.Segment> segments=new LinkedHashMap<>();Map<Cell,List<Edge>> graph=new LinkedHashMap<>();
  Axis length=axis==Axis.X?Axis.Z:Axis.X;Cell motor=new Cell(4,3,4);graph.put(motor,new ArrayList<>());
  Cell base=KineticPlacement.offset(motor,axis,1);
  for(int lane=0;lane<3;lane++){
   Cell root=KineticPlacement.offset(base,axis,lane);if(!aligned&&lane==1)root=KineticPlacement.offset(root,length,-1);
   Cell prev=null;
   for(int i=0;i<5;i++){
    Cell p=KineticPlacement.offset(root,length,i);graph.put(p,new ArrayList<>());
    boolean hasPulley=i==0||i==4||pulley&&i==1;
    segments.put(p,new BeltNetwork.Segment(root,axis,hasPulley));if(prev!=null)link(graph,prev,p);prev=p;
   }
  }
  link(graph,motor,base);
  for(var a:segments.entrySet())for(var b:segments.entrySet())if(BeltNetwork.axial(a.getKey(),a.getValue(),b.getKey(),b.getValue())&&KineticPlacement.face(a.getKey(),b.getKey()).sign()>0)link(graph,a.getKey(),b.getKey());
  var result=KineticPreviewGraph.solve(graph,Map.of(motor,reverse?-128d:128d),256);
  check(result.conflicts().isEmpty());
  for(Cell p:segments.keySet()){
   int lane=KineticPlacement.delta(base,p,axis);
   check(result.rpm().get(p)==((aligned||pulley||lane==0)?(reverse?-128d:128d):0d));
  }
  var stopped=KineticPreviewGraph.solve(graph,Map.of(),256);check(stopped.rpm().values().stream().allMatch(v->v==0));
 }
 public static void main(String[] args){
  for(Axis axis:List.of(Axis.X,Axis.Z))for(boolean reverse:List.of(false,true))for(boolean aligned:List.of(false,true))for(boolean pulley:List.of(false,true))lanes(axis,pulley,aligned,reverse);
  Cell a=new Cell(5,5,5),b=new Cell(6,5,5);var x=new BeltNetwork.Segment(a,Axis.X,true);var y=new BeltNetwork.Segment(b,Axis.X,true);
  check(BeltNetwork.axial(a,x,b,y));check(!BeltNetwork.axial(a,x,b,new BeltNetwork.Segment(a,Axis.X,true)));check(!BeltNetwork.axial(a,x,b,new BeltNetwork.Segment(b,Axis.X,false)));check(!BeltNetwork.axial(a,x,b,new BeltNetwork.Segment(b,Axis.Z,true)));check(!BeltNetwork.axial(a,x,new Cell(7,5,5),y));
  check(BeltNetwork.shaft("north","horizontal")==Axis.X);check(BeltNetwork.shaft("east","upward")==Axis.Z);check(BeltNetwork.shaft("west","sideways")==Axis.Y);
  System.out.println("BeltNetwork: "+checks+" checks passed");
 }
}
