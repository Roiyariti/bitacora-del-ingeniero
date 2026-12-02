import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.*;
import java.util.*;
public class AlternativeRecipesTest {
 static int checks;
 static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);checks++;}
 static Method m(String id,String output,List<String> in,int rank){return new Method(id,output,1,List.of(new Input(in,1)),id,250,4,true,rank,"");}
 public static void main(String[] args){
  String gravel="minecraft:gravel",cobble="minecraft:cobblestone",infested="minecraft:infested_stone_bricks";
  Catalog c=new Catalog();c.add(m("crushing",gravel,List.of(infested),1));c.add(m("milling",gravel,List.of(cobble),2));c.defaultBases.add(cobble);c.sort();
  for(Goal goal:Goal.values())for(int count=1;count<=128;count++){
   Project p=new Project();p.target=gravel;p.amount=count;p.goal=goal;
   Result auto=Planner.calculate(c,p);check(auto.nodes().get(gravel).method.id().equals("milling"),"ordinary source");check(auto.bases().get(cobble)==count,"correct supply");
   check(Planner.alternatives(c,gravel).size()==2,"retain both recipes");
   Result trial=Planner.previewMethod(c,p,gravel,"crushing");check(trial.bases().get(infested)==count,"preview manual alternative");check(p.methods.isEmpty(),"preview doesn't mutate");
   p.done.add(gravel);p.done.add("other");Planner.selectMethod(c,p,gravel,"crushing");check(!p.done.contains(gravel)&&p.done.contains("other"),"invalidate only changed process");check(Planner.calculate(c,p).bases().equals(trial.bases()),"preview equals applied plan");
   p.external.add(gravel);check(Planner.previewMethod(c,p,gravel,"milling").bases().containsKey(cobble),"preview external override");check(p.external.contains(gravel),"preview preserves external setting");
   Planner.selectMethod(c,p,gravel,"milling");check(!p.external.contains(gravel),"explicit recipe clears external override");
  }
  Catalog mixed=new Catalog();mixed.add(m("mixed",gravel,List.of(infested,cobble),1));Project p=new Project();p.target=gravel;check(Planner.calculate(mixed,p).bases().containsKey(cobble),"prefer ordinary ingredient variant");p.alternatives.put("mixed#0",infested);check(Planner.calculate(mixed,p).bases().containsKey(infested),"manual ingredient respected");
  try{Planner.selectMethod(c,p,gravel,"unknown");throw new AssertionError("invalid choice accepted");}catch(IllegalArgumentException expected){checks++;}
  System.out.println("AlternativeRecipesTest: "+checks+" checks passed");
 }
}
