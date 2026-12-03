import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.PhysicalTransport.*;
import io.github.engineeringlogbook.core.PhysicalTransport.Stack;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public class ContinuousTransportTest {
 static int checks;static void check(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 static Cell c(int x){return new Cell(x,0,0);}
 static Port singles(Store s){return new Port(){public Stack peek(){Stack a=s.peek();return a==null?null:new Stack(a.item(),1);}public void remove(Stack a){s.remove(a);}public int accept(Stack a){return s.accept(a);}};}
 static long carried(PhysicalTransport t){return t.draws().stream().mapToLong(d->d.stack().count()).sum();}
 public static void main(String[] args){
  var t=new PhysicalTransport();var src=new Store(128);var dst=new Store(128);src.add("iron",24);Port feed=singles(src);var cells=java.util.stream.IntStream.range(0,8).mapToObj(ContinuousTransportTest::c).toList();var lane=new Lane(cells,.25);int peak=0;
  for(int i=0;i<48;i++){t.tick(List.of(lane),p->p.equals(c(0))?feed:null,p->null);peak=Math.max(peak,t.packetCount());check(src.total()+carried(t)==24);var sorted=t.lanePackets(c(0)).stream().map(Packet::position).sorted().toList();for(int j=1;j<sorted.size();j++)check(sorted.get(j)-sorted.get(j-1)>=.8-1e-6);}
  check(peak>=5);check(src.total()>0);check(t.lanePackets(c(0)).stream().anyMatch(p->p.position()==7.5));
  for(int i=0;i<200;i++){t.tick(List.of(lane),p->p.equals(c(0))?feed:null,p->p.equals(c(7))?dst:null);check(src.total()+carried(t)+dst.total()==24);}
  check(dst.total()==24&&t.packetCount()==0);check(t.delivered()==24);
  src.add("iron",10);var rev=new Lane(cells,-.25);var mid=new Store(128);for(int i=0;i<100;i++)t.tick(List.of(rev),p->p.equals(c(6))?feed:null,p->p.equals(c(3))?mid:null);check(mid.total()==10);check(t.packetCount()==0);
  src.add("iron",15);for(int i=0;i<25;i++)t.tick(List.of(lane),p->p.equals(c(0))?feed:null,p->null);long before=carried(t);check(before>1);check(t.packetCount()==t.draws().size());var paused=new Lane(cells,0);t.tick(List.of(paused),p->feed,p->dst);check(carried(t)==before);check(t.draws(0).equals(t.draws(1)));t.sync(List.of());check(t.packetCount()==0&&t.recovered().get("iron")==before);check(t.recover("iron",src)==before&&src.total()==15);
  check(FunnelPorts.allCandidates(c(2)).contains(new FunnelPorts.Candidate(new Cell(2,1,0),new Cell(2,2,0),"down",true)));
  System.out.println("ContinuousTransportTest: "+checks+" checks passed (multi-packet queue, spacing, drain, reversal, intermediate ports, recovery)");
 }
}
