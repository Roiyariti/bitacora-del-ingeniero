package io.github.engineeringlogbook.core;

import java.util.*;
import java.util.function.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;

/** Bounded, isolated belt transport. Multiple spaced packets per lane; blocked packets queue without disappearing. */
public final class PhysicalTransport {
 public record Stack(String item,int count){public Stack{Objects.requireNonNull(item);if(item.isBlank()||count<1||count>64)throw new IllegalArgumentException("stack");}}
 public record Lane(List<Cell> cells,double speed){public Lane{cells=List.copyOf(cells);if(cells.size()<2)throw new IllegalArgumentException("lane");if(!Double.isFinite(speed))speed=0;} public Cell start(){return cells.getFirst();}}
 public record Packet(Stack stack,double position){}
 public record Draw(Stack stack,double x,double y,double z,Cell cell){}
 public interface Port {
  Stack peek();
  default Stack peek(String filter){Stack s=peek();return s!=null&&(filter.isEmpty()||filter.equals(s.item()))?s:null;}
  void remove(Stack s); int accept(Stack s);
 }
 public static final class Store implements Port {
  private final TreeMap<String,Long> items=new TreeMap<>();private final long capacity;private long total;
  public Store(long capacity){if(capacity<1||capacity>65536)throw new IllegalArgumentException("capacity");this.capacity=capacity;}
  public Map<String,Long> items(){return Map.copyOf(items);} public long total(){return total;} public long capacity(){return capacity;}
  public int add(String k,int n){if(n<=0||k==null||k.isBlank())return 0;int accepted=(int)Math.min(n,capacity-total());if(accepted>0){items.merge(k,(long)accepted,Long::sum);total+=accepted;}return accepted;}
  public int take(String k,int n){if(n<=0||k==null)return 0;int taken=(int)Math.min(n,items.getOrDefault(k,0L));if(taken>0){items.computeIfPresent(k,(a,v)->v==taken?null:v-taken);total-=taken;}return taken;}
  public Stack peek(){return peek("");} public Stack peek(String filter){var e=filter.isEmpty()?items.firstEntry():items.floorEntry(filter);return e==null||(!filter.isEmpty()&&!filter.equals(e.getKey()))?null:new Stack(e.getKey(),(int)Math.min(64,e.getValue()));}
  public void remove(Stack s){if(take(s.item(),s.count())!=s.count())throw new IllegalStateException("storage changed");} public int accept(Stack s){return add(s.item(),s.count());}
 }
 private static final double GAP=.8, EPS=1e-7;
 private static final int MAX_PACKETS=8192;
 private static final class Cargo {Stack stack; double position,previous; Cargo(Stack s,double p){stack=s;position=previous=p;}}
 private final Map<Cell,List<Cargo>> queues=new LinkedHashMap<>();
 private final Map<Cell,List<Cell>> geometry=new HashMap<>();private long delivered; private int count;private final Map<String,Long> recovered=new TreeMap<>();
 public long delivered(){return delivered;}
 public int packetCount(){return count;}
 /** Compatibility snapshot: leading packet in each occupied lane. */
 public Map<Cell,Packet> packets(){Map<Cell,Packet> result=new LinkedHashMap<>();queues.forEach((k,v)->{if(!v.isEmpty()){Cargo c=v.getFirst();result.put(k,new Packet(c.stack,c.position));}});return Map.copyOf(result);}
 public List<Packet> lanePackets(Cell start){return queues.getOrDefault(start,List.of()).stream().map(c->new Packet(c.stack,c.position)).toList();}
 public Map<String,Long> recovered(){return Map.copyOf(recovered);} public void clear(){queues.clear();geometry.clear();recovered.clear();delivered=0;count=0;}
 public void sync(List<Lane> lanes){if(geometry.size()==lanes.size()&&lanes.stream().allMatch(l->Objects.equals(geometry.get(l.start()),l.cells())))return;Map<Cell,List<Cell>> next=new HashMap<>();for(Lane l:lanes)next.put(l.start(),l.cells());for(var it=queues.entrySet().iterator();it.hasNext();){var e=it.next();if(!Objects.equals(geometry.get(e.getKey()),next.get(e.getKey()))){for(Cargo c:e.getValue())recovered.merge(c.stack.item(),(long)c.stack.count(),Long::sum);count-=e.getValue().size();it.remove();}}geometry.clear();geometry.putAll(next);}
 public void archive(Store store){store.items().forEach((k,v)->{archive(k,v);store.take(k,v.intValue());});}
 public void archive(String item,long amount){if(item!=null&&!item.isBlank()&&amount>0)recovered.merge(item,amount,Math::addExact);}
 public void archive(MachineInventory machine){machine.inputs().forEach(this::archive);machine.outputs().forEach(this::archive);machine.clear();}
 public int recover(String item,Store store){long n=recovered.getOrDefault(item,0L);int moved=store.add(item,(int)Math.min(Integer.MAX_VALUE,n));if(moved>0)recovered.computeIfPresent(item,(k,v)->v==moved?null:v-moved);return moved;}
 private boolean room(Lane lane,double pos){return packetCount()<MAX_PACKETS&&space(lane,pos);}
 private boolean space(Lane lane,double pos){return Math.abs(lane.speed())>EPS&&Objects.equals(geometry.get(lane.start()),lane.cells())&&queues.getOrDefault(lane.start(),List.of()).stream().noneMatch(c->Math.abs(c.position-pos)<GAP-EPS);}
 private boolean injectAt(Lane lane,Stack s,double pos){if(!room(lane,pos))return false;queues.computeIfAbsent(lane.start(),k->new ArrayList<>()).add(new Cargo(s,pos));count++;return true;}
 public boolean inject(Lane lane,Stack s){return injectAt(lane,s,lane.speed()>0?.5:lane.cells().size()-.5);}
 private static final Comparator<Cell> ORDER=Comparator.comparingInt(Cell::x).thenComparingInt(Cell::y).thenComparingInt(Cell::z);
 public void tick(List<Lane> lanes,Function<Cell,Port> sources,Function<Cell,Port> sinks){
  sync(lanes);List<Lane> ordered=lanes.stream().sorted(Comparator.comparing(Lane::start,ORDER)).toList();Map<Cell,Lane> entries=new HashMap<>();for(Lane l:ordered)if(Math.abs(l.speed())>EPS)entries.put(l.speed()>0?l.cells().getFirst():l.cells().getLast(),l);
  Set<Cargo> transferred=Collections.newSetFromMap(new IdentityHashMap<>());queues.values().forEach(q->q.forEach(c->c.previous=c.position));
  for(Lane l:ordered){if(Math.abs(l.speed())<=EPS)continue;boolean forward=l.speed()>0;int sign=forward?1:-1;double edge=forward?l.cells().size()-.5:.5;int end=forward?l.cells().size()-1:0;Cell last=l.cells().get(end);List<Cargo> q=queues.get(l.start());if(q==null||q.isEmpty())continue;q.sort((a,b)->sign*Double.compare(b.position,a.position));double ahead=edge+sign*GAP;
   for(Cargo c:new ArrayList<>(q)){if(transferred.contains(c)){ahead=c.position;continue;}double old=c.position;double bound=ahead-sign*GAP;double pos=forward?Math.max(old,Math.min(bound,old+Math.abs(l.speed()))):Math.min(old,Math.max(bound,old-Math.abs(l.speed())));pos=forward?Math.min(edge,pos):Math.max(edge,pos);boolean removed=false;
    // Try each crossed loading point, including intermediate side funnels. A full intermediate port does not erase cargo.
    int first=forward?(int)Math.ceil(old-.5-EPS):(int)Math.floor(old-.5+EPS);for(int i=first;i>=0&&i<l.cells().size()&&(forward?i+.5<=pos+EPS:i+.5>=pos-EPS);i+=sign){Port sink=sinks.apply(l.cells().get(i));if(sink==null)continue;int n=Math.max(0,Math.min(c.stack.count(),sink.accept(c.stack)));if(n>0){delivered+=n;if(n==c.stack.count()){q.remove(c);count--;removed=true;break;}c.stack=new Stack(c.stack.item(),c.stack.count()-n);}}
    if(removed)continue;c.position=pos;
    if(Math.abs(pos-edge)<EPS&&sinks.apply(last)==null){Cell before=l.cells().get(end-sign);Cell next=new Cell(2*last.x()-before.x(),2*last.y()-before.y(),2*last.z()-before.z());Lane dest=entries.get(next);if(dest!=null&&dest!=l){double entry=dest.speed()>0?.5:dest.cells().size()-.5;if(space(dest,entry)){q.remove(c);count--;injectAt(dest,c.stack,entry);transferred.add(queues.get(dest.start()).getLast());continue;}}}
    ahead=pos;
   }
  }
  // Feed after movement, only when the exact insertion point has space. Multiple sources can feed a lane.
  for(Lane l:ordered){if(Math.abs(l.speed())<=EPS)continue;for(int j=0;j<l.cells().size();j++){int i=l.speed()>0?j:l.cells().size()-1-j;double pos=i+.5;if(!room(l,pos))continue;Port src=sources.apply(l.cells().get(i));Stack s=src==null?null:src.peek();if(s!=null){src.remove(s);injectAt(l,s,pos);}}}
  queues.entrySet().removeIf(e->e.getValue().isEmpty());
 }
 public List<Draw> draws(){return draws(1);}
 public List<Draw> draws(double partial){double alpha=Double.isFinite(partial)?Math.max(0,Math.min(1,partial)):1;List<Draw> out=new ArrayList<>();for(var e:queues.entrySet()){List<Cell> cells=geometry.get(e.getKey());if(cells==null)continue;for(Cargo p:e.getValue()){double i=Math.max(0,Math.min(cells.size()-1,p.previous+(p.position-p.previous)*alpha-.5));int a=(int)i,b=Math.min(cells.size()-1,a+1);double t=i-a;Cell c=cells.get(a),d=cells.get(b);out.add(new Draw(p.stack,c.x()+.5+(d.x()-c.x())*t,c.y()+.92+(d.y()-c.y())*t,c.z()+.5+(d.z()-c.z())*t,c));}}return out;}
}
