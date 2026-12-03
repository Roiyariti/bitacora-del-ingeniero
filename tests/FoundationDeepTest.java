package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.Planner.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
import java.nio.file.*;
import java.io.IOException;
public class FoundationDeepTest {
 static int n;static void check(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 public static void main(String[] args)throws Exception{
  Random rnd=new Random(778);
  for(int i=0;i<10000;i++){
   Method m=new Method("test:r","out",1,List.of(),"test",1+rnd.nextInt(500),2,true,1,"",rnd.nextInt(100),List.of());long ops=rnd.nextInt(10000);int minutes=1+rnd.nextInt(120),expected=-1;
   for(int rpm=1;rpm<=256;rpm++)if(ops*Planner.duration(m,rpm)<=minutes*60d){expected=rpm;break;}
   check(Planner.suggestedRpm(m,ops,minutes)==expected);
  }
  check(GraphZoom.anchor(100,30,0,2)==30);check(GraphZoom.anchor(100,Double.NaN,1,1)==0);check(GraphZoom.anchor(Double.NaN,30,1,2)==30);
  for(int i=0;i<300;i++){
   double yaw=rnd.nextDouble()*360,pitch=-5-rnd.nextDouble()*80,scale=.25+rnd.nextDouble()*39;
   WorkshopCamera c=new WorkshopCamera(16,16,16,300,200,scale,yaw,pitch);Cell cell=new Cell(rnd.nextInt(32),rnd.nextInt(32),rnd.nextInt(32));
   for(int corner=0;corner<8;corner++){var pt=c.project(cell.x()+((corner&1)==0?.001:.999),cell.y()+((corner&2)==0?.001:.999),cell.z()+((corner&4)==0?.001:.999));check(c.pick(pt.x(),pt.y(),Map.of(cell,1))!=null);}
   check(c.pick(Double.NaN,100,Map.of(cell,1))==null);check(c.plane(Double.NaN,100,0)==null);
  }
  List<int[]> obstacles=List.of(new int[]{10,-100,10,130},new int[]{40,-30,10,130},new int[]{70,-100,10,130});
  for(boolean vertical:new boolean[]{false,true}){
   var obs=vertical?obstacles.stream().map(r->new int[]{r[1],r[0],r[3],r[2]}).toList():obstacles;
   var path=GraphVisual.route(0,0,vertical?0:100,vertical?100:0,vertical,obs,0);check(!path.isEmpty());check(GraphVisual.clear(path,obs));check(Arrays.equals(path.getFirst(),new int[]{0,0}));check(Arrays.equals(path.getLast(),vertical?new int[]{0,100}:new int[]{100,0}));
  }
  check(GraphVisual.route(0,0,100,0,false,List.of(new int[]{-3,-3,6,6}),0).isEmpty());
  Path dir=Files.createTempDirectory("foundation778");try{
   Path dest=dir.resolve("draft.nbt"),external=dir.resolve("other");Files.writeString(external,"untouched");Files.writeString(dest,"old");
   try{AtomicDraft.write(dest,p->{Files.delete(p);Files.createSymbolicLink(p,external);});throw new AssertionError();}catch(IOException ex){check(Files.readString(dest).equals("old"));check(Files.readString(external).equals("untouched"));}
   AtomicDraft.write(dest,p->Files.writeString(p,"new"));check(Files.readString(dest).equals("new"));check(Files.readString(dir.resolve("draft.nbt.bak")).equals("old"));
  }finally{try(var files=Files.walk(dir)){for(Path p:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
  System.out.println("FoundationDeepTest: "+n+" checks passed");
 }
}
