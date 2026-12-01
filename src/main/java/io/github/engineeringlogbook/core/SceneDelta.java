package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public final class SceneDelta {
 public static <S> Set<Cell> changed(Map<Cell,S> old,Map<Cell,S> next){Set<Cell> out=new HashSet<>(old.keySet());out.addAll(next.keySet());out.removeIf(c->Objects.equals(old.get(c),next.get(c)));return out;}
 public static Set<Cell> neighbours(Set<Cell> changed){Set<Cell> out=new HashSet<>();for(Cell p:changed)for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){Cell q=new Cell(p.x()+x,p.y()+y,p.z()+z);if(q.valid())out.add(q);}return out;}
 private SceneDelta(){}
}
