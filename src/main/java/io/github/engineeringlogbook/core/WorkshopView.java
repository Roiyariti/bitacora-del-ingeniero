package io.github.engineeringlogbook.core;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public final class WorkshopView {
 public enum Layers { ALL, BELOW, SINGLE; public Layers next(){return values()[(ordinal()+1)%values().length];} public boolean contains(Cell p,int y){return this==ALL||this==BELOW&&p.y()<=y||this==SINGLE&&p.y()==y;} }
 public record Extent(int x,int y,int z,int blocks){}
 public static Extent extent(Set<Cell> cells){if(cells.isEmpty())return new Extent(0,0,0,0);int ax=32,ay=32,az=32,bx=0,by=0,bz=0;for(Cell p:cells){ax=Math.min(ax,p.x());ay=Math.min(ay,p.y());az=Math.min(az,p.z());bx=Math.max(bx,p.x());by=Math.max(by,p.y());bz=Math.max(bz,p.z());}return new Extent(bx-ax+1,by-ay+1,bz-az+1,cells.size());}
 private WorkshopView(){}
}
