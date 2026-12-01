package io.github.engineeringlogbook.core;

import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;

/** Geometry shared by the guided preview and the atomic rotor edits. */
public final class WindmillGuide {
    private WindmillGuide() {}
    public static List<Cell> neighbors(Cell p, Axis axis) {
        List<Cell> out=new ArrayList<>(4);
        for(Axis a:Axis.values()) if(a!=axis) for(int d:new int[]{-1,1}) {
            Cell q=KineticPlacement.offset(p,a,d); if(q.valid())out.add(q);
        }
        return List.copyOf(out);
    }
    /** Includes misoriented panels for explicit repair, but never off-plane cells. */
    public static Set<Cell> reachable(Cell hub, Axis axis, Set<Cell> panels) {
        if(!hub.valid())return Set.of();
        Set<Cell> seen=new LinkedHashSet<>(); ArrayDeque<Cell> queue=new ArrayDeque<>();
        queue.add(hub);seen.add(hub);
        while(!queue.isEmpty()) for(Cell q:neighbors(queue.remove(),axis))if(panels.contains(q)&&seen.add(q))queue.add(q);
        seen.remove(hub);return Collections.unmodifiableSet(seen);
    }
    public static Set<Cell> frontier(WindmillAssembly.Rotor rotor, Set<Cell> occupied) {
        Set<Cell> out=new LinkedHashSet<>();
        for(Cell p:rotor.members())for(Cell q:neighbors(p,rotor.axis()))if(!occupied.contains(q))out.add(q);
        return Collections.unmodifiableSet(out);
    }
    /** Symmetrical four-arm starter. Whole plan is rejected if it hits a boundary. */
    public static List<Cell> cross(Cell hub,Axis axis,int minimum) {
        if(!hub.valid()||minimum<1||minimum>128)throw new IllegalArgumentException("Cantidad de velas fuera del asistente (1–128)");
        int arm=Math.max(2,(minimum+3)/4);List<Cell> out=new ArrayList<>();
        for(int n=1;n<=arm;n++)for(Axis a:Axis.values())if(a!=axis)for(int d:new int[]{-1,1}){
            Cell q=KineticPlacement.offset(hub,a,d*n);if(!q.valid())throw new IllegalArgumentException("No hay espacio para la plantilla; mueve el molino");out.add(q);
        }
        return List.copyOf(out);
    }
    /** Pick a nearby slot on the actual rotor plane; no placement from far-away clicks. */
    public static Cell nearest(Set<Cell> frontier, WorkshopCamera camera,double x,double y) {
        Cell best=null;double max=Math.max(3,camera.scale()*.72),dist=max;
        for(Cell p:frontier){var v=camera.project(p.x()+.5,p.y()+.5,p.z()+.5);double d=Math.hypot(v.x()-x,v.y()-y);if(d<dist){best=p;dist=d;}}
        return best;
    }
    /** Fail closed on a panel belonging to another rotor, including incomplete rotors. */
    public static boolean shared(Cell bearing,Collection<Cell> proposed,Map<Cell,WindmillAssembly.Rotor> rotors) {
        Set<Cell> positions=new HashSet<>(proposed);
        return rotors.entrySet().stream().anyMatch(e->!e.getKey().equals(bearing)&&e.getValue().members().stream().anyMatch(positions::contains));
    }
    public record RotorHit(Cell cell,double depth) {}
    /** Ray pick in the actual displayed rotor, inverse of its render rotation. */
    public static RotorHit pickRotated(WorkshopCamera camera,double x,double y,Cell bearing,Axis axis,double angle,Collection<Cell> members) {
        double[] pivot={bearing.x()+.5,bearing.y()+.5,bearing.z()+.5};
        double[] a=unrotate(camera.unproject(x,y,0),pivot,axis,angle), b=unrotate(camera.unproject(x,y,1),pivot,axis,angle);
        RotorHit best=null;
        for(Cell p:members){int[] low={p.x(),p.y(),p.z()};double near=Double.NEGATIVE_INFINITY,far=Double.POSITIVE_INFINITY;boolean miss=false;
            for(int i=0;i<3;i++){double d=b[i]-a[i];if(Math.abs(d)<1e-9){if(a[i]<low[i]||a[i]>low[i]+1){miss=true;break;}continue;}
                double v=(low[i]-a[i])/d,w=(low[i]+1-a[i])/d;near=Math.max(near,Math.min(v,w));far=Math.min(far,Math.max(v,w));if(near>far){miss=true;break;}}
            if(!miss&&Double.isFinite(far)&&(best==null||far>best.depth()))best=new RotorHit(p,far);
        }return best;
    }
    private static double[] unrotate(WorkshopCamera.V v,double[] pivot,Axis axis,double angle){
        double[] a={v.x()-pivot[0],v.y()-pivot[1],v.z()-pivot[2]};int u=(axis.ordinal()+1)%3,w=(axis.ordinal()+2)%3;double c=Math.cos(Math.toRadians(angle)),s=Math.sin(Math.toRadians(angle));double f=a[u];a[u]=c*f+s*a[w];a[w]=-s*f+c*a[w];for(int i=0;i<3;i++)a[i]+=pivot[i];return a;
    }

}
