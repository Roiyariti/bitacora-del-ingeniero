package io.github.engineeringlogbook.core;

import java.util.*;
import io.github.engineeringlogbook.core.KineticPlacement.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;

/** A belt's internal transmission is separate from axial connections between belt pulleys. */
public final class BeltNetwork {
    public record Segment(Cell controller, Axis shaft, boolean pulley) {}
    public static Axis shaft(String facing,String slope) {
        if("sideways".equals(slope))return Axis.Y;
        return switch(facing){case "north","south"->Axis.X;case "east","west"->Axis.Z;default->null;};
    }
    public static boolean axial(Cell a,Segment x,Cell b,Segment y) {
        if(x==null||y==null||x.controller().equals(y.controller())||!x.pulley()||!y.pulley())return false;
        var face=KineticPlacement.face(a,b);
        return face!=null&&x.shaft()!=null&&x.shaft()==y.shaft()&&face.axis()==x.shaft();
    }
    public static boolean port(Segment segment,KineticPlacement.Face face){return segment!=null&&segment.pulley()&&face!=null&&segment.shaft()==face.axis();}
    private BeltNetwork(){}
}
