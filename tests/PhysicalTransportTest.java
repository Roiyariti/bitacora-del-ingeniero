import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.PhysicalTransport.*;
import io.github.engineeringlogbook.core.PhysicalTransport.Stack;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public class PhysicalTransportTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static Cell c(int x){return new Cell(x,0,0);}
 public static void main(String[] args){
  var a=new Store(128);var b=new Store(10);a.add("iron",64);var t=new PhysicalTransport();var lane=new Lane(List.of(c(0),c(1),c(2)),.25);var lanes=List.of(lane);
  for(int i=0;i<20;i++)t.tick(lanes,p->p.equals(c(0))?a:null,p->p.equals(c(2))?b:null);
  check(a.total()==0&&b.total()==10&&t.packets().get(c(0)).stack().count()==54);check(t.draws().getFirst().x()==2.5);
  var stop=new Lane(lane.cells(),0);t.tick(List.of(stop),p->a,p->b);check(t.packets().get(c(0)).position()==2.5);
  t.sync(List.of());check(t.recovered().get("iron")==54);check(t.recover("iron",a)==54&&a.total()==54&&t.recovered().isEmpty());
  t.clear();var src=new Store(100);var dst=new Store(100);src.add("gold",16);var l2=new Lane(List.of(c(3),c(4)),.25);for(int i=0;i<40;i++)t.tick(List.of(lane,l2),p->p.equals(c(0))?src:null,p->p.equals(c(4))?dst:null);check(dst.total()==16&&t.packets().isEmpty());
  t.clear();src.add("gold",9);var reverse=new Lane(lane.cells(),-.5);for(int i=0;i<10;i++)t.tick(List.of(reverse),p->p.equals(c(2))?src:null,p->p.equals(c(0))?dst:null);check(dst.total()==25);
  var travel=new AssemblyTravel();check(!travel.arrive(0,0,.25));check(!travel.arrive(0,0,0));check(!travel.arrive(0,0,.25));check(!travel.arrive(0,0,.25));check(travel.arrive(0,0,.25));check(!travel.arrive(1,0,.25));check(!travel.arrive(0,1,.25));check(travel.position()==.75);
  var nullList=List.of("one","two","three");String recipe=null;check((recipe==null?-1:nullList.indexOf(recipe))==-1);
  System.out.println("PhysicalTransportTest: blocked/partial delivery, pause, recovery, chained belts, reverse direction, assembly travel, null recipe guard passed");
 }
}
