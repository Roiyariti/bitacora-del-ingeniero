import java.util.*;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public class WindmillGuideTest {
 static int checks;static void check(boolean ok){checks++;if(!ok)throw new AssertionError("check "+checks);}
 static void rejects(Runnable r){try{r.run();throw new AssertionError("expected rejection");}catch(IllegalArgumentException e){checks++;}}
 public static void main(String[] args){
  Cell hub=new Cell(15,15,15);
  for(Axis axis:Axis.values())for(int sign:new int[]{-1,1}){
   Cell bearing=KineticPlacement.offset(hub,axis,-sign);
   for(int min:new int[]{1,8,9,16,31,48}){
    List<Cell> cross=WindmillGuide.cross(hub,axis,min);check(cross.size()>=min);check(new HashSet<>(cross).size()==cross.size());check(cross.stream().allMatch(p->p.valid()&&KineticPlacement.delta(hub,p,axis)==0));
    Map<Cell,Axis> panels=new HashMap<>();cross.forEach(p->panels.put(p,axis));var r=WindmillAssembly.scan(bearing,axis,sign,Set.of(hub),panels,min);check(r.valid());check(r.sails()==cross.size());
    Set<Cell> occupied=new HashSet<>(cross);occupied.add(hub);occupied.add(bearing);var slots=WindmillGuide.frontier(r,occupied);check(!slots.isEmpty());check(Collections.disjoint(slots,occupied));check(slots.stream().allMatch(p->KineticPlacement.delta(hub,p,axis)==0));
    var cam=new WorkshopCamera(15,15,15,100,100,24,45,-30);Cell target=slots.iterator().next();var v=cam.project(target.x()+.5,target.y()+.5,target.z()+.5);Cell found=WindmillGuide.nearest(slots,cam,v.x(),v.y());check(found!=null&&slots.contains(found));check(WindmillGuide.nearest(slots,cam,-10000,-10000)==null);
    var off=KineticPlacement.offset(hub,axis,sign);Set<Cell> bad=new HashSet<>(cross);bad.add(off);check(WindmillGuide.reachable(hub,axis,bad).equals(new HashSet<>(cross)));
    var other=new WindmillAssembly.Rotor(off,hub,axis,-sign,Set.of(hub,target),0,"incomplete");check(WindmillGuide.shared(bearing,Set.of(target),Map.of(off,other,bearing,r)));check(!WindmillGuide.shared(bearing,Set.of(target),Map.of(bearing,r)));
   }
  }
  for(Axis axis:Axis.values())for(int sign:new int[]{-1,1}){
   Cell bearing=KineticPlacement.offset(hub,axis,-sign);Axis radial=axis==Axis.X?Axis.Y:Axis.X;Cell panel=KineticPlacement.offset(hub,radial,3);
   var cam=new WorkshopCamera(15,15,15,150,150,30,35,-45);
   for(int angle:new int[]{0,45,90,135,180,270,359}){
    double[] p={panel.x()+.5,panel.y()+.5,panel.z()+.5},center={bearing.x()+.5,bearing.y()+.5,bearing.z()+.5};int u=(axis.ordinal()+1)%3,v=(axis.ordinal()+2)%3;double a=p[u]-center[u],b=p[v]-center[v],c=Math.cos(Math.toRadians(angle)),s=Math.sin(Math.toRadians(angle));p[u]=center[u]+c*a-s*b;p[v]=center[v]+s*a+c*b;
    var pos=cam.project(p[0],p[1],p[2]);var hit=WindmillGuide.pickRotated(cam,pos.x(),pos.y(),bearing,axis,angle,List.of(panel));check(hit!=null&&hit.cell().equals(panel));check(WindmillGuide.pickRotated(cam,-10000,-10000,bearing,axis,angle,List.of(panel))==null);
   }
  }
  rejects(()->WindmillGuide.cross(new Cell(0,0,0),Axis.X,8));rejects(()->WindmillGuide.cross(hub,Axis.Y,129));
  var design=new WorkshopDesign<String>();design.put(hub,"hub");design.beginStroke();for(Cell p:WindmillGuide.cross(hub,Axis.Z,8))design.put(p,"sail");design.endStroke();check(design.cells().size()==9);check(design.undo()&&design.cells().size()==1);check(design.redo()&&design.cells().size()==9);
  System.out.println("WindmillGuideTest OK: "+checks+" checks");
 }
}
