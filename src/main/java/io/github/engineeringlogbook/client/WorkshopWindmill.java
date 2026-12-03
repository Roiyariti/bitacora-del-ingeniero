package io.github.engineeringlogbook.client;
import java.util.*;
import io.github.engineeringlogbook.core.WindmillAssembly;
import io.github.engineeringlogbook.core.KineticPlacement;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
/** Uses Create's sail tag, but never assembles an actual server contraption. */
final class WorkshopWindmill {
 private static final TagKey<Block> SAILS=TagKey.create(Registries.BLOCK,ResourceLocation.fromNamespaceAndPath("create","windmill_sails"));
 static boolean bearing(BlockState s){return s!=null&&WorkshopMechanics.id(s).equals("create:windmill_bearing");}
 static boolean sail(BlockState s){return s!=null&&(s.is(SAILS)||WorkshopMechanics.id(s).equals("create:sail_frame")||WorkshopMechanics.id(s).startsWith("create:")&&WorkshopMechanics.id(s).endsWith("_sail")||WorkshopMechanics.id(s).startsWith("minecraft:")&&WorkshopMechanics.id(s).endsWith("_wool"));}
 static String panelFacing(BlockState s){return sail(s)?WorkshopMechanics.prop(s,"facing"):"";}
 static BlockState inheritPanel(BlockState brush,BlockState anchor){return WorkshopMechanics.with(brush,"facing",io.github.engineeringlogbook.core.SailPlacement.facing(panelFacing(anchor),WorkshopMechanics.prop(brush,"facing")));}
 static Axis axis(BlockState s){if(s==null)return null;return switch(WorkshopMechanics.prop(s,"facing")){case "east","west"->Axis.X;case "up","down"->Axis.Y;case "north","south"->Axis.Z;default->null;};}
 static int direction(BlockState s){return s!=null&&Set.of("west","down","north").contains(WorkshopMechanics.prop(s,"facing"))?-1:1;}
 static int minimum(){Object n=WorkshopMechanics.kineticConfig("minimumWindmillSails");return n instanceof Number v?Math.max(0,v.intValue()):8;}
 static int perRpm(){Object n=WorkshopMechanics.kineticConfig("windmillSailsPerRPM");return n instanceof Number v?Math.max(1,v.intValue()):8;}
 // Accept ordinary supports from any namespace, including slabs/stairs, without executing their entities.
 static boolean hub(BlockState s){
  if(s==null||s.isAir()||bearing(s)||s.hasBlockEntity()||!s.getFluidState().isEmpty())return false;
  if(sail(s))return true;
  try{return !s.getCollisionShape(EmptyBlockGetter.INSTANCE,BlockPos.ZERO).isEmpty();}catch(RuntimeException|LinkageError ex){return false;}
 }
 static boolean member(BlockState s){return sail(s)||hub(s);}
 static Cell hubForBearing(Map<Cell,BlockState> cells,Cell bearing){BlockState state=cells.get(bearing);Axis a=axis(state);return a==null?null:KineticPlacement.offset(bearing,a,direction(state));}
 static Cell bearingForHub(Map<Cell,BlockState> cells,Cell hub){
  Cell owner=null;for(Axis a:Axis.values())for(int sign:new int[]{-1,1}){
   Cell candidate=KineticPlacement.offset(hub,a,sign);BlockState state=cells.get(candidate);
   if(bearing(state)&&axis(state)==a&&Objects.equals(KineticPlacement.offset(candidate,a,direction(state)),hub)){if(owner!=null)return null;owner=candidate;}
  }
  return owner;
 }
 static Cell bearingForMember(Map<Cell,BlockState> cells,Cell cell){
  BlockState state=cells.get(cell);if(bearing(state))return cell;
  if(!member(state))return null;
  Cell owner=null;for(var e:scan(cells).entrySet())if(e.getValue().members().contains(cell)){if(owner!=null)return null;owner=e.getKey();}return owner;
 }
 static String assemblyGuide(){return "Molino: 1) coloca el soporte, 2) bloque de unión delante, 3) velas alrededor del bloque, 4) Ctrl+E sobre el soporte o una vela para ensamblar.";}
 static Map<Cell,WindmillAssembly.Rotor> scan(Map<Cell,BlockState> cells){Set<Cell> structure=new HashSet<>(),sails=new HashSet<>();Map<Cell,WindmillAssembly.Rotor> rotors=new LinkedHashMap<>();cells.forEach((p,s)->{if(hub(s))structure.add(p);if(sail(s))sails.add(p);});int min=minimum();cells.forEach((p,s)->{if(bearing(s)&&axis(s)!=null)rotors.put(p,WindmillAssembly.scanConnected(p,axis(s),direction(s),structure,sails,min));});return WindmillAssembly.rejectShared(rotors);}
 static String facing(Axis a,int direction){return switch(a){case X->direction>0?"east":"west";case Y->direction>0?"up":"down";case Z->direction>0?"south":"north";};}
 private WorkshopWindmill(){}
}
