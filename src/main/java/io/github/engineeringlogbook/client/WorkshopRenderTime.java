package io.github.engineeringlogbook.client;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;
import io.github.engineeringlogbook.core.WorkshopClock;
/** Thread-local, strictly scoped to the workshop's virtual level; never mutates Ponder or live clocks. */
public final class WorkshopRenderTime {
    private record Frame(Level level,WorkshopClock clock,io.github.engineeringlogbook.core.KineticPhase phase,java.util.Map<io.github.engineeringlogbook.core.WorkshopDesign.Cell,Double> speeds){}
    private static final ThreadLocal<Frame> CURRENT=new ThreadLocal<>();
    public interface Scope extends AutoCloseable { @Override void close(); }
    public static Scope enter(Level level,WorkshopClock clock,io.github.engineeringlogbook.core.KineticPhase phase,java.util.Map<io.github.engineeringlogbook.core.WorkshopDesign.Cell,Double> speeds){Frame old=CURRENT.get();if(level!=null)CURRENT.set(new Frame(level,clock,phase,speeds));else CURRENT.remove();return ()->{if(old==null)CURRENT.remove();else CURRENT.set(old);};}
    public static boolean active(LevelAccessor level){Frame f=CURRENT.get();return f!=null&&f.level()==level;}
    public static boolean active(){return CURRENT.get()!=null;}
    public static double rpm(net.minecraft.core.BlockPos p){return CURRENT.get().speeds().getOrDefault(new io.github.engineeringlogbook.core.WorkshopDesign.Cell(p.getX(),p.getY(),p.getZ()),0d);}
    public static double angle(net.minecraft.core.BlockPos p){return CURRENT.get().phase().degrees(new io.github.engineeringlogbook.core.WorkshopDesign.Cell(p.getX(),p.getY(),p.getZ()));}
    public static float time(){return CURRENT.get().clock().renderTime();}
    public static int ticks(){return CURRENT.get().clock().ticks();}
    public static float partial(){return CURRENT.get().clock().partial();}
    private WorkshopRenderTime(){}
}
