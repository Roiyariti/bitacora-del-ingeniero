package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public final class KineticPhase {
 private final Map<Cell,Double> angle=new HashMap<>();
 private final Map<Cell,Long> age=new HashMap<>();private long sequence;
 public void advance(Map<Cell,Double> speed,double ticks){angle.keySet().retainAll(speed.keySet());age.keySet().retainAll(speed.keySet());speed.forEach((p,r)->{age.computeIfAbsent(p,k->sequence++);angle.merge(p,(r*.3*ticks)%360,(a,b)->(a+b)%360);});}
 /** Lock only direct coaxial 1:1 connections. Gear tooth offsets remain native. Oldest surviving member anchors a merged group. */
 public void synchronize(Map<Cell,Double> speeds,Map<Cell,List<Cell>> axial){
  angle.keySet().retainAll(speeds.keySet());age.keySet().retainAll(speeds.keySet());
  Set<Cell> seen=new HashSet<>();
  for(Cell root:axial.keySet()){
   if(!speeds.containsKey(root)||!seen.add(root))continue;
   List<Cell> group=new ArrayList<>();ArrayDeque<Cell> queue=new ArrayDeque<>();queue.add(root);
   while(!queue.isEmpty()){Cell p=queue.remove();group.add(p);for(Cell q:axial.getOrDefault(p,List.of()))if(speeds.containsKey(q)&&Math.abs(speeds.get(p)-speeds.get(q))<1e-6&&seen.add(q))queue.add(q);}
   Cell anchor=group.stream().filter(angle::containsKey).min(Comparator.comparingLong(p->age.getOrDefault(p,Long.MAX_VALUE))).orElse(root);
   double a=degrees(anchor);for(Cell p:group){angle.put(p,a);age.computeIfAbsent(p,k->sequence++);}
  }
  speeds.keySet().forEach(p->{angle.putIfAbsent(p,0d);age.computeIfAbsent(p,k->sequence++);});
 }
 public double degrees(Cell p){return angle.getOrDefault(p,0d);}
 public void remove(Cell p){angle.remove(p);age.remove(p);}
 public void clear(){angle.clear();age.clear();sequence=0;}
}
