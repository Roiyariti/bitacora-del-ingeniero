import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.*;
import java.util.*;

public class PlannerTest {
 static int count;
 static Input in(String s,long n){return new Input(List.of(s),n);}
 static Method method(String id,String out,long yield,Input... input){return new Method(id,out,yield,List.of(input),"Test machine",200,4,true,1,"");}
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);System.out.println("PASS: "+label);count++;}
 static Project target(String s,long qty){Project p=new Project();p.target=s;p.amount=qty;p.minutes=1;p.rpm=64;return p;}
 public static void main(String[] args){
  Catalog c=new Catalog();c.add(method("a","A",1,in("B",1),in("C",1)));c.add(method("b","B",1,in("D",1)));c.add(method("c","C",1,in("D",1)));c.add(method("d","D",4,in("E",2)));c.sort();
  Project p=target("A",5);Result r=Planner.calculate(c,p);
  check(r.nodes().get("D").demand==10,"shared intermediate aggregates both branches");
  check(r.nodes().get("D").operations==3 && r.nodes().get("D").surplus==2,"ceil batches and surplus");
  check(r.bases().get("E")==6,"raw material total");
  check(r.nodes().get("A").machines==1&&r.nodes().get("A").stress==256,"machine count and stress at 64 rpm");
  p.amount=50;r=Planner.calculate(c,p);check(r.nodes().get("A").machines==9,"parallel machine rounding");
  p.speeds.put("A",128);r=Planner.calculate(c,p);check(r.nodes().get("A").machines==5&&r.nodes().get("A").rpm==128,"per-stage speed");
  p.automatic=false;r=Planner.calculate(c,p);check(r.pending()==1&&r.nodes().size()==1,"manual selection stops unresolved branch");
  p.methods.put("A","a");r=Planner.calculate(c,p);check(r.pending()==2,"manual expands one stage");
  p.automatic=true;p.external.add("D");r=Planner.calculate(c,p);check(r.bases().get("D")==100&&!r.bases().containsKey("E"),"forced external material");
  Catalog loop=new Catalog();loop.add(method("x","X",1,in("Y",1)));loop.add(method("y","Y",1,in("X",1)));loop.sort();r=Planner.calculate(loop,target("X",1));check(r.bases().get("X")==1 && r.warnings().stream().anyMatch(s->s.contains("ciclos")),"cycle breaks into external supply");
  Catalog alt=new Catalog();alt.add(method("z","Z",1,new Input(List.of("oak","birch"),2)));alt.sort();p=target("Z",3);p.alternatives.put("z#0","birch");r=Planner.calculate(alt,p);check(r.bases().get("birch")==6,"ingredient alternatives");
  Catalog fluids=new Catalog();fluids.add(method("liquid","fluid/water",250,in("ice",1)));fluids.sort();r=Planner.calculate(fluids,target("fluid/water",1000));check(r.bases().get("ice")==4,"fluid amounts in millibuckets");
  c.defaultBases.add("D");p=target("A",5);r=Planner.calculate(c,p);check(r.bases().get("D")==10,"default base boundary");p.methods.put("D","d");r=Planner.calculate(c,p);check(r.bases().get("E")==6,"override default base");
  Catalog reverse=new Catalog();reverse.add(method("block","ingot",9,in("block",1)));reverse.add(method("compress","block",1,in("ingot",9)));reverse.add(new Method("smelt","ingot",1,List.of(in("ore",1)),"Furnace",200,0,false,5,""));reverse.sort();r=Planner.calculate(reverse,target("ingot",5));check(r.nodes().get("ingot").method.id().equals("smelt"),"prefer real production over reversible compression");
  Method optimal=method("optimal","Z",1,in("X",1));check(Planner.suggestedRpm(optimal,6,1)==64,"lowest sufficient RPM");check(Planner.suggestedRpm(optimal,1000,1)==-1,"parallel machines required at maximum RPM");
  Method drill=new Method("generator","stone",1,List.of(),"Drill",40,4,true,0,"",30,List.of("water","lava"));
  check(Math.abs(Planner.duration(drill,64)-3.5)<0.0001,"renewal delay is independent of RPM");check(Math.abs(Planner.duration(drill,128)-2.5)<0.0001,"renewable extraction speed and waiting time");
  Catalog gen=new Catalog();gen.add(drill);gen.sort();r=Planner.calculate(gen,target("stone",100));check(r.bases().isEmpty()&&r.nodes().get("stone").operations==100&&drill.reusable().size()==2,"generator setup materials are not consumed per operation");
  check(Planner.timesForDisplay(3,250)==750,"edge quantities in item or fluid units");
  p=target("Z",3);p.alternatives.put("z#0","birch");r=Planner.calculate(alt,p);check(r.nodes().get("Z").chosenInputs.equals(List.of("birch")),"visual ingredient matches selected alternative");
  Catalog multi=new Catalog();multi.add(new Method("dual","product",2,List.of(in("raw",1)),"Molino",40,4,true,1,"",0,List.of(),Map.of("other",3L)));r=Planner.calculate(multi,target("product",5));check(r.nodes().get("product").method.coproducts().get("other")==3&&Planner.timesForDisplay(r.nodes().get("product").operations,3)==9,"guaranteed coproduct quantities");check(r.bases().get("raw")==3&&!r.bases().containsKey("other"),"coproducts do not silently change demand");
  Catalog cutter=new Catalog();cutter.add(new Method("cut","slab",2,List.of(in("stone",1)),"Cortapiedras",20,0,false,8,""));r=Planner.calculate(cutter,target("slab",4));check(r.machines()==0&&r.stress()==0,"stonecutter remains manual");
  System.out.println(count+" tests passed");
 }
}
