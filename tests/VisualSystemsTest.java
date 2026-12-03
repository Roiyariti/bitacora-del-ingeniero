package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.Planner.*;
import java.util.*;
public class VisualSystemsTest {
 static int checks; static void check(boolean b,String s){if(!b)throw new AssertionError(s);checks++;}
 static Input in(String x){return new Input(List.of(x),1);}
 static Method simple(String out,String input){return new Method("test:"+out,out,1,List.of(in(input)),"Manual",20,0,false,1,"");}
 public static void main(String[] args){
  var inputs=new ArrayList<Input>();inputs.add(in("zinc"));inputs.add(in("gear"));inputs.add(in("engine"));inputs.add(in("gear"));for(int i=0;i<6;i++)inputs.add(in("coupling"));inputs.add(in("whisk"));
  var mech=MechanicalPlanning.method("test:whisk","grapplin",1,inputs,2);check(MechanicalPlanning.crafters(mech)==11,"eleven crafters");check(mech.stressPerRpm()==22,"total configured stress per RPM");
  Catalog c=new Catalog();c.add(mech);c.add(simple("gear","wood"));c.add(simple("engine","copper"));c.add(simple("coupling","iron"));c.add(simple("whisk","iron"));c.add(simple("zinc","ore"));c.sort();Project p=new Project();p.target="grapplin";p.amount=2;var r=Planner.calculate(c,p);check(r.nodes().get("grapplin").method.equals(mech),"mechanical recipe selected");check(r.nodes().get("gear").demand==4,"repeated gears");check(r.nodes().get("coupling").demand==12,"six couplings per operation");check(r.bases().get("iron")==14,"all subcomponents recursively expanded");check(PlanSummary.of(r).equipment().get("create:mechanical_crafter")==11*r.nodes().get("grapplin").machines,"equipment multiplicity");
  check(MechanicalPlanning.category("create:mechanical_crafting"),"native category");check(!MechanicalPlanning.category("minecraft:anvil_repairing"),"repair excluded");check(!MechanicalPlanning.category("other:mechanical_crafting"),"unknown provider excluded");
  try{MechanicalPlanning.method("x","x",1,List.of(in("x")),1);throw new AssertionError("cycle accepted");}catch(IllegalArgumentException ok){checks++;}
  for(boolean vertical:new boolean[]{false,true}){List<int[]> blockers=List.of(new int[]{40,40,30,30});var path=GraphVisual.route(vertical?55:0,vertical?0:55,vertical?55:110,vertical?110:55,vertical,blockers,0);check(!path.isEmpty(),"route exists");check(GraphVisual.clear(path,blockers),"route avoids card");for(int i=1;i<path.size();i++)check(path.get(i)[0]==path.get(i-1)[0]||path.get(i)[1]==path.get(i-1)[1],"orthogonal");}
  System.out.println("VisualSystemsTest: "+checks+" checks passed");
 }
}
