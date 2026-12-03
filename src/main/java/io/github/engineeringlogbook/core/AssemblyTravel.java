package io.github.engineeringlogbook.core;
/** Single workpiece travel between physical station positions. Repeated passes use a virtual return. */
public final class AssemblyTravel {
 private double position;private int stage,cycle;private boolean initialized;
 public boolean active(){return initialized;}
 public double position(){return position;}
 public boolean arrive(int nextStage,int nextCycle,double signedSpeed){if(!initialized){initialized=true;position=.5;stage=nextStage;cycle=nextCycle;}if(nextStage!=stage||nextCycle!=cycle){if(nextCycle!=cycle||nextStage<stage)position=.5;stage=nextStage;cycle=nextCycle;}double target=1.5+2*nextStage;if(signedSpeed<=0||!Double.isFinite(signedSpeed))return false;position=Math.min(target,position+signedSpeed);return position>=target-1e-8;}
 public boolean exit(int stations,double signedSpeed){if(!initialized||stations<1||!Double.isFinite(signedSpeed)||signedSpeed<=0)return false;double target=2*stations+.5;position=Math.min(target,position+signedSpeed);return position>=target-1e-8;}
 public void reset(){initialized=false;position=.5;stage=cycle=0;}
}
