package io.github.engineeringlogbook.client;

import java.util.*;
import io.github.engineeringlogbook.core.TransmissionShape;
import io.github.engineeringlogbook.core.TransmissionShape.Chain;
import io.github.engineeringlogbook.core.KineticPlacement;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.world.level.block.state.BlockState;

/** Derived block states, shared by preview, connections and schematic export. */
final class WorkshopTopology {
    static Axis axis(String s){try{return Axis.valueOf(s.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException e){return null;}}
    static String name(Axis a){return a.name().toLowerCase(Locale.ROOT);}
    static boolean chain(BlockState s){return s!=null&&Set.of("create:encased_chain_drive","create:adjustable_chain_gearshift").contains(WorkshopMechanics.id(s));}
    static Chain chainState(BlockState s){if(!chain(s))return null;Axis shaft=axis(WorkshopMechanics.prop(s,"axis"));if(shaft==null)return null;return new Chain(shaft,TransmissionShape.track(shaft,WorkshopMechanics.prop(s,"axis_along_first").equals("true")),WorkshopMechanics.prop(s,"part"));}
    static BlockState apply(BlockState s,Chain c){return WorkshopMechanics.with(WorkshopMechanics.with(s,"axis_along_first",Boolean.toString(TransmissionShape.first(c.shaft(),c.track()))),"part",c.part());}
    static boolean gantry(BlockState s){return s!=null&&WorkshopMechanics.id(s).equals("create:gantry_shaft");}
    static Axis facingAxis(String s){return switch(s){case "east","west"->Axis.X;case "up","down"->Axis.Y;case "north","south"->Axis.Z;default->null;};}
    static int facingSign(String s){return Set.of("east","up","south").contains(s)?1:-1;}
    static Map<Cell,BlockState> normalize(Map<Cell,BlockState> cells){
        Map<Cell,BlockState> result=new LinkedHashMap<>(cells);Map<Cell,Chain> chain=new LinkedHashMap<>();
        cells.forEach((p,s)->{Chain c=chainState(s);if(c!=null)chain.put(p,c);});
        TransmissionShape.normalize(chain).forEach((p,c)->result.put(p,apply(cells.get(p),c)));
        cells.forEach((p,s)->{if(!gantry(s))return;String facing=WorkshopMechanics.prop(s,"facing");Axis a=facingAxis(facing);if(a==null)return;int sign=facingSign(facing);BlockState prev=cells.get(KineticPlacement.offset(p,a,-sign)),next=cells.get(KineticPlacement.offset(p,a,sign));boolean n=gantry(prev)&&facing.equals(WorkshopMechanics.prop(prev,"facing")),v=gantry(next)&&facing.equals(WorkshopMechanics.prop(next,"facing"));result.put(p,WorkshopMechanics.with(s,"part",TransmissionShape.part(n,v,"single")));});
        cells.forEach((p,s)->{if(WorkshopMechanics.sourceKind(s)!=io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER)return;Axis a=axis(WorkshopMechanics.prop(s,"axis"));if(a==null)return;BlockState prev=cells.get(KineticPlacement.offset(p,a,-1));boolean extension=prev!=null&&WorkshopMechanics.sourceKind(prev)==io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER&&axis(WorkshopMechanics.prop(prev,"axis"))==a;result.put(p,WorkshopMechanics.with(s,"extension",Boolean.toString(extension)));});
        return result;
    }
    static BlockState candidate(Map<Cell,BlockState> cells,Cell p,BlockState s){Map<Cell,BlockState> copy=new LinkedHashMap<>(cells);copy.put(p,s);return normalize(copy).get(p);}
    private WorkshopTopology(){}
}
