import java.util.*;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.TransmissionShape.Chain;
import static io.github.engineeringlogbook.core.KineticPlacement.offset;
public class TransmissionShapeTest {
 static int checks;static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 public static void main(String[] args){
  Cell a=new Cell(10,10,10);
  for(Axis track:Axis.values())for(Axis x:Axis.values())for(Axis y:Axis.values())if(x!=track&&y!=track){
   for(int n=2;n<=12;n++){
    var in=new LinkedHashMap<Cell,Chain>();for(int i=0;i<n;i++){Axis shaft=i%2==0?x:y;in.put(offset(a,track,i),new Chain(shaft,track,"none"));}
    var result=TransmissionShape.normalize(in);ok(result.equals(TransmissionShape.normalize(result)));
    for(int i=0;i<n;i++){var c=result.get(offset(a,track,i));ok(c.part().equals(i==0?"start":i==n-1?"end":"middle"));ok(c.track()==track);ok(TransmissionShape.track(c.shaft(),TransmissionShape.first(c.shaft(),track))==track);if(i>0){ok(TransmissionShape.connected(result.get(offset(a,track,i-1)),c,track,1));ok(TransmissionShape.connected(c,result.get(offset(a,track,i-1)),track,-1));}}
    var cut=new LinkedHashMap<>(result);cut.remove(offset(a,track,n/2));var split=TransmissionShape.normalize(cut);ok(split.equals(TransmissionShape.normalize(split)));if(n>2)ok(!split.get(a).part().equals("middle"));
   }
  }
  for(Axis excluded:Axis.values())for(Axis x:Axis.values())for(Axis y:Axis.values())if(x!=excluded&&y!=excluded)for(int sx:new int[]{-1,1})for(int sy:new int[]{-1,1})ok(TransmissionShape.gearboxPort(excluded,x,sx)*TransmissionShape.gearboxPort(excluded,y,sy)==(x==y?sx==sy?1:-1:sx==sy?-1:1));
  ok(TransmissionShape.chainModifier(0)==1);ok(TransmissionShape.chainModifier(15)==2);
  for(int i=1;i<=15;i++)ok(TransmissionShape.chainModifier(i)>TransmissionShape.chainModifier(i-1));
  ok(TransmissionShape.conveyorIssue(a,new Cell(15,10,10),32).isEmpty());ok(!TransmissionShape.conveyorIssue(a,new Cell(11,10,10),32).isEmpty());ok(!TransmissionShape.conveyorIssue(a,new Cell(10,20,10),32).isEmpty());ok(!TransmissionShape.conveyorIssue(a,new Cell(13,15,10),32).isEmpty());
  var d=new WorkshopDesign<String>();Cell b=new Cell(15,10,10);d.put(a,"chain");d.put(b,"chain");var l=new WorkshopDesign.Link(a,b);ok(l.equals(new WorkshopDesign.Link(b,a)));ok(d.link(l,true));ok(d.links().contains(l));ok(d.undo()&&d.links().isEmpty());ok(d.redo()&&d.links().contains(l));ok(d.put(a,null)&&d.links().isEmpty());ok(d.undo()&&d.links().contains(l)&&d.get(a)!=null);ok(d.redo()&&d.get(a)==null&&d.links().isEmpty());ok(d.undo());d.replace(d.cells(),d.links());ok(d.links().contains(l)&&!d.undo());
  // Existing run should win over a perpendicular branch.
  var in=new LinkedHashMap<Cell,Chain>();in.put(a,new Chain(Axis.Y,Axis.X,"start"));in.put(offset(a,Axis.X,1),new Chain(Axis.Y,Axis.X,"end"));in.put(offset(a,Axis.Z,1),new Chain(Axis.Y,Axis.Z,"none"));var result=TransmissionShape.normalize(in);ok(result.get(a).track()==Axis.X);ok(result.get(offset(a,Axis.Z,1)).part().equals("none"));
  System.out.println("Transmission topology + links: "+checks+" checks passed");
 }
}
