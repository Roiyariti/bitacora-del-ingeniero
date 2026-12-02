import io.github.engineeringlogbook.core.*;
import java.util.*;
public class IndustrialLabTest {
 static int checks;static void check(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 public static void main(String[] args){
  var n=IndustrialLab.needs(Map.of("a",8L,"b",4L),Map.of("a",3L,"b",9L));check(n.get("a").missing()==5);check(n.get("b").missing()==0);
  var d=IndustrialLab.diff(Map.of("a",8L,"b",4L),Map.of("a",11L,"c",7L));check(d.get("a").added()==3);check(d.get("b").removed()==4);check(d.get("c").added()==7);
  var a=new IndustrialLab.Stage("one","b",4,2,2,3,Map.of("a",1L),Map.of("c",1L));var b=new IndustrialLab.Stage("two","d",4,1,1,2,Map.of("b",2L,"c",1L),Map.of());
  var run=new IndustrialLab.Run(List.of(a,b),Map.of("a",4L));run.advance(2);check(run.stock().getOrDefault("b",0L)==0);run.advance(1);check(run.stock().get("b")==4);run.advance(11);check(run.finished());check(run.stock().get("d")==4);check(run.stock().get("b")==0);check(run.stock().get("c")==0);check(run.elapsed()==14);
  var stalled=new IndustrialLab.Run(List.of(a),Map.of("a",1L));stalled.advance(100);check(!stalled.finished());check(stalled.shortage().equals("a"));check(stalled.stock().get("b")==2);check(stalled.stock().get("a")==0);
  var cat=new Planner.Catalog();cat.add(new Planner.Method("r","b",2,List.of(new Planner.Input(List.of("a"),1)),"Manual",20,0,false,1,""));var p=new Planner.Project();p.target="b";p.amount=4;var result=Planner.calculate(cat,p);var stages=IndustrialLab.stages(result);check(stages.size()==1);check(stages.getFirst().inputs().get("a")==1);check(stages.getFirst().operations()==2);check(stages.getFirst().stations()==1);var v=new IndustrialLab.Run(stages,result.bases());v.advance(100);check(v.finished());check(v.stock().get("b")==4);
  var choices=new Planner.Catalog();choices.add(new Planner.Method("cheap","out",1,List.of(new Planner.Input(List.of("a"),1)),"Manual",20,0,false,1,""));choices.add(new Planner.Method("owned","out",1,List.of(new Planner.Input(List.of("b"),2)),"Manual",20,0,false,2,""));var project=new Planner.Project();project.target="out";project.amount=4;check(Planner.calculate(choices,project).nodes().get("out").method.id().equals("cheap"));project.inventory=Map.of("b",8L);check(Planner.calculate(choices,project).nodes().get("out").method.id().equals("owned"));check(Planner.calculate(choices,project).bases().get("b")==8);Planner.selectMethod(choices,project,"out","cheap");check(Planner.calculate(choices,project).nodes().get("out").method.id().equals("cheap"));
  for(int i=1;i<=100;i++){var st=new IndustrialLab.Stage("x","b",i,3,7,1.25,Map.of("a",2L),Map.of());var r=new IndustrialLab.Run(List.of(st),Map.of("a",2L*i));r.advance(1000);check(r.finished());check(r.stock().get("b")==3L*i);check(r.stock().get("a")==0);}
  System.out.println("IndustrialLabTest OK: "+checks+" checks");
 }
}
