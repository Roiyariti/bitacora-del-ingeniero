package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
/** Create large wheel reserves a 3x3 plane, independent of water simulation. */
public final class WheelSpace {
 public static Set<Cell> footprint(Cell center,Axis axis){Set<Cell> out=new LinkedHashSet<>();for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)out.add(switch(axis){case X->new Cell(center.x(),center.y()+a,center.z()+b);case Y->new Cell(center.x()+a,center.y(),center.z()+b);case Z->new Cell(center.x()+a,center.y()+b,center.z());});return out;}
 public static boolean fits(Cell center,Axis axis,Set<Cell> occupied){return footprint(center,axis).stream().allMatch(p->p.valid()&&(p.equals(center)||!occupied.contains(p)));}
 private WheelSpace(){}
}
