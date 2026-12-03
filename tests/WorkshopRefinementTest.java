import java.util.*;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPlacement.*;
import io.github.engineeringlogbook.core.WorkshopInspection.*;
public class WorkshopRefinementTest {
 static int checks;static void check(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 static void near(double a,double b){check(Math.abs(a-b)<1e-7);}
 public static void main(String[] args){
  var center=new Cell(16,16,16);
  for(String orientation:List.of("east","west","north","south","up","down")){
   var n=SailPlacement.normal(orientation);check(n!=null);check(SailPlacement.facing(orientation,"up").equals(orientation));
   for(Axis a:Axis.values())for(int d:new int[]{-1,1}){
    var f=new Face(a,d);var targets=SailPlacement.targets(center,orientation,f,Set.of(center));check(targets.size()==4);
    check(targets.stream().allMatch(p->KineticPlacement.delta(center,p,n)==0&&KineticPlacement.face(center,p)!=null));
    if(a!=n)check(targets.getFirst().equals(f.step(center)));
    check(SailPlacement.targets(center,orientation,f,new HashSet<>(targets)).isEmpty());
   }
  }
  check(SailPlacement.facing("","north").equals("north"));check(SailPlacement.normal("")==null);
  check(SailPlacement.targets(new Cell(0,0,0),"up",new Face(Axis.X,-1),Set.of()).size()==2);
  for(int yaw=0;yaw<360;yaw+=15)for(int pitch=-85;pitch<=-8;pitch+=7)for(double scale:new double[]{1,4,12,40}){
   var c=new WorkshopCamera(16,3,16,200,150,scale,yaw,pitch);var floor=c.project(12.5,0,11.5);var top=c.unproject(floor.x(),floor.y(),floor.z()+.2);var bottom=c.unproject(floor.x(),floor.y(),floor.z()-.2);
   check(top.y()>0&&bottom.y()<0);check(WorkshopPlatform.guiDepth(c,floor.z()+.2)>WorkshopPlatform.guiDepth(c,floor.z()));check(WorkshopPlatform.guiDepth(c,floor.z()-.2)<WorkshopPlatform.guiDepth(c,floor.z()));
   for(var f:WorkshopPlatform.faces(c,180,130,220,170)){var q=WorkshopPlatform.fourth(f);check((f.color()>>>24)==255);near(q.z(),f.u().z()+f.v().z()-f.a().z());}
  }
  var net=new KineticNetworks.Network(1,3,256,512,false,false,Set.of(center));var r=WorkshopInspection.read(-64,net,true,true);check(r.status()==Status.ACTIVE);near(r.percent(),50);near(r.remaining(),256);near(r.rpm(),-64);
  check(WorkshopInspection.read(0,net,true,true).status()==Status.STOPPED);check(WorkshopInspection.read(0,net,false,true).status()==Status.PAUSED);
  var overloaded=new KineticNetworks.Network(1,3,768,512,false,false,Set.of(center));r=WorkshopInspection.read(0,overloaded,true,true);check(r.status()==Status.OVERLOADED);near(r.percent(),150);near(r.remaining(),-256);
  var unknown=new KineticNetworks.Network(1,3,0,0,true,false,Set.of());check(Double.isNaN(WorkshopInspection.read(32,unknown,true,true).capacity()));check(WorkshopInspection.read(0,null,true,true).status()==Status.UNKNOWN);
  var conflict=new KineticNetworks.Network(1,3,0,0,false,true,Set.of());check(WorkshopInspection.read(0,conflict,true,true).status()==Status.CONFLICT);
  check(WorkshopInspection.action("create:deployer",true,false,false,false,false)==Action.SEQUENCE);check(WorkshopInspection.action("create:millstone",false,true,false,false,false)==Action.INVENTORY);check(WorkshopInspection.action("create:windmill_bearing",false,false,true,false,false)==Action.SOURCE);check(WorkshopInspection.action("create:rotation_speed_controller",false,false,false,true,false)==Action.SPEED);
  for(String id:List.of("minecraft:lever","create:clutch","create:gearshift","create:adjustable_chain_gearshift","create:gantry_shaft")){check(WorkshopInspection.action(id,false,false,false,false,true)==Action.SWITCH);check(WorkshopInspection.action(id,false,false,false,false,false)==Action.INSPECT);}
  check(WorkshopInspection.action("other:machine",false,false,false,false,true)==Action.INSPECT);
  System.out.println("WorkshopRefinementTest OK: "+checks+" checks");
 }
}
