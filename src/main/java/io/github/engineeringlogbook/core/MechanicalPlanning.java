package io.github.engineeringlogbook.core;
import java.util.*;
public final class MechanicalPlanning {
 public static final String MACHINE="Elaboración mecánica";
 public static boolean category(String id){if(id==null)return false;return id.equals("create:mechanical_crafting")||id.equals("create:mechanical_crafter")||id.matches("toomanyrecipeviewers:/?(?:create[:/])?mechanical_crafting");}
 public static List<Planner.Input> expandSlots(List<String> options,long amount){
  if(amount<1||amount>256||options.isEmpty())throw new IllegalArgumentException("Invalid occupied slots");
  return Collections.nCopies((int)amount,new Planner.Input(options.stream().distinct().sorted().toList(),1));
 }
 public static Planner.Method method(String id,String output,long amount,List<Planner.Input> inputs,double impact){
  if(inputs.isEmpty()||inputs.size()>256||inputs.stream().anyMatch(i->i.amount()!=1||i.options().contains(output)))throw new IllegalArgumentException("Invalid mechanical ingredients");
  return new Planner.Method(id,output,amount,inputs,MACHINE,120,impact*inputs.size(),true,2,"Tiempo aproximado; estructura de elaboradores; no simula el ensamblado físico.");
 }
 public static int crafters(Planner.Method m){return MACHINE.equals(m.machine())?m.inputs().size():0;}
 private MechanicalPlanning(){}
}
