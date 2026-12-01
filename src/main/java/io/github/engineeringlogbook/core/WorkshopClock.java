package io.github.engineeringlogbook.core;
/** Monotonic local clock; no dependency on the world's paused or frozen tick counter. */
public final class WorkshopClock {
    private static final double TICK_NANOS=50_000_000d;
    private long last;
    private double elapsed;
    public WorkshopClock(long now){last=now;}
    public double update(long now){long delta=now-last;last=now;if(delta>0)elapsed+=Math.min(5,delta/TICK_NANOS);return elapsed;}
    public double time(){return elapsed;}
    public float renderTime(){return (float)(elapsed%1728000d);}
    public int ticks(){return (int)(elapsed%1728000d);}
    public float partial(){return (float)(elapsed-Math.floor(elapsed));}
}
