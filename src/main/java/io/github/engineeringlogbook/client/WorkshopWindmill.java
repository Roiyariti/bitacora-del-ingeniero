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
 static Axis axis(BlockState s){if(s==null)return null;return switch(WorkshopMechanics.prop(s,"facing")){case "east","west"->Axis.X;case "up","down"->Axis.Y;case "north","south"->Axis.Z;default->null;};}
 static int direction(BlockState s){return s!=null&&Set.of("west","down","north").contains(WorkshopMechanics.prop(s,"facing"))?-1:1;}
 static int minimum(){Object n=WorkshopMechanics.kineticConfig("minimumWindmillSails");return n instanceof Number v?Math.max(0,v.intValue()):8;}
 static int perRpm(){Object n=WorkshopMechanics.kineticConfig("windmillSailsPerRPM");return n instanceof Number v?Math.max(1,v.intValue()):8;}
 static boolean hub(BlockState s){return s!=null&&!s.isAir()&&!sail(s)&&!s.hasBlockEntity()&&s.getFluidState().isEmpty()&&(WorkshopMechanics.id(s).startsWith("minecraft:")||Set.of("create:andesite_casing","create:brass_casing","create:copper_casing").contains(WorkshopMechanics.id(s)))&&s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE,BlockPos.ZERO);}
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
  if(hub(state))return bearingForHub(cells,cell);
  if(sail(state)){
   var rotors=scan(cells);Cell owner=null;for(var e:rotors.entrySet())if(e.getValue().members().contains(cell)){if(owner!=null)return null;owner=e.getKey();}return owner;
  }
  return null;
 }
 static String assemblyGuide(){return "Molino: 1) coloca el soporte, 2) bloque de unión delante, 3) velas alrededor del bloque, 4) Ctrl+E sobre el soporte o una vela para ensamblar.";}
 static Map<Cell,WindmillAssembly.Rotor> scan(Map<Cell,BlockState> cells){Set<Cell> hubs=new HashSet<>();Map<Cell,Axis> sails=new HashMap<>();Map<Cell,WindmillAssembly.Rotor> rotors=new LinkedHashMap<>();cells.forEach((p,s)->{if(sail(s))sails.put(p,axis(s));});int min=minimum();cells.forEach((p,s)->{if(bearing(s)&&axis(s)!=null){Cell q=io.github.engineeringlogbook.core.KineticPlacement.offset(p,axis(s),direction(s));if(hub(cells.get(q)))hubs.add(q);rotors.put(p,WindmillAssembly.scan(p,axis(s),direction(s),hubs,sails,min));}});return WindmillAssembly.rejectShared(rotors);}
 static String facing(Axis a,int direction){return switch(a){case X->direction>0?"east":"west";case Y->direction>0?"up":"down";case Z->direction>0?"south":"north";};}
 private WorkshopWindmill(){}
}
