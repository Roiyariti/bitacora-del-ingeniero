package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
/** Geometry shared by the workshop adapter and headless regression tests. Facing points away from storage. */
public final class FunnelPorts {
 private FunnelPorts(){}
 public record Candidate(Cell funnel,Cell attached,String facing,boolean onBelt){}
 public static List<Candidate> candidates(Cell belt){List<Candidate> out=new ArrayList<>();String[] faces={"east","west","south","north"};int[][] dirs={{1,0},{-1,0},{0,1},{0,-1}};for(int i=0;i<4;i++){int x=dirs[i][0],z=dirs[i][1];Cell above=new Cell(belt.x(),belt.y()+1,belt.z());out.add(new Candidate(above,new Cell(above.x()-x,above.y(),above.z()-z),faces[i],true));Cell f=new Cell(belt.x()-x,belt.y(),belt.z()-z);out.add(new Candidate(f,new Cell(f.x()-x,f.y(),f.z()-z),faces[i],false));}return out;}
 public static List<Candidate> allCandidates(Cell belt){var out=new ArrayList<>(candidates(belt));out.add(new Candidate(new Cell(belt.x(),belt.y()+1,belt.z()),new Cell(belt.x(),belt.y()+2,belt.z()),"down",true));return out;}
 public static boolean allows(String extracting,String shape,boolean source){if(!extracting.isEmpty())return source==extracting.equals("true");return source?shape.equals("pushing"):shape.equals("pulling");}
 public static String reversedShape(String shape){return shape.equals("pushing")?"pulling":"pushing";}
}
