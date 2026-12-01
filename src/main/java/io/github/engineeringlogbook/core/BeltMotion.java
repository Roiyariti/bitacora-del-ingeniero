package io.github.engineeringlogbook.core;
/** Loop a test object along an isolated belt, using the native signed speed in blocks/tick. */
public final class BeltMotion {
    public static double advance(double pos,double speed,double ticks,int length){
        if(length<2||!Double.isFinite(pos)||!Double.isFinite(speed)||!Double.isFinite(ticks))return .5;
        double span=length-1,offset=pos-.5+speed*Math.max(0,ticks);return .5+(offset%span+span)%span;
    }
    private BeltMotion(){}
}
