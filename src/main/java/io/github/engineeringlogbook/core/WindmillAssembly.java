package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
/** Deliberately bounded planar rotor: one hub and face-connected sails in its plane. */
public final class WindmillAssembly {
 public record Rotor(Cell bearing,Cell hub,Axis axis,int direction,Set<Cell> members,int sails,String issue){
  public Rotor{members=Set.copyOf(members);}
  public boolean valid(){return issue.isEmpty();}
  public int rpm(int setting,int perRpm){return !valid()||setting==0?0:Integer.signum(setting)*direction*Math.max(1,Math.min(16,sails/Math.max(1,perRpm)));}
  public Rotor reject(String message){return new Rotor(bearing,hub,axis,direction,members,sails,message);}
 }
 public static Rotor scan(Cell bearing,Axis axis,int direction,Set<Cell> hubs,Map<Cell,Axis> sails,int minimum){
  Cell hub=KineticPlacement.offset(bearing,axis,direction);Set<Cell> members=new LinkedHashSet<>();
  if(!hub.valid()||!hubs.contains(hub))return new Rotor(bearing,hub,axis,direction,members,0,"Falta bloque de unión delante del molino");
  members.add(hub);ArrayDeque<Cell> queue=new ArrayDeque<>();queue.add(hub);int count=0;
  while(!queue.isEmpty()){Cell p=queue.remove();for(Axis a:Axis.values())if(a!=axis)for(int s:new int[]{-1,1}){Cell q=KineticPlacement.offset(p,a,s);if(q.valid()&&sails.containsKey(q)&&(sails.get(q)==null||sails.get(q)==axis)&&members.add(q)){queue.add(q);count++;}}}
  return new Rotor(bearing,hub,axis,direction,members,count,count<Math.max(0,minimum)?"Velas insuficientes: "+count+" / "+minimum:"");
 }
 /** Freeform rotor: traverse face-connected structural blocks and sails in all three axes.
  * The caller supplies only supported movable blocks; the bearing itself is never a member. */
 public static Rotor scanConnected(Cell bearing,Axis axis,int direction,Set<Cell> structure,Set<Cell> sails,int minimum){
  Cell hub=KineticPlacement.offset(bearing,axis,direction);Set<Cell> members=new LinkedHashSet<>();
  if(!hub.valid()||!structure.contains(hub))return new Rotor(bearing,hub,axis,direction,members,0,"Falta bloque de unión delante del molino");
  members.add(hub);ArrayDeque<Cell> queue=new ArrayDeque<>();queue.add(hub);int count=sails.contains(hub)?1:0;
  while(!queue.isEmpty())for(Cell q:neighbors(queue.remove()))if(!q.equals(bearing)&&(structure.contains(q)||sails.contains(q))&&members.add(q)){queue.add(q);if(sails.contains(q))count++;}
  return new Rotor(bearing,hub,axis,direction,members,count,count<Math.max(0,minimum)?"Velas insuficientes: "+count+" / "+minimum:"");
 }
 public static List<Cell> neighbors(Cell p){List<Cell> out=new ArrayList<>(6);for(Axis a:Axis.values())for(int sign:new int[]{-1,1}){Cell q=KineticPlacement.offset(p,a,sign);if(q.valid())out.add(q);}return out;}
 public static Set<Cell> frontier(Rotor rotor,Set<Cell> occupied){Set<Cell> result=new LinkedHashSet<>();for(Cell p:rotor.members())for(Cell q:neighbors(p))if(!occupied.contains(q)&&!q.equals(rotor.bearing()))result.add(q);return result;}
 public static Map<Cell,Rotor> rejectShared(Map<Cell,Rotor> rotors){Map<Cell,Integer> count=new HashMap<>();rotors.values().forEach(r->r.members.forEach(p->count.merge(p,1,Integer::sum)));Map<Cell,Rotor> out=new LinkedHashMap<>();rotors.forEach((p,r)->out.put(p,r.members.stream().anyMatch(q->count.get(q)>1)?r.reject("Rotor compartido con otro molino"):r));return Map.copyOf(out);}
 private WindmillAssembly(){}
}
