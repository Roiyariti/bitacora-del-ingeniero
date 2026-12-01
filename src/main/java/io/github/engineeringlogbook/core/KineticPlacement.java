package io.github.engineeringlogbook.core;

import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;

/** Geometry of ordinary Create shafts and gears. No Minecraft or rendering dependency. */
public final class KineticPlacement {
    public enum Axis { X,Y,Z }
    public enum Kind { SHAFT, SMALL, LARGE, OTHER }
    public record Part(Kind kind,Axis axis) { public boolean gear(){return kind==Kind.SMALL||kind==Kind.LARGE;} }
    public record Candidate(Cell cell,Axis axis,double ratio) {}
    public record Face(Axis axis,int sign) {
        public Face { if(sign!=1&&sign!=-1)throw new IllegalArgumentException("sign"); }
        public Cell step(Cell p){return offset(p,axis,sign);}
    }
    public static Cell offset(Cell p,Axis a,int n){return new Cell(p.x()+(a==Axis.X?n:0),p.y()+(a==Axis.Y?n:0),p.z()+(a==Axis.Z?n:0));}
    public static int delta(Cell a,Cell b,Axis axis){return switch(axis){case X->b.x()-a.x();case Y->b.y()-a.y();case Z->b.z()-a.z();};}
    public static Face face(Cell a,Cell b){if(a==null||b==null)return null;Face f=null;for(Axis axis:Axis.values()){int d=delta(a,b,axis);if(d==0)continue;if(Math.abs(d)!=1||f!=null)return null;f=new Face(axis,d);}return f;}
    /** Destination speed divided by source speed. Zero means no basic connection. */
    public static double ratio(Cell a,Part from,Cell b,Part to){
        if(from==null||to==null||from.axis==null||to.axis==null||from.kind==Kind.OTHER||to.kind==Kind.OTHER)return 0;
        int n=0;for(Axis axis:Axis.values()){int d=Math.abs(delta(a,b,axis));if(d>1)return 0;n+=d;}
        if(n==1&&from.axis==to.axis&&Math.abs(delta(a,b,from.axis))==1)return 1;
        if(!from.gear()||!to.gear())return 0;
        if(from.kind==Kind.SMALL&&to.kind==Kind.SMALL&&from.axis==to.axis&&n==1&&delta(a,b,from.axis)==0)return -1;
        if(from.kind!=to.kind&&from.axis==to.axis&&n==2&&delta(a,b,from.axis)==0)return from.kind==Kind.LARGE?-2:-.5;
        if(from.kind==Kind.LARGE&&to.kind==Kind.LARGE&&from.axis!=to.axis&&n==2){int u=delta(a,b,from.axis),v=delta(a,b,to.axis);if(u!=0&&v!=0)return u*v>0?1:-1;}
        return 0;
    }
    /** All legal geometries on the pointed side, ordered later by projected pointer distance. */
    public static List<Candidate> candidates(Cell anchor,Part from,Face face,Kind kind){
        if(anchor==null||from==null||from.axis==null||face==null||kind==Kind.OTHER)return List.of();
        ArrayList<Candidate> result=new ArrayList<>();
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
            Cell p=new Cell(anchor.x()+x,anchor.y()+y,anchor.z()+z);
            if(!p.valid()||delta(anchor,p,face.axis)!=face.sign)continue;
            for(Axis axis:Axis.values()) {double r=ratio(anchor,from,p,new Part(kind,axis));if(r!=0)result.add(new Candidate(p,axis,r));}
        }
        return List.copyOf(result);
    }
    /** Same axial-neighbour gear obstruction rule as Create's isValidCogwheelPosition. */
    public static boolean obstructs(Cell a,Part from,Cell b,Part to){
        if(from==null||to==null||!from.gear()||!to.gear()||from.axis==null||to.axis==null)return false;
        Face f=face(a,b);if(f==null)return false;
        return f.axis!=from.axis&&f.axis!=to.axis&&(from.kind==Kind.LARGE||to.kind==Kind.LARGE);
    }
    private KineticPlacement(){}
}
