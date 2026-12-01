package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.Planner;
import java.util.*;
public class PlanSummaryTest {
 public static void main(String[] args){
  var c=new Planner.Catalog();c.add(new Planner.Method("test:a","a",2,List.of(new Planner.Input(List.of("b"),3)),"Trituradoras",120,8,true,0,""));
  var p=new Planner.Project();p.target="a";p.amount=3;var r=Planner.calculate(c,p);var s=PlanSummary.of(r);
  if(s.processes().size()!=1||s.materials().get("b")!=6||s.surplus().get("a")!=1)throw new AssertionError("summary totals");
  if(s.equipment().get("create:crushing_wheel")!=2*r.nodes().get("a").machines)throw new AssertionError("equipment multiplicity");
  p.target="";if(!PlanSummary.of(Planner.calculate(c,p)).equipment().isEmpty())throw new AssertionError("empty");
  int n=3;for(int h:new int[]{180,202,240,270,360,480,720})for(boolean sheet:new boolean[]{true,false})for(boolean tools:new boolean[]{true,false}){var g=BookLayout.of(426,h,sheet,true,true,tools);int b=PlanSummary.bottom(h,g.bottom(),sheet,tools);int foot=h-25-((sheet||!tools?1:2)-1)*17;if(b+PlanSummary.GAP+2*PlanSummary.rowHeight(h)+2>foot||b-g.top()<40)throw new AssertionError("summary geometry "+h+" "+sheet+" "+tools+" "+b);n++;}
  System.out.println(n+" plan summary tests passed");
 }
}
