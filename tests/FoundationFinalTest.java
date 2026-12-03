package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public class FoundationFinalTest {
 static int checks;static void check(boolean ok){checks++;if(!ok)throw new AssertionError("check "+checks);}
 public static void main(String[] args){
  for(int i=0;i<32;i++){boolean a=(i&1)!=0,v=(i&2)!=0,c=(i&4)!=0,b=(i&8)!=0,r=(i&16)!=0;int want=!a?0:c?(b?2:0):v&&r?1:0;check(BeltBookPose.choose(a,v,c,b,r)==want);}
  // Bounding box of actual belt model: after the item renderer centers by 0.5, apply Y rotation, then Z flip.
  for(boolean armor:new boolean[]{false,true}){var m=BeltBookPose.mount(armor);double closest=-100;for(double x:new double[]{5.83,11.18})for(double y:new double[]{1.9,13.5})for(double z:new double[]{3.82,12.48}){double xx=(x-8)/16*m.scale(),yy=(y-8)/16*m.scale(),zz=(z-8)/16*m.scale(),angle=Math.toRadians(m.yaw());double pz=m.z()-Math.sin(angle)*xx+Math.cos(angle)*zz;closest=Math.max(closest,pz);check(m.y()-yy>=0&&m.y()-yy<1.2);}check(closest<-(armor?.18:.125));check(m.scale()>=.7f);}
  var d=new WorkshopDesign<String>(s->s.equals("motor")?32:null);var a=new Cell(1,1,1);var b=new Cell(2,1,1);long rev=d.revision();check(d.put(a,"motor"));check(d.revision()>rev);rev=d.revision();check(!d.put(a,"motor"));check(d.revision()==rev);check(d.setMotor(a,64));check(d.revision()>rev);rev=d.revision();check(d.undo());check(d.revision()>rev&&d.motorSettings().get(a)==32);rev=d.revision();check(d.redo());check(d.revision()>rev&&d.motorSettings().get(a)==64);d.put(b,"shaft");rev=d.revision();check(d.link(new WorkshopDesign.Link(a,b),true));check(d.revision()>rev);rev=d.revision();d.replace(Map.of());check(d.revision()>rev&&d.cells().isEmpty()&&d.links().isEmpty());
  Random rng=new Random(790);for(int i=0;i<10000;i++){double pan=rng.nextDouble()*20000-10000,zoom=.10+rng.nextDouble()*2.9;int origin=rng.nextInt(1000),p=rng.nextInt(100000)-50000,delta=rng.nextInt(1000)-500;int first=GraphZoom.coordinate(origin,pan,p,zoom);check(GraphZoom.coordinate(origin+delta,pan,p,zoom)==first+delta);check(GraphZoom.coordinate(origin,pan+delta,p,zoom)==first+delta);}
  for(String q:new String[]{"","hierro","lamina oro","create:golden sheet","zinc","hierro oro","a b c"})for(String v:new String[]{"Lingote de hierro minecraft:iron_ingot","Lámina de oro create:golden_sheet","Zinc","A B C"}){String a1=ItemSearch.normalize(q),v1=ItemSearch.normalize(v);boolean expected=Arrays.stream(a1.split("\\s+")).allMatch(v1::contains);check(ItemSearch.compiled(a1).test(v1)==expected);}
  System.out.println("FoundationFinalTest: "+checks+" checks passed (belt policy and bounds, revision invalidation, pan invariance, query equivalence)");
 }
}
