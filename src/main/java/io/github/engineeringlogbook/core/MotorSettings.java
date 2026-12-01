package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
public final class MotorSettings {
 private final Map<Cell,Integer> speeds=new HashMap<>();
 public int get(Cell p,int fallback){return speeds.getOrDefault(p,fallback);}
 public void set(Cell p,int rpm){if(!p.valid()||rpm < -256||rpm>256)throw new IllegalArgumentException("RPM inválida");speeds.put(p,rpm);}
 public void initialize(Cell p,int fallback){if(!speeds.containsKey(p))set(p,fallback);}
 public void retain(Set<Cell> cells){speeds.keySet().retainAll(cells);}
 public Map<Cell,Integer> snapshot(){return Map.copyOf(speeds);}
 public void replace(Map<Cell,Integer> next){speeds.clear();next.forEach(this::set);}
 public void clear(){speeds.clear();}
 public static int cycle(int rpm){int[] values={0,16,32,64,128,256,-16,-32,-64,-128,-256};for(int i=0;i<values.length;i++)if(values[i]==rpm)return values[(i+1)%values.length];return 32;}
}
