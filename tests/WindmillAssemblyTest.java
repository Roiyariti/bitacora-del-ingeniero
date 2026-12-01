import java.util.*;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public class WindmillAssemblyTest {
 static int checks;static void check(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 public static void main(String[] args){
  Cell b=new Cell(15,15,15);
  for(Axis axis:Axis.values())for(int sign:new int[]{-1,1}){
   Cell h=KineticPlacement.offset(b,axis,sign);Axis a=axis==Axis.X?Axis.Y:Axis.X, c=axis==Axis.Z?Axis.Y:Axis.Z;
   Map<Cell,Axis> sails=new HashMap<>();
   for(Axis radial:new Axis[]{a,c})for(int d:new int[]{-1,1})for(int j=1;j<=2;j++)sails.put(KineticPlacement.offset(h,radial,d*j),axis);
   var r=WindmillAssembly.scan(b,axis,sign,Set.of(h),sails,8);
   check(r.valid());check(r.sails()==8);check(r.members().size()==9);check(r.rpm(0,8)==0);check(r.rpm(1,8)==sign);check(r.rpm(-1,8)==-sign);check(r.rpm(16,8)==sign);check(r.rpm(1,4)==2*sign);check(r.rpm(1,1)==8*sign);
   check(!WindmillAssembly.scan(b,axis,sign,Set.of(),sails,8).valid());
   Cell off=KineticPlacement.offset(h,axis,sign);sails.put(off,axis);check(WindmillAssembly.scan(b,axis,sign,Set.of(h),sails,8).sails()==8);
   Cell disconnected=KineticPlacement.offset(h,a,5);sails.put(disconnected,axis);check(WindmillAssembly.scan(b,axis,sign,Set.of(h),sails,8).sails()==8);
   Cell inner=KineticPlacement.offset(h,a,1);sails.put(inner,c);var bad=WindmillAssembly.scan(b,axis,sign,Set.of(h),sails,8);check(!bad.valid());check(bad.sails()==6);check(bad.rpm(1,8)==0);
   sails.put(inner,null);check(WindmillAssembly.scan(b,axis,sign,Set.of(h),sails,8).valid());
   Cell b2=KineticPlacement.offset(h,axis,sign);var r2=WindmillAssembly.scan(b2,axis,-sign,Set.of(h),sails,8);var shared=WindmillAssembly.rejectShared(Map.of(b,r,b2,r2));check(!shared.get(b).valid());check(!shared.get(b2).valid());
   for(int n=0;n<=200;n++){var test=new WindmillAssembly.Rotor(b,h,axis,sign,Set.of(h),n,"");check(Math.abs(test.rpm(1,8))==Math.max(1,Math.min(16,n/8)));}
  }
  check(PowerSources.initial(PowerSources.Kind.WINDMILL,32)==0);
  check(PowerSources.toggle(PowerSources.Kind.WINDMILL,0,32)==1);
  check(PowerSources.toggle(PowerSources.Kind.WINDMILL,1,32)==0);
  System.out.println("WindmillAssemblyTest OK: "+checks+" checks");
 }
}
