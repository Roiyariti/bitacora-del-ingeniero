package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
/** Bounded Create-style straight belt geometry, independent of a live level. */
public record BeltPath(List<Cell> cells,String facing,String slope){
    public BeltPath{cells=List.copyOf(cells);}
    public static BeltPath plan(Cell a,Cell b,String axisA,String axisB,int max){
        if(a==null||b==null||!a.valid()||!b.valid()||a.equals(b)||!axisA.equals(axisB)||!(axisA.equals("x")||axisA.equals("z")))throw new IllegalArgumentException("Ejes horizontales paralelos requeridos");
        int dx=b.x()-a.x(),dy=b.y()-a.y(),dz=b.z()-a.z(),h=Math.abs(dx)+Math.abs(dz),n=Math.max(h,Math.abs(dy));
        if(dx!=0&&dz!=0||axisA.equals("x")&&dx!=0||axisA.equals("z")&&dz!=0||h>0&&dy!=0&&Math.abs(dy)!=h||n>max)throw new IllegalArgumentException("Cinta recta, vertical o inclinada 45°; máximo "+max+" bloques");
        String slope=dy==0?"horizontal":h==0?"vertical":dy>0?"upward":"downward";
        String facing=dx>0?"east":dx<0?"west":dz>0?"south":dz<0?"north":axisA.equals("x")?(dy>0?"south":"north"):(dy>0?"east":"west");
        List<Cell> cells=new ArrayList<>();for(int i=0;i<=n;i++)cells.add(new Cell(a.x()+Integer.signum(dx)*i,a.y()+Integer.signum(dy)*i,a.z()+Integer.signum(dz)*i));return new BeltPath(cells,facing,slope);
    }
}
