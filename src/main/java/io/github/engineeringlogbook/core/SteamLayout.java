package io.github.engineeringlogbook.core;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.KineticPlacement.Face;
/** A virtual full-efficiency engine drives a perpendicular shaft two blocks ahead. */
public final class SteamLayout {
 public static Cell target(Cell engine,Face facing){return KineticPlacement.offset(engine,facing.axis(),2*facing.sign());}
 public static boolean accepts(Cell engine,Face facing,Cell shaft,Axis shaftAxis){return shaftAxis!=null&&shaftAxis!=facing.axis()&&shaft.valid()&&target(engine,facing).equals(shaft);}
 private SteamLayout(){}
}
