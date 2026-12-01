package io.github.engineeringlogbook.core;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
/** Conservative orthographic viewport rejection; caller chooses a safe model radius. */
public final class WorkshopVisibility {
 public static boolean intersects(WorkshopCamera c,Cell p,double radius,double left,double top,double right,double bottom){
  if(!Double.isFinite(radius)||radius<0)return true;
  var v=c.project(p.x()+.5,p.y()+.5,p.z()+.5);double pad=radius*Math.abs(c.scale())+2;
  return v.x()+pad>=left&&v.x()-pad<=right&&v.y()+pad>=top&&v.y()-pad<=bottom;
 }
 private WorkshopVisibility(){}
}
