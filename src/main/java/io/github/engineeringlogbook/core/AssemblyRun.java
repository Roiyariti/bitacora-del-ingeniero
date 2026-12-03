package io.github.engineeringlogbook.core;
import java.util.*;
import java.util.function.IntToDoubleFunction;
/** Single-workpiece virtual sequential bench. No physical entities or world writes. */
public final class AssemblyRun {
 public static final long CAPACITY=4096;
 public enum Status{PAUSED,NO_POWER,NO_INPUT,OUTPUT_FULL,PROCESSING}
 private final AssemblyPlan plan;private final Map<String,Long> in=new TreeMap<>(),out=new TreeMap<>();private final Random random;
 private final List<String> choices;private final List<Planner.Input> requirements;private boolean enabled,workpiece;private int step,cycle;private double progress;private long completed;private String lastResult="";
 public AssemblyRun(AssemblyPlan plan,List<String> chosen,Random random){this.plan=Objects.requireNonNull(plan);this.random=Objects.requireNonNull(random);requirements=new ArrayList<>();requirements.add(plan.base());for(var s:plan.steps())requirements.addAll(s.additions());choices=new ArrayList<>();for(int i=0;i<requirements.size();i++){var options=requirements.get(i).options();choices.add(i<chosen.size()&&options.contains(chosen.get(i))?chosen.get(i):options.getFirst());}}
 public String lastResult(){return lastResult;}
 public String baseItem(){return choices.getFirst();}
 public String ingredientFor(int index){if(index<0||index>=plan.steps().size()||plan.steps().get(index).additions().isEmpty())return "";int at=1;for(int i=0;i<index;i++)at+=plan.steps().get(i).additions().size();return choices.get(at);}
 public Map<String,Long> stageIngredients(int index){if(index<0||index>=plan.steps().size())return Map.of();Map<String,Long> result=new TreeMap<>();int at=1;for(int i=0;i<index;i++)at+=plan.steps().get(i).additions().size();for(var input:plan.steps().get(index).additions())result.merge(choices.get(at++),input.amount(),Long::sum);return Map.copyOf(result);}
 public String visibleItem(){return workpiece?plan.intermediate():baseItem();}
 public AssemblyPlan plan(){return plan;}public int step(){return step;}public int cycle(){return cycle;}public double progress(){return progress;}public long completed(){return completed;}public boolean enabled(){return enabled;}public boolean workpiece(){return workpiece;}
 public Map<String,Long> inputs(){return Map.copyOf(in);}public Map<String,Long> outputs(){return Map.copyOf(out);}public Map<String,Long> required(){Map<String,Long> r=new TreeMap<>();for(int i=0;i<requirements.size();i++)r.merge(choices.get(i),requirements.get(i).amount()*(i==0?1:plan.loops()),Long::sum);return r;}
 public void toggle(){enabled=!enabled;}public long supply(String key,long n){if(n<=0||!choices.contains(key))return 0;long amount=Math.min(n,CAPACITY-in.getOrDefault(key,0L));if(amount>0)in.merge(key,amount,Long::sum);return amount;}
 public long take(String key,long n){if(n<=0)return 0;long qty=Math.min(n,out.getOrDefault(key,0L));subtract(out,key,qty);return qty;}
 private static void subtract(Map<String,Long> map,String key,long qty){if(qty>0)map.computeIfPresent(key,(k,v)->v==qty?null:v-qty);}
 private Map<String,Long> need(){Map<String,Long> n=new TreeMap<>();if(!workpiece)n.put(choices.getFirst(),plan.base().amount());int i=1;for(int j=0;j<step;j++)i+=plan.steps().get(j).additions().size();for(var ingredient:plan.steps().get(step).additions())n.merge(choices.get(i++),ingredient.amount(),Long::sum);return n;}
 public Status status(double rpm){if(!enabled)return Status.PAUSED;if(!Double.isFinite(rpm)||Math.abs(rpm)<.001)return Status.NO_POWER;for(var e:need().entrySet())if(in.getOrDefault(e.getKey(),0L)<e.getValue())return Status.NO_INPUT;if(cycle==plan.loops()-1&&step==plan.steps().size()-1)for(var r:plan.rewards())if(out.getOrDefault(r.item(),0L)>CAPACITY-r.count())return Status.OUTPUT_FULL;return Status.PROCESSING;}
 public void tick(double seconds,IntToDoubleFunction speed){if(!Double.isFinite(seconds)||seconds<=0)return;double left=Math.min(1,seconds);for(int guard=0;guard<128&&left>1e-9;guard++){double rpm=speed.applyAsDouble(step);if(status(rpm)!=Status.PROCESSING)return;double duration=Math.max(.05,plan.steps().get(step).ticks()*64/Math.max(1,Math.abs(rpm))/20);double used=Math.min(left,(1-progress)*duration);progress=Math.min(1,progress+used/duration);left-=used;if(progress<1-1e-9)return;need().forEach((k,n)->subtract(in,k,n));workpiece=true;progress=0;if(++step==plan.steps().size()){step=0;if(++cycle==plan.loops()){cycle=0;workpiece=false;double pick=random.nextDouble()*plan.rewards().stream().mapToDouble(AssemblyPlan.Reward::weight).sum();var result=plan.rewards().getLast();for(var reward:plan.rewards()){pick-=reward.weight();if(pick<0){result=reward;break;}}out.merge(result.item(),result.count(),Long::sum);lastResult=result.item();completed++;}}}}
}
