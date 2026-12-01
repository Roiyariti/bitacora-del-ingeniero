import io.github.engineeringlogbook.core.WorkshopDesign;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public class WorkshopDesignTest {
 static int count;
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);count++;}
 public static void main(String[] args){
 var d=new WorkshopDesign<String>();Cell a=new Cell(1,2,3),b=new Cell(31,31,31);
 check(d.bounds().isEmpty(),"empty bounds");check(d.put(a,"shaft/x"),"place");check(d.get(a).equals("shaft/x"),"state");check(!d.put(a,"shaft/x"),"unchanged");check(d.put(a,"shaft/z"),"replace state");check(d.undo()&&d.get(a).equals("shaft/x"),"undo replace");check(d.redo()&&d.get(a).equals("shaft/z"),"redo replace");check(d.put(b,"cog"),"max cell");check(d.bounds().get().equals(new WorkshopDesign.Bounds(1,2,3,31,31,31)),"crop bounds");check(!d.put(new Cell(-1,0,0),"bad"),"negative");check(!d.put(new Cell(0,32,0),"bad"),"overflow");check(d.count(s->s.split("/")[0]).equals(Map.of("shaft",1,"cog",1)),"bill");check(d.put(a,null)&&d.get(a)==null,"erase");check(d.undo()&&d.get(a).equals("shaft/z"),"undo erase");check(d.put(a,"shaft/y")&&!d.redo(),"new edit clears redo");try{d.replace(Map.of(new Cell(32,0,0),"bad"));throw new AssertionError();}catch(IllegalArgumentException expected){count++;}check(d.get(a).equals("shaft/y"),"atomic load failure");d.replace(Map.of());check(d.cells().isEmpty()&&!d.undo(),"new resets history");
 for(int i=0;i<WorkshopDesign.LIMIT;i++)d.put(new Cell(i%32,(i/1024)%32,(i/32)%32),"block");check(d.cells().size()==WorkshopDesign.LIMIT,"limit reached");check(!d.put(new Cell(0,WorkshopDesign.LIMIT/1024,0),"new"),"limit enforced");check(d.put(new Cell(0,0,0),"replacement"),"replace at cap");check(d.put(new Cell(1,0,0),null)&&d.put(new Cell(0,WorkshopDesign.LIMIT/1024,0),"new"),"reuse deleted capacity");
 d.replace(Map.of());d.beginStroke();check(d.paintLine(new Cell(0,0,0),new Cell(7,0,0),"shaft"),"line paint");d.endStroke();check(d.cells().size()==8,"no skipped cells");check(d.undo()&&d.cells().isEmpty(),"whole stroke undo");check(d.redo()&&d.cells().size()==8,"whole stroke redo");d.beginStroke();d.paintLine(new Cell(0,0,0),new Cell(7,0,0),null);d.endStroke();check(d.cells().isEmpty()&&d.undo()&&d.cells().size()==8,"erase stroke undo");check(!d.paintLine(new Cell(0,0,0),new Cell(0,1,0),"bad"),"no cross layer stroke");
 System.out.println(count+" workshop model tests passed");
 }
}
