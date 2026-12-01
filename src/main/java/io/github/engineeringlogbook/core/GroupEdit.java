package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.WorkshopDesign.Link;
/** Atomic, validated group transforms; block state orientation is supplied by the game adapter. */
public final class GroupEdit {
 public enum Operation { COPY, ROTATE, MIRROR_X, MIRROR_Z, MOVE_UP, MOVE_DOWN, MOVE_X_POS, MOVE_X_NEG, MOVE_Z_POS, MOVE_Z_NEG }
 public record Plan(Map<Cell,Cell> mapping,Set<Link> internalLinks,boolean copy){}
 public static Plan plan(Set<Cell> occupied,Set<Link> links,Set<Cell> selected,boolean copy){
  return plan(occupied,links,selected,copy?Operation.COPY:Operation.ROTATE);
 }
 public static Plan plan(Set<Cell> occupied,Set<Link> links,Set<Cell> selected,Operation operation){
  boolean copy=operation==Operation.COPY;
  if(selected.isEmpty()||!occupied.containsAll(selected))throw new IllegalArgumentException("Selecciona bloques existentes");
  int minX=selected.stream().mapToInt(Cell::x).min().orElseThrow(),maxX=selected.stream().mapToInt(Cell::x).max().orElseThrow(),minZ=selected.stream().mapToInt(Cell::z).min().orElseThrow(),maxZ=selected.stream().mapToInt(Cell::z).max().orElseThrow();
  Map<Cell,Cell> mapping=new LinkedHashMap<>();
  for(Cell c:selected)mapping.put(c,switch(operation){
   case COPY->new Cell(c.x()+maxX-minX+1,c.y(),c.z());case ROTATE->new Cell(minX+maxZ-c.z(),c.y(),minZ+c.x()-minX);
   case MIRROR_X->new Cell(minX+maxX-c.x(),c.y(),c.z());case MIRROR_Z->new Cell(c.x(),c.y(),minZ+maxZ-c.z());
   case MOVE_UP->new Cell(c.x(),c.y()+1,c.z());case MOVE_DOWN->new Cell(c.x(),c.y()-1,c.z());case MOVE_X_POS->new Cell(c.x()+1,c.y(),c.z());case MOVE_X_NEG->new Cell(c.x()-1,c.y(),c.z());case MOVE_Z_POS->new Cell(c.x(),c.y(),c.z()+1);case MOVE_Z_NEG->new Cell(c.x(),c.y(),c.z()-1);
  });
  if(copy&&!fits(occupied,selected,mapping,true)){mapping.clear();for(Cell c:selected)mapping.put(c,new Cell(c.x()-(maxX-minX+1),c.y(),c.z()));}
  if(!fits(occupied,selected,mapping,copy))throw new IllegalArgumentException("No hay espacio para el grupo");
  if(copy&&occupied.size()+selected.size()>WorkshopDesign.LIMIT)throw new IllegalArgumentException("Límite de bloques");
  Set<Link> internal=new LinkedHashSet<>();for(Link l:links){boolean a=selected.contains(l.a()),b=selected.contains(l.b());if(a&&b)internal.add(new Link(mapping.get(l.a()),mapping.get(l.b())));else if(!copy&&a!=b)throw new IllegalArgumentException("Selecciona ambos extremos del enlace de cadena");}
  if(copy&&links.size()+internal.size()>WorkshopDesign.LIMIT*2)throw new IllegalArgumentException("Límite de enlaces");
  return new Plan(Map.copyOf(mapping),Set.copyOf(internal),copy);
 }
 private static boolean fits(Set<Cell> occupied,Set<Cell> selected,Map<Cell,Cell> mapping,boolean copy){return mapping.values().stream().allMatch(p->p.valid()&&(!occupied.contains(p)||!copy&&selected.contains(p)));}
 private GroupEdit(){}
}
