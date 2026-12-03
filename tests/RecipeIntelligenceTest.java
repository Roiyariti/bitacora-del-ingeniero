import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.*;
import io.github.engineeringlogbook.core.IndustrialLab;
import java.util.*;
public class RecipeIntelligenceTest {
 static int checks;
 static void check(boolean b,String message){if(!b)throw new AssertionError(message);checks++;}
 static Method recipe(String id,String out,long qty,String in,long input,int rank){return new Method(id,out,qty,List.of(new Input(List.of(in),input)),"machine",150,2,true,rank,"");}
 public static void main(String[] args){
  String iron="minecraft:iron_ingot",nugget="minecraft:iron_nugget",gravel="minecraft:gravel",cobble="minecraft:cobblestone",raw="create:crushed_raw_iron",horse="minecraft:iron_horse_armor";
  Catalog c=new Catalog();
  c.add(recipe("craft",iron,1,nugget,9,8));c.add(recipe("horse_recycle",iron,2,horse,1,1));c.add(recipe("wash_ore",nugget,9,raw,1,2));c.add(recipe("milling",gravel,1,cobble,1,2));
  Method wash=new Method("create:splashing/gravel",nugget,1,List.of(new Input(List.of(gravel),1)),"Ventilador: lavado",150,2,true,2,"",0,List.of(),Map.of(),.125);
  c.add(wash);c.addExpected(nugget,wash.id(),wash.machine(),.125);
  Method ref=recipe("engineeringlogbook:emi_reference/0",nugget,2,gravel,1,99);c.addReference(ref);c.addReference(ref);
  c.defaultBases.addAll(List.of(gravel,cobble));c.sort();
  for(Goal goal:Goal.values())for(int count=1;count<=128;count++){
   Project p=new Project();p.target=iron;p.amount=count;p.goal=goal;
   Result normal=Planner.calculate(c,p);check(normal.nodes().get(iron).method.id().equals("craft"),"avoid horse armor");check(normal.nodes().get(nugget).method.id().equals("wash_ore"),"no random auto");
   check(Planner.allAlternatives(c,nugget,"wash_ore").size()==3,"all categories incl reference");check(Planner.classify(c,wash,"wash_ore")==AlternativeClass.PROBABILISTIC,"chance class");check(Planner.classify(c,ref,"wash_ore")==AlternativeClass.REFERENCE,"reference class");
   Result trial=Planner.previewMethod(c,p,nugget,wash.id());check(p.methods.isEmpty(),"preview immutable");check(trial.nodes().get(nugget).operations==count*72,"mean operations");check(trial.bases().get(gravel)==count*72,"correct gravel demand");check(trial.nodes().get(nugget).produced==0&&trial.nodes().get(nugget).surplus==0,"not guaranteed");check(Planner.hasProbabilistic(trial)&&trial.pending()>0,"risk marked");check(IndustrialLab.stages(trial).isEmpty(),"block deterministic lab");check(Planner.efficiency(trial,normal,goal)==Efficiency.UNCERTAIN,"no fake comparison");
   Planner.selectMethod(c,p,nugget,wash.id());p.expandBases=true;Result expanded=Planner.calculate(c,p);check(expanded.nodes().get(gravel).method.id().equals("milling"),"new subtree");check(expanded.bases().get(cobble)==count*72,"full new dependency");check(IndustrialLab.loads(expanded,5).stream().allMatch(IndustrialLab.Load::expected),"load uncertainty");
   p.external.add(gravel);check(Planner.calculate(c,p).bases().containsKey(gravel),"manual external respected");
   p.methods.remove(nugget);check(!Planner.hasProbabilistic(Planner.calculate(c,p)),"automatic resets chance");
  }
  Project p=new Project();p.target=nugget;try{Planner.selectMethod(c,p,nugget,ref.id());throw new AssertionError("reference accepted");}catch(IllegalArgumentException expected){checks++;}
  check(Planner.referenceNode(ref).method.equals(ref),"reference preview");check(c.references(nugget).size()==1,"dedup");
  Catalog only=new Catalog();only.add(wash);Result r=Planner.calculate(only,p);check(r.nodes().get(nugget).method==null,"only chance remains external by default");check(r.bases().get(nugget)==64,"external amount");
  c.clearReferences();check(Planner.allAlternatives(c,nugget,"").size()==2,"refresh reference only");
  check(Planner.classify(c,c.forItem(iron).getFirst(),"craft")==AlternativeClass.SPECIAL,"rare method class");
  System.out.println("RecipeIntelligenceTest: "+checks+" checks passed");
 }
}
