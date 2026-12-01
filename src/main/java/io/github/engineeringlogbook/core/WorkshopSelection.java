package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
/** Selection tools never change block states or history. */
public final class WorkshopSelection {
 public static Set<Cell> box(Collection<Cell> occupied,Collection<Cell> anchors){
  if(anchors.isEmpty())return Set.of();int minX=32,minY=32,minZ=32,maxX=-1,maxY=-1,maxZ=-1;
  for(Cell p:anchors){minX=Math.min(minX,p.x());minY=Math.min(minY,p.y());minZ=Math.min(minZ,p.z());maxX=Math.max(maxX,p.x());maxY=Math.max(maxY,p.y());maxZ=Math.max(maxZ,p.z());}
  Set<Cell> result=new LinkedHashSet<>();for(Cell p:occupied)if(p.x()>=minX&&p.x()<=maxX&&p.y()>=minY&&p.y()<=maxY&&p.z()>=minZ&&p.z()<=maxZ)result.add(p);return result;
 }
 public static Set<Cell> network(Cell start,java.util.function.Function<Cell,? extends Collection<Cell>> links,Set<Cell> occupied){
  Set<Cell> out=new LinkedHashSet<>();if(start==null||!occupied.contains(start))return out;ArrayDeque<Cell> q=new ArrayDeque<>();q.add(start);out.add(start);
  while(!q.isEmpty())for(Cell p:links.apply(q.remove()))if(occupied.contains(p)&&out.add(p))q.add(p);return out;
 }
 private WorkshopSelection(){}
}
