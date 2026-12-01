package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public final class KineticNetworks {
 public record Network(int id,int size,double impact,double capacity,boolean unknown,boolean conflict,Set<Cell> sources){public boolean overloaded(){return !unknown&&impact>capacity+1e-6;}}
 public static Map<Cell,Network> inspect(Map<Cell,List<KineticPreviewGraph.Edge>> graph,Map<Cell,Double> rpm,Set<Cell> conflicts,Map<Cell,Double> sources,Map<Cell,Double> impact,Map<Cell,Double> capacity){
  Map<Cell,Network> out=new HashMap<>();int id=0;List<Cell> roots=new ArrayList<>(graph.keySet());roots.sort(Comparator.comparingInt(Cell::x).thenComparingInt(Cell::y).thenComparingInt(Cell::z));
  for(Cell root:roots){if(out.containsKey(root))continue;Set<Cell> members=new HashSet<>(),drivers=new HashSet<>();ArrayDeque<Cell> q=new ArrayDeque<>();q.add(root);members.add(root);double used=0,available=0;boolean unknown=false,bad=false;
   while(!q.isEmpty()){Cell p=q.remove();double v=Math.abs(rpm.getOrDefault(p,0d));Double i=impact.get(p);if(i==null)unknown=true;else used+=i*v;if(sources.containsKey(p)){drivers.add(p);Double c=capacity.get(p);if(c==null)unknown=true;else available+=c*Math.abs(sources.get(p));}bad|=conflicts.contains(p);for(var e:graph.getOrDefault(p,List.of()))if(members.add(e.to()))q.add(e.to());}
   Network n=new Network(++id,members.size(),used,available,unknown,bad,Set.copyOf(drivers));for(Cell p:members)out.put(p,n);
  }return Map.copyOf(out);
 }
 private KineticNetworks(){}
}
