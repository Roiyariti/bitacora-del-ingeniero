package io.github.engineeringlogbook.core;

import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;

/** Native sequenced recipe model: one base, repeated operations, one weighted final roll. */
public record AssemblyPlan(String id, Planner.Input base, int loops, List<Step> steps, List<Reward> rewards, String intermediate) {
    public record Step(String machine, List<Planner.Input> additions, double ticks, double stress) {
        public Step { additions=List.copyOf(additions); if(!Set.of("create:deployer","create:mechanical_press").contains(machine)||!Double.isFinite(ticks)||ticks<=0||!Double.isFinite(stress)||stress<0)throw new IllegalArgumentException("Unsupported assembly step"); }
    }
    public record Reward(String item,long count,double weight){public Reward{if(item.isBlank()||count<1||!Double.isFinite(weight)||weight<=0)throw new IllegalArgumentException("Invalid assembly result");}}
    public record Part(String block,Map<String,String> properties){public Part{properties=Map.copyOf(properties);}}
    public record Layout(Map<Cell,Part> parts, List<Cell> stations, List<Cell> motors){public Cell belt(){Cell m=motors.getFirst();return new Cell(m.x(),m.y(),m.z()+1);}public Cell input(){Cell b=belt();return new Cell(b.x()-1,b.y()+1,b.z());}public Cell output(){Cell b=belt();return new Cell(b.x()+2*stations.size()+1,b.y()+1,b.z());}public Cell ingredient(int i){Cell p=stations.get(i);return new Cell(p.x(),p.y()+1,p.z());}public Layout{parts=Collections.unmodifiableMap(new LinkedHashMap<>(parts));stations=List.copyOf(stations);motors=List.copyOf(motors);}}
    public AssemblyPlan(String id,Planner.Input base,int loops,List<Step> steps,List<Reward> rewards){this(id,base,loops,steps,rewards,base.options().getFirst());}
    public AssemblyPlan {Objects.requireNonNull(intermediate);Objects.requireNonNull(base);steps=List.copyOf(steps);rewards=List.copyOf(rewards);if(loops<1||loops>1000||steps.isEmpty()||steps.size()>14||rewards.isEmpty()||!Double.isFinite(rewards.stream().mapToDouble(Reward::weight).sum()))throw new IllegalArgumentException("Unsupported sequence size");}
    public double chance(Reward r){return r.weight()/rewards.stream().mapToDouble(Reward::weight).sum();}
    public Planner.Method method(String note){Reward out=rewards.getFirst();List<Planner.Input> inputs=new ArrayList<>();inputs.add(base);for(Step s:steps)for(Planner.Input i:s.additions())inputs.add(new Planner.Input(i.options(),Math.multiplyExact(i.amount(),loops)));double ticks=steps.stream().mapToDouble(Step::ticks).sum()*loops;double stress=steps.stream().mapToDouble(Step::stress).sum();return new Planner.Method(id,out.item(),out.count(),inputs,"Ensamblaje secuencial",ticks,stress,true,2,note,0,List.of(),Map.of(),rewards.size()==1?0:out.count()*chance(out));}
    /** One station per distinct step position, reusing the same row for every pass. */
    public Layout layout(int x,int y,int z){Map<Cell,Part> parts=new LinkedHashMap<>();List<Cell> stations=new ArrayList<>(),motors=new ArrayList<>();int last=2*steps.size();for(int i=0;i<=last;i++)put(parts,new Cell(x+i,y,z),"create:belt",Map.of("facing","east","slope","horizontal","part",i==0?"start":i==last?"end":"middle"));Cell drive=new Cell(x,y,z-1);put(parts,drive,"create:creative_motor",Map.of("facing","south"));motors.add(drive);put(parts,new Cell(x-1,y+1,z),"minecraft:barrel",Map.of("facing","east"));put(parts,new Cell(x,y+1,z),"create:andesite_belt_funnel",Map.of("facing","east","shape","pushing"));put(parts,new Cell(x+last+1,y+1,z),"minecraft:barrel",Map.of("facing","west"));put(parts,new Cell(x+last,y+1,z),"create:andesite_belt_funnel",Map.of("facing","west","shape","pulling"));for(int i=0;i<steps.size();i++){Cell p=new Cell(x+1+2*i,y+2,z);Step step=steps.get(i);put(parts,p,step.machine(),step.machine().equals("create:deployer")?Map.of("facing","down","axis_along_first","false"):Map.of("facing","north"));stations.add(p);Cell motor=new Cell(p.x(),p.y(),p.z()-1);put(parts,motor,"create:creative_motor",Map.of("facing","south"));motors.add(motor);if(!step.additions().isEmpty())put(parts,new Cell(p.x(),p.y()+1,p.z()),"minecraft:barrel",Map.of("facing","up"));}return new Layout(parts,stations,motors);}
    private static void put(Map<Cell,Part> parts,Cell p,String block,Map<String,String> props){if(!p.valid()||parts.putIfAbsent(p,new Part(block,props))!=null)throw new IllegalArgumentException("Assembly outside workshop");}
    /** Reserve the entire work envelope (including open air below the machines), never overwrite. */
    public Optional<Layout> findSpace(Set<Cell> occupied){
        // Integral volume: one bounded grid build, then constant-time occupancy checks per candidate.
        int n=WorkshopDesign.SIZE+1;int[] sum=new int[n*n*n];
        for(Cell p:occupied)if(p.valid())sum[index(p.x()+1,p.y()+1,p.z()+1,n)]=1;
        for(int x=1;x<n;x++)for(int y=1;y<n;y++)for(int z=1;z<n;z++){int i=index(x,y,z,n);sum[i]+=sum[index(x-1,y,z,n)]+sum[index(x,y-1,z,n)]+sum[index(x,y,z-1,n)]-sum[index(x-1,y-1,z,n)]-sum[index(x-1,y,z-1,n)]-sum[index(x,y-1,z-1,n)]+sum[index(x-1,y-1,z-1,n)];}
        for(int y=0;y<=WorkshopDesign.SIZE-4;y++)for(int z=1;z<WorkshopDesign.SIZE-1;z++)for(int x=1;x+2*steps.size()+1<WorkshopDesign.SIZE;x++)if(volume(sum,n,x-1,y,z-1,x+2*steps.size()+2,y+4,z+2)==0)return Optional.of(layout(x,y,z));
        return Optional.empty();
    }
    private static int index(int x,int y,int z,int n){return (x*n+y)*n+z;}
    private static int volume(int[] s,int n,int x0,int y0,int z0,int x1,int y1,int z1){return s[index(x1,y1,z1,n)]-s[index(x0,y1,z1,n)]-s[index(x1,y0,z1,n)]-s[index(x1,y1,z0,n)]+s[index(x0,y0,z1,n)]+s[index(x0,y1,z0,n)]+s[index(x1,y0,z0,n)]-s[index(x0,y0,z0,n)];}
}
