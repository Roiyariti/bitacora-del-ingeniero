import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.*;
import java.util.*;
public class IntelligentPlannerTest {
 static int checks;
 static void check(boolean v,String m){if(!v)throw new AssertionError(m);checks++;}
 static Method m(String id,String output,long yield,String in,long qty,double ticks,double stress,int rank){return new Method(id,output,yield,List.of(new Input(List.of(in),qty)),"Machine",ticks,stress,true,rank,"");}
 static Project p(String target,Goal goal){Project p=new Project();p.target=target;p.amount=64;p.minutes=1;p.goal=goal;return p;}
 static String chosen(Result r,String node){return r.nodes().get(node).method.id();}
 public static void main(String[] args){
  Catalog c=new Catalog();c.add(m("default","product",1,"ore",4,200,8,0));c.add(m("efficient","product",2,"ore",1,800,8,1));c.add(m("fast","product",1,"ore",3,20,8,2));c.add(m("lowstress","product",1,"ore",3,200,.01,3));c.add(m("cycle","product",1,"product",1,1,0,4));c.sort();
  Project p=p("product",Goal.BALANCED);check(chosen(Planner.calculate(c,p),"product").equals("default"),"legacy default");
  p.goal=Goal.MATERIALS;check(chosen(Planner.calculate(c,p),"product").equals("efficient"),"materials");
  p.goal=Goal.SPEED;check(chosen(Planner.calculate(c,p),"product").equals("fast"),"work");
  p.goal=Goal.STRESS;check(chosen(Planner.calculate(c,p),"product").equals("lowstress"),"stress");
  p.goal=Goal.MACHINES;check(chosen(Planner.calculate(c,p),"product").equals("fast"),"machines");
  check(p.methods.isEmpty(),"optimizer does not mutate project");
  p.methods.put("product","default");check(chosen(Planner.calculate(c,p),"product").equals("default"),"explicit selection preserved");
  var r=Planner.compare(c,p,"product","efficient");check(chosen(r,"product").equals("efficient"),"explicit comparison overrides lock temporarily");check(p.methods.get("product").equals("default"),"comparison does not mutate lock");
  p.methods.clear();p.automatic=false;check(Planner.calculate(c,p).pending()==1,"manual mode preserved");p.automatic=true;
  p.external.add("product");check(Planner.calculate(c,p).nodes().get("product").method==null,"external remains external");p.external.clear();
  Catalog deep=new Catalog();deep.add(m("cheap_local","x",1,"a",1,20,1,0));deep.add(m("cheap_global","x",1,"b",2,20,1,1));deep.add(m("expensive_a","a",1,"raw",100,20,1,0));deep.sort();p=p("x",Goal.MATERIALS);check(chosen(Planner.calculate(deep,p),"x").equals("cheap_global"),"whole dependency graph not local input count");
  Catalog fluid=new Catalog();fluid.add(m("fluid","x",1,"fluid/water",1000,20,1,0));p=p("x",Goal.MATERIALS);Metrics metrics=Planner.metrics(Planner.calculate(fluid,p));check(metrics.items()==0&&metrics.fluid()==64000,"separate fluid units");
  deep.defaultBases.add("a");p=p("x",Goal.BALANCED);check(Planner.compare(deep,p,"a","expensive_a").nodes().get("a").method!=null,"compare explicit method for default base");
  for(int i=1;i<=500;i++){p=p("product",Goal.MATERIALS);p.amount=i;var plan=Planner.calculate(c,p);check(chosen(plan,"product").equals("efficient"),"bounded deterministic material choice "+i);check(plan.bases().get("ore")==((i+1)/2),"rounded material count "+i);}
  System.out.println("IntelligentPlannerTest: "+checks+" checks passed");
 }
}
