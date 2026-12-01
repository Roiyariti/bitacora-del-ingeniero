import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public class CasingPhaseTest {
 static int n;static void check(boolean ok,String why){n++;if(!ok)throw new AssertionError(why);}
 static void eq(double a,double b){check(Math.abs(a-b)<1e-8,"angles: "+a+" vs "+b);}
 public static void main(String[] args){
  for(String m:List.of("andesite","brass"))for(String part:List.of("shaft","cogwheel","large_cogwheel")){
   String casing="create:"+m+"_casing",base="create:"+part,wrapped="create:"+m+"_encased_"+part;
   check(wrapped.equals(CasingRules.encase(casing,base)),"registry mapping");check(CasingRules.parts(wrapped).equals(new CasingRules.Parts(casing,base)),"materials");check(CasingRules.equivalent(base,wrapped),"phase retained");check(CasingRules.encase(casing,wrapped)==null,"no double wrapping");
   WorkshopDesign<String> d=new WorkshopDesign<>();Cell a=new Cell(2,2,2);d.put(a,base);d.put(a,wrapped);check(d.cells().size()==1,"one cell");check(d.undo()&&base.equals(d.get(a)),"undo");check(d.redo()&&wrapped.equals(d.get(a)),"redo");
  }
  check(CasingRules.encase("minecraft:stone","create:shaft")==null,"wrong casing");check(CasingRules.encase("create:andesite_casing","create:mechanical_press")==null,"wrong target");check(!CasingRules.equivalent("create:shaft","create:cogwheel"),"different part");
  Cell a=new Cell(2,2,2),b=new Cell(3,2,2),c=new Cell(4,2,2),d=new Cell(5,2,2),other=new Cell(7,7,7);KineticPhase phase=new KineticPhase();
  phase.synchronize(Map.of(a,64d),Map.of());phase.advance(Map.of(a,64d),3);double original=phase.degrees(a);
  var speeds=Map.of(a,64d,b,64d,c,64d,other,-32d);var axial=Map.of(a,List.of(b),b,List.of(a,c),c,List.of(b));phase.synchronize(speeds,axial);eq(phase.degrees(a),original);eq(phase.degrees(b),original);eq(phase.degrees(c),original);eq(phase.degrees(other),0);
  for(int i=0;i<300;i++){phase.advance(speeds,.125);eq(phase.degrees(a),phase.degrees(b));eq(phase.degrees(b),phase.degrees(c));}
  double old=phase.degrees(a);phase.synchronize(Map.of(a,0d,b,0d,c,0d),axial);phase.advance(Map.of(a,0d,b,0d,c,0d),10);eq(phase.degrees(a),old);eq(phase.degrees(c),old);
  phase.synchronize(Map.of(a,-128d,b,-128d,c,-128d),axial);phase.advance(Map.of(a,-128d,b,-128d,c,-128d),2);eq(phase.degrees(a),phase.degrees(c));
  phase.remove(b);phase.synchronize(Map.of(a,64d,b,64d,c,64d),axial);eq(phase.degrees(a),phase.degrees(b));
  // Independently rotating shafts must not be synchronized without a real 1:1 edge.
  phase.synchronize(Map.of(a,64d,d,32d),Map.of(a,List.of(d),d,List.of(a)));check(phase.degrees(a)!=phase.degrees(d),"different speeds not joined");
  phase.advance(Map.of(a,64d,d,32d),1);double anchor=phase.degrees(a);phase.synchronize(Map.of(a,64d,d,64d),Map.of(a,List.of(d),d,List.of(a)));eq(phase.degrees(a),anchor);eq(phase.degrees(d),anchor);
  System.out.println("Casing & axial phase: "+n+" checks passed");
 }
}
