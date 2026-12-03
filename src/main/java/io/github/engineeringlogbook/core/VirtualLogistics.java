package io.github.engineeringlogbook.core;
import java.util.*;
/** Explicit virtual routes; not physical conveyor or item entities. */
public final class VirtualLogistics {
 private VirtualLogistics(){}
 public static long transfer(MachineInventory from,MachineInventory to,long quota){if(from==to||quota<=0||to.recipe()==null)return 0;long moved=0;for(var e:new TreeMap<>(from.outputs()).entrySet()){if(moved>=quota)break;long accepted=to.supply(e.getKey(),Math.min(e.getValue(),quota-moved));long taken=from.take(e.getKey(),accepted);if(taken!=accepted)throw new IllegalStateException("Virtual transfer mismatch");moved+=taken;}return moved;}
}
