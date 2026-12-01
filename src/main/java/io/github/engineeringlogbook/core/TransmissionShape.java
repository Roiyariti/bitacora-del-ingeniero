package io.github.engineeringlogbook.core;

import java.util.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import static io.github.engineeringlogbook.core.KineticPlacement.offset;

/** Deterministic local topology for Create's straight encased-chain runs. */
public final class TransmissionShape {
    public record Chain(Axis shaft, Axis track, String part) {
        public Chain { Objects.requireNonNull(shaft); Objects.requireNonNull(track); if(shaft==track)throw new IllegalArgumentException("parallel track"); }
        public boolean linked(){return !part.equals("none");}
    }
    public static Axis track(Axis shaft,boolean first){return first?(shaft==Axis.X?Axis.Y:Axis.X):(shaft==Axis.Z?Axis.Y:Axis.Z);}
    public static boolean first(Axis shaft,Axis track){return track(shaft,true)==track;}
    public static boolean accepts(Chain c,Axis track){return c!=null&&c.shaft()!=track&&(!c.linked()||c.track()==track);}
    public static String part(boolean negative,boolean positive,String single){return negative?(positive?"middle":"end"):(positive?"start":single);}
    private record Pair(Cell a,Cell b,Axis axis,int priority){}
    public static Map<Cell,Chain> normalize(Map<Cell,Chain> input){
        List<Pair> edges=new ArrayList<>();
        for(var e:input.entrySet())for(Axis axis:Axis.values()){
            Cell b=offset(e.getKey(),axis,1);Chain x=e.getValue(),y=input.get(b);
            if(y==null||x.shaft()==axis||y.shaft()==axis)continue;
            // Preserve existing runs first; prefer the explicitly selected track for singles.
            int priority=(x.linked()&&x.track()==axis?8:0)+(y.linked()&&y.track()==axis?8:0)+(x.track()==axis?1:0)+(y.track()==axis?1:0);
            edges.add(new Pair(e.getKey(),b,axis,priority));
        }
        edges.sort(Comparator.comparingInt(Pair::priority).reversed().thenComparingInt(p->p.a().x()).thenComparingInt(p->p.a().y()).thenComparingInt(p->p.a().z()).thenComparing(Pair::axis));
        Map<Cell,Axis> tracks=new HashMap<>();Set<Cell> positive=new HashSet<>(),negative=new HashSet<>();
        for(Pair e:edges){if(tracks.getOrDefault(e.a(),e.axis())!=e.axis()||tracks.getOrDefault(e.b(),e.axis())!=e.axis())continue;
            tracks.put(e.a(),e.axis());tracks.put(e.b(),e.axis());positive.add(e.a());negative.add(e.b());}
        Map<Cell,Chain> result=new LinkedHashMap<>();input.forEach((p,c)->result.put(p,new Chain(c.shaft(),tracks.getOrDefault(p,c.track()),part(negative.contains(p),positive.contains(p),"none"))));return result;
    }
    public static boolean connected(Chain a,Chain b,Axis axis,int sign){
        if(a==null||b==null||a.track()!=axis||b.track()!=axis)return false;
        return (a.part().equals("middle")||a.part().equals(sign>0?"start":"end"))&&(b.part().equals("middle")||b.part().equals(sign>0?"end":"start"));
    }
    /** Create gearbox reverses opposite ports and perpendicular ports of equal sign. */
    public static int gearboxPort(Axis excluded,Axis port,int sign){if(excluded==null||port==excluded)return 0;Axis first=excluded==Axis.X?Axis.Y:Axis.X;return port==first?sign:-sign;}
    public static double chainModifier(int signal){return signal<=0?1:1+(Math.min(15,signal)+1)/16d;}
    public static String conveyorIssue(Cell a,Cell b,int maxLength){if(a.equals(b))return "Selecciona dos transportadores diferentes";double horizontal=Math.hypot(b.x()-a.x(),b.z()-a.z()),vertical=Math.abs(b.y()-a.y());double distance=Math.hypot(horizontal,vertical);if(distance>=maxLength)return "Cadena demasiado larga";if(distance<2.5)return "Transportadores demasiado cerca";if(horizontal<=1.5||vertical>horizontal-1.5)return "Pendiente de cadena no admitida";return "";}
    private TransmissionShape(){}
}
