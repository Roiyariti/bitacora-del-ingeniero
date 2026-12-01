import java.util.*;
import io.github.engineeringlogbook.core.KineticPreviewGraph;
import io.github.engineeringlogbook.core.KineticPreviewGraph.Edge;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public class KineticPreviewGraphTest {
 static void eq(double a,double b){if(Math.abs(a-b)>1e-6)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  Cell a=new Cell(1,1,1),b=new Cell(2,1,1),c=new Cell(3,1,1),d=new Cell(4,1,1);
  Map<Cell,List<Edge>> g=Map.of(a,List.of(new Edge(b,-2)),b,List.of(new Edge(a,-.5),new Edge(c,1)),c,List.of(new Edge(b,1)),d,List.of());
  var r=KineticPreviewGraph.solve(g,Map.of(a,32d),256);eq(r.rpm().get(a),32);eq(r.rpm().get(b),-64);eq(r.rpm().get(c),-64);eq(r.rpm().get(d),0);
  r=KineticPreviewGraph.solve(g,Map.of(),256);eq(r.rpm().get(c),0);
  r=KineticPreviewGraph.solve(g,Map.of(a,32d,c,64d),256);if(r.conflicts().size()!=3)throw new AssertionError("conflict");eq(r.rpm().get(a),0);
  r=KineticPreviewGraph.solve(g,Map.of(a,200d),256);if(r.conflicts().size()!=3)throw new AssertionError("overspeed");
  r=KineticPreviewGraph.solve(g,Map.of(a,32d,c,-64d),256);if(!r.conflicts().isEmpty())throw new AssertionError("compatible");
  System.out.println("KineticPreviewGraph: 9 checks passed");
 }
}
