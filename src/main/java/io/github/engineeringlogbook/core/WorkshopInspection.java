package io.github.engineeringlogbook.core;
/** Presentation-independent network status; unknown values must never look like zero load. */
public final class WorkshopInspection {
 public enum Status { UNKNOWN, PAUSED, CONFLICT, OVERLOADED, STOPPED, ACTIVE }
 public record Reading(Status status,double rpm,double used,double capacity,double remaining,double percent){}
 public static Reading read(double rpm,KineticNetworks.Network net,boolean running,boolean enforce){
  if(net==null)return new Reading(Status.UNKNOWN,rpm,Double.NaN,Double.NaN,Double.NaN,Double.NaN);
  boolean unknown=net.unknown();double used=unknown?Double.NaN:net.impact(),cap=unknown?Double.NaN:net.capacity();
  double percent=unknown?Double.NaN:cap>0?100*used/cap:used>0?Double.POSITIVE_INFINITY:Double.NaN;
  Status status=net.conflict()?Status.CONFLICT:net.overloaded()?Status.OVERLOADED:!running?Status.PAUSED:unknown?Status.UNKNOWN:Math.abs(rpm)<.001?Status.STOPPED:Status.ACTIVE;
  return new Reading(status,rpm,used,cap,unknown?Double.NaN:cap-used,percent);
 }
 public enum Action { SEQUENCE, INVENTORY, SOURCE, SPEED, SWITCH, INSPECT }
 public static Action action(String id,boolean sequence,boolean inventory,boolean source,boolean controller,boolean powered){
  if(sequence)return Action.SEQUENCE;if(inventory)return Action.INVENTORY;if(source)return Action.SOURCE;if(controller)return Action.SPEED;
  if(powered&&java.util.Set.of("minecraft:lever","create:clutch","create:gearshift","create:adjustable_chain_gearshift","create:gantry_shaft").contains(id))return Action.SWITCH;
  return Action.INSPECT;
 }
 private WorkshopInspection(){}
}
