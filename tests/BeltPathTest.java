import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public class BeltPathTest {
    static int checks;
    static void check(boolean value){if(!value)throw new AssertionError();checks++;}
    static void bad(Cell a,Cell b,String x,String y){try{BeltPath.plan(a,b,x,y,20);throw new AssertionError("accepted invalid belt");}catch(IllegalArgumentException expected){checks++;}}
    public static void main(String[] args){
        Cell a=new Cell(10,10,10);
        for(String axis:List.of("x","z"))for(int dir:new int[]{-1,1})for(int n=1;n<=9;n++)for(int slope:new int[]{-1,0,1}){
            Cell b=new Cell(a.x()+(axis.equals("z")?n*dir:0),a.y()+n*slope,a.z()+(axis.equals("x")?n*dir:0));
            var path=BeltPath.plan(a,b,axis,axis,20);check(path.cells().size()==n+1);check(path.cells().getFirst().equals(a));check(path.cells().getLast().equals(b));check(path.slope().equals(slope<0?"downward":slope>0?"upward":"horizontal"));check(new HashSet<>(path.cells()).size()==n+1);
            var rev=BeltPath.plan(b,a,axis,axis,20);var reverse=new ArrayList<>(path.cells());Collections.reverse(reverse);check(rev.cells().equals(reverse));
        }
        for(String axis:List.of("x","z"))for(int dir:new int[]{-1,1}){Cell b=new Cell(10,10+dir*4,10);var p=BeltPath.plan(a,b,axis,axis,20);check(p.slope().equals("vertical"));check(p.cells().getLast().equals(b));}
        bad(a,a,"x","x");bad(a,new Cell(11,10,11),"x","x");bad(a,new Cell(11,10,10),"x","x");bad(a,new Cell(10,12,11),"x","x");bad(a,new Cell(10,10,11),"x","z");bad(a,new Cell(10,10,11),"y","y");bad(new Cell(0,0,0),new Cell(0,0,21),"x","x");
        var d=new WorkshopDesign<String>();Cell b=new Cell(10,10,15);d.put(a,"shaft");d.put(b,"shaft");d.beginStroke();for(Cell c:BeltPath.plan(a,b,"x","x",20).cells())d.put(c,"belt");d.endStroke();check(d.cells().size()==6);check(d.undo());check(d.cells().equals(Map.of(a,"shaft",b,"shaft")));check(d.redo());check(d.cells().size()==6);
        check(Math.abs(BeltMotion.advance(1,.1,3,5)-1.3)<1e-8);check(Math.abs(BeltMotion.advance(2,0,3,5)-2)<1e-8);check(Math.abs(BeltMotion.advance(1,-.1,3,5)-.7)<1e-8);check(Math.abs(BeltMotion.advance(.6,-.2,1,5)-4.4)<1e-8);
        System.out.println(checks+" belt geometry and atomic editing checks passed");
    }
}
