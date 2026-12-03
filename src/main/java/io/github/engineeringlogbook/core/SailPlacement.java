package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.KineticPlacement.Face;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
/** Mirrors Create's panel helper: inherit the panel facing and extend in its plane. */
public final class SailPlacement {
 public static Axis normal(String facing){return switch(facing){case "east","west"->Axis.X;case "up","down"->Axis.Y;case "north","south"->Axis.Z;default->null;};}
 public static String facing(String anchor,String brush){return normal(anchor)!=null?anchor:brush;}
 public static List<Cell> targets(Cell anchor,String facing,Face clicked,Set<Cell> occupied){
  Axis normal=normal(facing);if(normal==null)return List.of();
  LinkedHashSet<Cell> cells=new LinkedHashSet<>();
  if(clicked!=null&&clicked.axis()!=normal)cells.add(clicked.step(anchor));
  for(Axis a:Axis.values())if(a!=normal)for(int sign:new int[]{-1,1})cells.add(KineticPlacement.offset(anchor,a,sign));
  cells.removeIf(p->!p.valid()||occupied.contains(p));return List.copyOf(cells);
 }
 private SailPlacement(){}
}
