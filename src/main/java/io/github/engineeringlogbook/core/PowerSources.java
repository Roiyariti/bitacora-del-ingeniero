package io.github.engineeringlogbook.core;
import java.util.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
/** Laboratory-only energy profiles. No fluid ticks or real-world side effects. */
public final class PowerSources {
 public enum Kind { MOTOR, WATER, LARGE_WATER, CRANK, WINDMILL, STEAM, CUSTOM, OTHER }
 public static int initial(Kind k,int motorDefault){return switch(k){case MOTOR->motorDefault;case WATER->8;case LARGE_WATER->4;case WINDMILL->0;case STEAM->48;default->0;};}
 public static int toggle(Kind k,int setting,int nativeCrank){return setting!=0?0:(k==Kind.CRANK?Math.max(1,nativeCrank):k==Kind.CUSTOM?32:k==Kind.WINDMILL?1:initial(k,32));}
 public static int reverse(Kind k,int setting,int nativeCrank){return setting==0?-Math.max(1,k==Kind.CRANK?nativeCrank:initial(k,32)):-setting;}
 public static int normalize(Kind k,int setting,int crank){return switch(k){case WATER->Integer.signum(setting)*8;case LARGE_WATER->Integer.signum(setting)*4;case CRANK->Integer.signum(setting)*Math.max(1,crank);case WINDMILL->Math.max(-16,Math.min(16,setting));case STEAM->Integer.signum(setting)*48;case MOTOR,CUSTOM->Math.max(-256,Math.min(256,setting));case OTHER->0;};}
 public static int cycleWindmill(int rpm){int[] choices={0,1,2,4,8,12,16,-1,-2,-4,-8,-12,-16};for(int i=0;i<choices.length;i++)if(choices[i]==rpm)return choices[(i+1)%choices.length];return 8;}
 public static Map<Cell,Double> stopOverloaded(Map<Cell,Double> rpm,Map<Cell,KineticNetworks.Network> networks,boolean enforce){Map<Cell,Double> out=new HashMap<>(rpm);if(enforce)out.replaceAll((p,r)->{var n=networks.get(p);return n!=null&&n.overloaded()?0d:r;});return Map.copyOf(out);}
 private PowerSources(){}
}
