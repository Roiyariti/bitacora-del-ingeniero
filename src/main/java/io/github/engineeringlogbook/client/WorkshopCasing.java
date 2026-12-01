package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.CasingRules;
import io.github.engineeringlogbook.core.KineticPlacement;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Map;
final class WorkshopCasing {
 static boolean casing(BlockState s){return s!=null&&CasingRules.casing(WorkshopMechanics.id(s));}
 static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));}
 static BlockState wrap(BlockState brush,BlockState old,Cell p,Map<Cell,BlockState> cells,LevelReader level){
  if(!casing(brush)||old==null)return null;String target=CasingRules.encase(WorkshopMechanics.id(brush),WorkshopMechanics.id(old));if(target==null)return null;
  Block b=block(target);if(b.defaultBlockState().isAir())return null;
  BlockState s=WorkshopMechanics.with(b.defaultBlockState(),"axis",WorkshopMechanics.prop(old,"axis"));s=WorkshopMechanics.with(s,"waterlogged",WorkshopMechanics.prop(old,"waterlogged"));
  var axis=WorkshopPlacement.axis(old);if(axis!=null)for(int sign:new int[]{-1,1}){Cell q=KineticPlacement.offset(p,axis,sign);BlockState neighbor=cells.get(q);boolean open=neighbor!=null&&WorkshopPlacement.port(level,q,neighbor,new KineticPlacement.Face(axis,-sign));s=WorkshopMechanics.with(s,sign>0?"top_shaft":"bottom_shaft",Boolean.toString(open));}
  return s;
 }
 static boolean sameMechanism(BlockState a,BlockState b){return a!=null&&b!=null&&CasingRules.equivalent(WorkshopMechanics.id(a),WorkshopMechanics.id(b))&&WorkshopMechanics.prop(a,"axis").equals(WorkshopMechanics.prop(b,"axis"));}
 static void count(BlockState s,Map<Block,Integer> counts){var parts=CasingRules.parts(WorkshopMechanics.id(s));if(parts==null){counts.merge(s.getBlock(),1,Integer::sum);return;}counts.merge(block(parts.casing()),1,Integer::sum);counts.merge(block(parts.mechanism()),1,Integer::sum);}
 private WorkshopCasing(){}
}
