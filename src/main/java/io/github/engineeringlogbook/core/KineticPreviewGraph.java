package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;

/** Solves relative RPM in a bounded graph; inconsistent components stop. */
public final class KineticPreviewGraph {
    public record Edge(Cell to,double ratio) {}
    public record Result(Map<Cell,Double> rpm,Set<Cell> conflicts) {}
    public static Result solve(Map<Cell,List<Edge>> graph,Map<Cell,Double> sources,double limit){
        Map<Cell,Double> out=new HashMap<>(); Set<Cell> conflicts=new HashSet<>();
        Set<Cell> visited=new HashSet<>();
        for(Cell root:graph.keySet()){
            if(!visited.add(root))continue;
            Map<Cell,Double> rel=new HashMap<>();rel.put(root,1d);
            ArrayDeque<Cell> q=new ArrayDeque<>();q.add(root);
            boolean bad=false; Double drive=null;
            while(!q.isEmpty()){
                Cell a=q.remove();double r=rel.get(a);
                if(sources.containsKey(a)){
                    double v=sources.get(a)/r;
                    if(drive!=null&&!close(drive,v))bad=true;else drive=v;
                }
                for(Edge e:graph.getOrDefault(a,List.of())){
                    double n=r*e.ratio();
                    if(!Double.isFinite(n)||Math.abs(n)<1e-100){bad=true;continue;}
                    if(rel.containsKey(e.to())){if(!close(rel.get(e.to()),n))bad=true;}
                    else{rel.put(e.to(),n);visited.add(e.to());q.add(e.to());}
                }
            }
            if(drive!=null)for(double r:rel.values())if(!Double.isFinite(drive*r)||Math.abs(drive*r)>limit)bad=true;
            if(bad&&drive!=null)conflicts.addAll(rel.keySet());
            for(var e:rel.entrySet())out.put(e.getKey(),bad||drive==null?0d:drive*e.getValue());
        }
        return new Result(Map.copyOf(out),Set.copyOf(conflicts));
    }
    private static boolean close(double a,double b){return Math.abs(a-b)<=1e-5*Math.max(1,Math.max(Math.abs(a),Math.abs(b)));}
    private KineticPreviewGraph(){}
}
