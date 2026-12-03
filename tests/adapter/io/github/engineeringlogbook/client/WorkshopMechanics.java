package io.github.engineeringlogbook.client;
import java.util.*;
import net.minecraft.world.level.block.state.BlockState;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
final class WorkshopMechanics {
 record Belt(List<Cell> cells){}
 static String id(BlockState s){return s==null?"":s.id();}
 static String prop(BlockState s,String k){return s==null?"":s.props().getOrDefault(k,"");}
 static BlockState with(BlockState s,String k,String v){var m=new HashMap<>(s.props());m.put(k,v);return new BlockState(s.id(),m);}
 static boolean powered(Map<Cell,BlockState> m,Cell p){return false;}
 static List<Belt> belts(Map<Cell,BlockState> m){var a=m.keySet().stream().filter(p->id(m.get(p)).equals("create:belt")).sorted(Comparator.comparingInt(Cell::x)).toList();return a.size()<2?List.of():List.of(new Belt(a));}
}
