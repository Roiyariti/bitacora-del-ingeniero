import java.util.*;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public class FreeformWindmillTest {
 static int checks;static void check(boolean x){checks++;if(!x)throw new AssertionError("check "+checks);}
 public static void main(String[] args){
  for(Axis axis:Axis.values())for(int sign:new int[]{-1,1}){
   Cell bearing=new Cell(15,15,15),hub=KineticPlacement.offset(bearing,axis,sign);
   Axis side=axis==Axis.X?Axis.Z:Axis.X;
   Cell support=KineticPlacement.offset(hub,side,1), offset=KineticPlacement.offset(support,axis,sign);
   Set<Cell> structural=new HashSet<>(Set.of(hub,support,offset));Set<Cell> sails=new HashSet<>();
   for(int i=1;i<=8;i++)sails.add(KineticPlacement.offset(offset,side,i));
   Cell detached=new Cell(30,30,30);sails.add(detached);
   var rotor=WindmillAssembly.scanConnected(bearing,axis,sign,structural,sails,8);
   check(rotor.valid());check(rotor.sails()==8);check(rotor.members().size()==11);check(!rotor.members().contains(bearing));check(!rotor.members().contains(detached));check(rotor.rpm(1,8)==sign);check(rotor.rpm(0,8)==0);
   Set<Cell> occupied=new HashSet<>(structural);occupied.addAll(sails);occupied.add(bearing);
   var frontier=WindmillAssembly.frontier(rotor,occupied);check(Collections.disjoint(frontier,occupied));check(frontier.stream().allMatch(Cell::valid));check(frontier.contains(KineticPlacement.offset(offset,axis,sign)));
   structural.remove(support);check(!WindmillAssembly.scanConnected(bearing,axis,sign,structural,sails,8).valid());structural.add(support);
   structural.remove(hub);check(WindmillAssembly.scanConnected(bearing,axis,sign,structural,sails,8).members().isEmpty());structural.add(hub);
   Cell other=KineticPlacement.offset(hub,axis,sign);var overlap=WindmillAssembly.scanConnected(other,axis,-sign,structural,sails,8);check(!WindmillAssembly.rejectShared(Map.of(bearing,rotor,other,overlap)).get(bearing).valid());
   var wool=new HashSet<>(sails);wool.add(hub);check(WindmillAssembly.scanConnected(bearing,axis,sign,structural,wool,8).sails()==9);
  }
  for(int yaw=0;yaw<360;yaw+=15)for(int pitch=-85;pitch<=-8;pitch+=7){
   var camera=new WorkshopCamera(16,.5,16,200,150,12,yaw,pitch);
   var faces=WorkshopPlatform.faces(camera,-10000,-10000,10000,10000);check(faces.size()==1026);check(faces.stream().allMatch(f->(f.color()>>>24)==255));
   var cropped=WorkshopPlatform.faces(camera,180,130,220,170);check(cropped.size()<faces.size());check(!cropped.isEmpty());
   var p=camera.project(12.5,0,11.5);check(camera.plane(p.x(),p.y(),0).equals(new Cell(12,0,11)));
  }
  var low=new WorkshopCamera(16,0,16,200,150,1,45,-30);check(WorkshopPlatform.faces(low,-10000,-10000,10000,10000).size()==66);
  System.out.println("FreeformWindmillTest OK: "+checks+" checks");
 }
}
