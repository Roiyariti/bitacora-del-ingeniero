package io.github.engineeringlogbook.client;
import java.util.List;
public class ProcessVisualTest {
 public static void main(String[] args){
  if(!ProcessVisual.equipment("Mezclador + cuenco").equals(List.of("create:mechanical_mixer","create:basin")))throw new AssertionError("Mixer layout");
  if(ProcessVisual.equipment("Trituradoras").size()!=2)throw new AssertionError("Two wheels");
  if(!ProcessVisual.equipment("Surtidor").contains("create:spout"))throw new AssertionError("Spout");
  if(ProcessVisual.color("Ventilador: lavado")==ProcessVisual.color("Horno"))throw new AssertionError("Fluid/heat colors");
  if(!ProcessVisual.equipment("Unknown").isEmpty())throw new AssertionError("Unknown fallback");
  System.out.println("5 visual mapping tests passed");
 }
}
