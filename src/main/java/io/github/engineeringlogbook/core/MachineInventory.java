package io.github.engineeringlogbook.core;
import java.util.*;

/** Isolated deterministic machine buffer. No real inventory, world or transfer side effects. */
public final class MachineInventory {
 public static final long CAPACITY=4096;
 public record Recipe(Planner.Method method,Map<String,Long> inputs,Map<String,Long> outputs){
  public Recipe{Objects.requireNonNull(method);inputs=Map.copyOf(inputs);outputs=Map.copyOf(outputs);if(method.probabilistic()||!method.reusable().isEmpty()||inputs.isEmpty()||outputs.isEmpty()||inputs.values().stream().anyMatch(v->v<1||v>CAPACITY)||outputs.values().stream().anyMatch(v->v<1||v>CAPACITY)||inputs.keySet().stream().anyMatch(k->k.startsWith("fluid/"))||outputs.keySet().stream().anyMatch(k->k.startsWith("fluid/")))throw new IllegalArgumentException("Unsupported virtual recipe");}
  public static Recipe of(Planner.Method m){Map<String,Long> in=new TreeMap<>(),out=new TreeMap<>();for(var i:m.inputs())in.merge(i.options().getFirst(),i.amount(),Math::addExact);out.put(m.output(),m.yield());m.coproducts().forEach((k,v)->out.merge(k,v,Math::addExact));return new Recipe(m,in,out);}
 }
 public enum Status { PAUSED, NO_POWER, NO_RECIPE, NO_INPUT, OUTPUT_FULL, PROCESSING }
 private Recipe recipe;private final Map<String,Long> in=new TreeMap<>(),out=new TreeMap<>();private double progress;private long completed;private boolean enabled;
 public Recipe recipe(){return recipe;}public Map<String,Long> inputs(){return Map.copyOf(in);}public Map<String,Long> outputs(){return Map.copyOf(out);}public double progress(){return progress;}public long completed(){return completed;}public boolean enabled(){return enabled;}
 public void toggle(){enabled=!enabled;}
 public boolean select(Recipe r){if(Objects.equals(recipe,r))return true;if(!in.isEmpty()||!out.isEmpty()||progress>0)return false;recipe=r;completed=0;enabled=false;return true;}
 public long supply(String k,long qty){if(recipe==null||qty<=0||!recipe.inputs().containsKey(k))return 0;long n=Math.min(qty,CAPACITY-in.getOrDefault(k,0L));if(n>0)in.merge(k,n,Long::sum);return n;}
 public long take(String k,long qty){if(qty<=0)return 0;long n=Math.min(qty,out.getOrDefault(k,0L));if(n>0)subtract(out,k,n);return n;}
 public void clear(){in.clear();out.clear();progress=0;completed=0;enabled=false;}
 private static void subtract(Map<String,Long> map,String k,long n){map.computeIfPresent(k,(key,v)->v==n?null:v-n);}
 public Status status(double rpm){if(recipe==null)return Status.NO_RECIPE;if(!enabled)return Status.PAUSED;if(!Double.isFinite(rpm)||Math.abs(rpm)<.001)return Status.NO_POWER;for(var e:recipe.inputs().entrySet())if(in.getOrDefault(e.getKey(),0L)<e.getValue())return Status.NO_INPUT;for(var e:recipe.outputs().entrySet())if(out.getOrDefault(e.getKey(),0L)>CAPACITY-e.getValue())return Status.OUTPUT_FULL;return Status.PROCESSING;}
 public void tick(double seconds,double rpm){if(!Double.isFinite(seconds)||seconds<=0||status(rpm)!=Status.PROCESSING)return;double remaining=Math.min(seconds,1);int loops=0;while(remaining>1e-9&&status(rpm)==Status.PROCESSING&&loops++<128){double duration=Planner.duration(recipe.method(),(int)Math.max(1,Math.min(256,Math.round(Math.abs(rpm)))));double used=Math.min(remaining,(1-progress)*duration);progress=Math.min(1,progress+used/duration);remaining-=used;if(progress>=1-1e-9){recipe.inputs().forEach((k,n)->subtract(in,k,n));recipe.outputs().forEach((k,n)->out.merge(k,n,Long::sum));completed++;progress=0;}}}
}
