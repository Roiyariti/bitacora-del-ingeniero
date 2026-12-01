package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPreviewGraph.Edge;
/** Absolute-speed links are passive: only a driven side can activate them.
 * Resolve staged links then solve the joined graph with the original sources, so stress is shared. */
public final class RegulatedNetwork {
 public record Regulator(Cell shaft,Cell gear,int target){}
 public record Result(KineticPreviewGraph.Result motion,Map<Cell,List<Edge>> graph,int active,int unresolved){}
 private static final Comparator<Cell> ORDER=Comparator.comparingInt(Cell::x).thenComparingInt(Cell::y).thenComparingInt(Cell::z);
 private static boolean driven(double r){return Double.isFinite(r)&&Math.abs(r)>1e-7;}
 private static boolean close(double a,double b){return Math.abs(a-b)<=1e-5*Math.max(1,Math.max(Math.abs(a),Math.abs(b)));}
 public static Result solve(Map<Cell,List<Edge>> input,Map<Cell,Double> sources,List<Regulator> regulators,double limit){
  Map<Cell,List<Edge>> graph=new LinkedHashMap<>();input.forEach((p,e)->graph.put(p,new ArrayList<>(e)));
  List<Regulator> pending=new ArrayList<>();for(var r:regulators)if(r.target()!=0&&graph.containsKey(r.shaft())&&graph.containsKey(r.gear())&&!r.shaft().equals(r.gear()))pending.add(r);
  pending.sort(Comparator.comparing(Regulator::shaft,ORDER).thenComparing(Regulator::gear,ORDER));
  var motion=KineticPreviewGraph.solve(graph,sources,limit);int active=0;
  // One stage per round; bounded to protect the client from pathological designs.
  for(int round=0;round<128&&!pending.isEmpty();round++){
   boolean changed=false;
   for(var it=pending.iterator();it.hasNext();){var r=it.next();double a=motion.rpm().getOrDefault(r.shaft(),0d),b=motion.rpm().getOrDefault(r.gear(),0d);
    if(motion.conflicts().contains(r.shaft())||motion.conflicts().contains(r.gear()))continue;
    if(!driven(a)&&!driven(b))continue;
    // If both sides are already powered, preserve a compatible existing target;
    // otherwise the joined graph exposes the contradictory speed as a conflict.
    double ratio=driven(a)&&(!driven(b)||close(b,r.target())||!close(a,r.target()))?r.target()/a:b/r.target();
    if(!Double.isFinite(ratio)||ratio==0)continue;
    graph.get(r.shaft()).add(new Edge(r.gear(),ratio));graph.get(r.gear()).add(new Edge(r.shaft(),1/ratio));
    it.remove();active++;changed=true;
   }
   if(!changed)break;
   motion=KineticPreviewGraph.solve(graph,sources,limit);
  }
  Map<Cell,List<Edge>> immutable=new LinkedHashMap<>();graph.forEach((p,e)->immutable.put(p,List.copyOf(e)));
  return new Result(motion,Map.copyOf(immutable),active,pending.size());
 }
 private RegulatedNetwork(){}
}
