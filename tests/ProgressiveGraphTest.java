import io.github.engineeringlogbook.core.GuideFlow;
import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.*;
import java.util.*;
public class ProgressiveGraphTest {
 static int checks;
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
 static Method recipe(String out,String... in){return new Method("demo:"+out,out,1,Arrays.stream(in).map(k->new Input(List.of(k),1)).toList(),"Manual",20,0,false,0,"");}
 static void exercise(Result r){var steps=GuideFlow.order(r);Set<String> done=new HashSet<>();check(GuideFlow.revealed(steps,done).isEmpty(),"initial empty canvas");
  for(int i=0;i<steps.size();i++){Node n=steps.get(i);check(GuideFlow.canAdvance(steps,n.key,done),"next available");for(int j=i+1;j<steps.size();j++){Node future=steps.get(j);check(!GuideFlow.canAdvance(steps,future.key,done),"independent or dependent future locked");check(GuideFlow.serialToggle(steps,future.key,done).equals(done),"no skipping");}
   Set<String> prev=done;done=GuideFlow.serialToggle(steps,n.key,done);check(done.size()==prev.size()+1,"one stage added");var visible=GuideFlow.revealed(steps,done);check(new ArrayList<>(visible).equals(steps.subList(0,i+1).stream().map(v->v.key).toList()),"visible prefix");for(String k:visible)check(visible.containsAll(r.nodes().get(k).children.keySet()),"only revealed endpoints");
  }
  check(GuideFlow.revealed(steps,done).size()==r.nodes().size(),"complete graph");for(int i=0;i<steps.size();i++){Set<String> back=GuideFlow.serialToggle(steps,steps.get(i).key,done);check(back.size()==i,"strict rewind");check(GuideFlow.revealed(steps,back).size()==i,"rewound graph");}
  if(steps.size()>2){Set<String> old=Set.of(steps.get(1).key,steps.get(2).key);check(GuideFlow.revealed(steps,old).isEmpty(),"legacy gaps do not leak nodes");check(GuideFlow.serialState(steps,steps.get(1),old,Set.of(),Map.of())==GuideFlow.State.LOCKED,"legacy future locked");check(GuideFlow.revealed(steps,GuideFlow.serialToggle(steps,steps.getFirst().key,old)).size()==3,"legacy marks preserved");}
 }
 public static void main(String[] args){Catalog c=new Catalog();c.add(recipe("root","a","b"));c.add(recipe("a","x"));c.add(recipe("b","y"));Project p=new Project();p.target="root";exercise(Planner.calculate(c,p));Random random=new Random(73);for(int run=0;run<80;run++){Catalog d=new Catalog();int n=4+random.nextInt(15);for(int i=0;i<n-1;i++)d.add(recipe("k"+i,"k"+(i+1),"k"+(i+1+random.nextInt(n-i-1))));Project z=new Project();z.target="k0";exercise(Planner.calculate(d,z));}System.out.println(checks+" progressive graph assertions passed");}
}
