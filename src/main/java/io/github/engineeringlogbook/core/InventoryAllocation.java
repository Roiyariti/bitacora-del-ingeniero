package io.github.engineeringlogbook.core;
import java.util.*;
/** Allocates each physical slot at most once, in inventory order. */
public final class InventoryAllocation {
 public record Slot(String key,long amount){}
 public static List<Long> allocate(List<Slot> slots,Map<String,Long> required){Map<String,Long> left=new HashMap<>(required);List<Long> out=new ArrayList<>();for(Slot s:slots){long n=Math.min(Math.max(0,s.amount()),Math.max(0,left.getOrDefault(s.key(),0L)));out.add(n);if(n>0)left.merge(s.key(),-n,Long::sum);}return List.copyOf(out);}
 private InventoryAllocation(){}
}
