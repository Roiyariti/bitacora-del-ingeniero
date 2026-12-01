import io.github.engineeringlogbook.core.WorkshopClock;
public class WorkshopClockTest {
 static int checks;
 static void eq(double a,double b){checks++;if(Math.abs(a-b)>1e-5)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  long t=1_000_000_000L;WorkshopClock clock=new WorkshopClock(t);
  eq(clock.update(t+25_000_000),.5);eq(clock.partial(),.5);eq(clock.ticks(),0);
  t+=50_000_000;eq(clock.update(t),1);eq(clock.renderTime(),1);
  // Long-running GUI continues independently of any game tick counter.
  for(int i=1;i<=72000;i++){t+=50_000_000;eq(clock.update(t),i+1);}
  t+=30_000_000_000L;eq(clock.update(t),72006);eq(clock.partial(),0);
  eq(clock.update(t),72006);eq(clock.update(t+12_500_000),72006.25);eq(clock.partial(),.25);
  System.out.println("WorkshopClock: "+checks+" checks passed");
 }
}
