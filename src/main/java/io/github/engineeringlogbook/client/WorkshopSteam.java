package io.github.engineeringlogbook.client;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPlacement.*;
import io.github.engineeringlogbook.core.SteamLayout;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
/** Converts a real shaft to its native powered variant only in the preview. */
final class WorkshopSteam {
 static boolean engine(BlockState s){return s!=null&&WorkshopMechanics.id(s).equals("create:steam_engine");}
 static boolean shaft(BlockState s){return s!=null&&Set.of("create:shaft","create:powered_shaft").contains(WorkshopMechanics.id(s));}
 static Face facing(BlockState s){String f=WorkshopMechanics.prop(s,"face");Direction d=f.equals("floor")?Direction.UP:f.equals("ceiling")?Direction.DOWN:Direction.byName(WorkshopMechanics.prop(s,"facing"));return d==null?null:new Face(Axis.valueOf(d.getAxis().name()),d.getAxisDirection()==Direction.AxisDirection.POSITIVE?1:-1);}
 static Cell target(Cell p,BlockState s){Face f=facing(s);return f==null?null:SteamLayout.target(p,f);}
 static Map<Cell,Cell> links(Map<Cell,BlockState> cells){Map<Cell,Cell> result=new LinkedHashMap<>();Set<Cell> ambiguous=new HashSet<>();
  cells.forEach((p,s)->{if(!engine(s))return;Face f=facing(s);if(f==null)return;Cell q=SteamLayout.target(p,f);BlockState t=cells.get(q);if(!shaft(t)||!SteamLayout.accepts(p,f,q,WorkshopPlacement.axis(t)))return;if(result.putIfAbsent(q,p)!=null)ambiguous.add(q);});ambiguous.forEach(result::remove);return result;
 }
 static void normalize(Map<Cell,BlockState> cells){var linked=links(cells);for(Cell p:linked.keySet()){BlockState old=cells.get(p);var block=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create","powered_shaft"));if(block.defaultBlockState().isAir())continue;var next=WorkshopMechanics.with(block.defaultBlockState(),"axis",WorkshopMechanics.prop(old,"axis"));next=WorkshopMechanics.with(next,"waterlogged",WorkshopMechanics.prop(old,"waterlogged"));cells.put(p,next);}}
 static void configure(BlockEntity shaft,Cell engine,BlockState state,int drive)throws ReflectiveOperationException{Class<?> type=shaft.getClass();type.getField("enginePos").set(shaft,WorkshopMechanics.pos(engine));type.getField("engineEfficiency").setFloat(shaft,1f);type.getField("movementDirection").setInt(shaft,Integer.signum(drive));type.getField("capacityKey").set(shaft,state.getBlock());}
 private WorkshopSteam(){}
}
