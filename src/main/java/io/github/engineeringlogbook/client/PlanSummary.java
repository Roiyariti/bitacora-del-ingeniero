package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.core.Planner;
import java.util.*;

/** Full-plan requirements, independent of hidden graph branches. Equipment is illustrative. */
record PlanSummary(List<Planner.Node> processes, Map<String,Long> equipment, Map<String,Long> materials, Map<String,Long> surplus) {
    static PlanSummary of(Planner.Result result) {return of(result,Map.of());}
    static PlanSummary of(Planner.Result result,Map<String,io.github.engineeringlogbook.core.AssemblyPlan> assemblies) {
        List<Planner.Node> processes=new ArrayList<>();
        Map<String,Long> equipment=new TreeMap<>(),surplus=new TreeMap<>();
        for(var n:result.nodes().values()) {
            if(n.method==null)continue;
            processes.add(n);
            // Manual work still needs one shared workstation, not one per operation.
            var assembly=assemblies.get(n.method.id());
            int crafters=io.github.engineeringlogbook.core.MechanicalPlanning.crafters(n.method);
            List<String> equipmentKeys=assembly==null?(crafters>0?Collections.nCopies(crafters,"create:mechanical_crafter"):ProcessVisual.equipment(n.method.machine())):assembly.steps().stream().map(io.github.engineeringlogbook.core.AssemblyPlan.Step::machine).toList();
            for(String k:equipmentKeys) {
                if(n.machines==0)equipment.putIfAbsent(k,1L);
                else equipment.merge(k,n.machines,Long::sum);
            }
            if(assembly!=null){equipment.merge("create:belt_connector",n.machines,Long::sum);equipment.merge("create:shaft",2*n.machines,Long::sum);}
            if(n.surplus>0)surplus.merge(n.material,n.surplus,Long::sum);
        }
        processes.sort(Comparator.comparingInt((Planner.Node n)->n.depth).reversed().thenComparing(n->n.material));
        return new PlanSummary(List.copyOf(processes),Collections.unmodifiableMap(equipment),Collections.unmodifiableMap(new TreeMap<>(result.bases())),Collections.unmodifiableMap(surplus));
    }
    static final int GAP=4;
    static int rowHeight(int height){return height>=270?20:height>=220?14:11;}
    static int bottom(int height,int original,boolean sheet,boolean tools){
        int rows=sheet||!tools?1:2;
        int footerTop=height-25-(rows-1)*17;
        return Math.min(original,footerTop-2*rowHeight(height)-GAP-4);
    }
}
