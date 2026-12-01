import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPreviewGraph.Edge;
import io.github.engineeringlogbook.core.Planner.*;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;
public class EngineeringCoreTest {
 static int n;static void check(boolean b,String label){if(!b)throw new AssertionError(label);n++;}
 static void eq(double a,double b){check(Math.abs(a-b)<1e-6,a+" != "+b);}
 static Input in(String key){return new Input(List.of(key),1);}
 static Method method(String id,String out,List<Input> inputs,Map<String,Long> co){return new Method(id,out,1,inputs,"Test",20,0,false,1,"",0,List.of(),co);}
 static Project project(String target,long amount){var p=new Project();p.target=target;p.amount=amount;return p;}
 public static void main(String[] args)throws Exception{
  var scan=PlanSlots.scan(List.of("10","bad","","20","oops","30"),Integer::parseInt);check(scan.valid().equals(List.of(10,20,30)),"continue after damaged slots and gaps");check(scan.damaged().equals(List.of("bad","oops")),"preserve raw damaged slots");
  var a=new Cell(1,1,1);var b=new Cell(2,1,1);var c=new Cell(4,1,1);var d=new Cell(5,1,1);
  var motor=new MotorSettings();motor.initialize(a,32);motor.initialize(b,64);motor.initialize(a,128);check(motor.get(a,0)==32&&motor.get(b,0)==64,"independent defaults");motor.set(a,-128);check(motor.get(b,0)==64,"motor isolation");var snapshot=motor.snapshot();motor.clear();motor.replace(snapshot);check(motor.get(a,0)==-128,"restore motor settings");try{motor.set(a,257);throw new AssertionError("invalid RPM accepted");}catch(IllegalArgumentException expected){n++;}check(MotorSettings.cycle(256)==-16,"signed cycle");check(MotorSettings.cycle(-256)==0,"stop cycle");
  var graph=Map.of(a,List.of(new Edge(b,2)),b,List.of(new Edge(a,.5)),c,List.of(new Edge(d,1)),d,List.of(new Edge(c,1)));
  var speeds=KineticPreviewGraph.solve(graph,Map.of(a,64d,c,-32d),256);eq(speeds.rpm().get(b),128);eq(speeds.rpm().get(d),-32);
  var networks=KineticNetworks.inspect(graph,speeds.rpm(),speeds.conflicts(),Map.of(a,64d,c,-32d),Map.of(a,0d,b,8d,c,0d,d,4d),Map.of(a,8d,c,8d));
  check(networks.get(a).equals(networks.get(b)),"same network");check(!networks.get(a).equals(networks.get(c)),"independent networks");eq(networks.get(a).impact(),1024);eq(networks.get(a).capacity(),512);check(networks.get(a).overloaded(),"stress overload");check(!networks.get(c).overloaded(),"healthy network");check(networks.get(a).sources().equals(Set.of(a)),"source identity");
  var unknown=KineticNetworks.inspect(graph,speeds.rpm(),speeds.conflicts(),Map.of(a,64d),Map.of(),Map.of());check(unknown.get(a).unknown(),"unavailable values are not zero capacity");
  var phase=new KineticPhase();phase.advance(Map.of(a,64d,b,-32d),2);eq(phase.degrees(a),38.4);eq(phase.degrees(b),-19.2);phase.advance(Map.of(a,128d,b,0d),1);eq(phase.degrees(a),76.8);eq(phase.degrees(b),-19.2);phase.advance(Map.of(a,0d,b,-32d),100);eq(phase.degrees(a),76.8);phase.remove(a);eq(phase.degrees(a),0);for(int i=0;i<100000;i++)phase.advance(Map.of(b,256d),.25);check(Math.abs(phase.degrees(b))<=360,"phase stays bounded");
  var delta=SceneDelta.changed(Map.of(a,"shaft",b,"gear"),Map.of(a,"shaft",b,"motor",c,"gear"));check(delta.equals(Set.of(b,c)),"delta includes new/changed only");check(SceneDelta.changed(Map.of(a,"shaft"),Map.of()).equals(Set.of(a)),"removed cell");check(SceneDelta.neighbours(Set.of(new Cell(0,0,0))).size()==8,"boundary invalidation");check(SceneDelta.neighbours(Set.of(b)).contains(a),"neighbour cache invalidation");
  var design=new WorkshopDesign<String>();design.put(a,"motor");design.put(b,"shaft");design.beginStroke();design.put(a,null);design.put(b,null);design.endStroke();check(design.cells().isEmpty(),"group deletion");check(design.undo()&&design.cells().size()==2,"atomic group undo");check(design.redo()&&design.cells().isEmpty(),"atomic group redo");
  Path dir=Files.createTempDirectory("core052-test");try{Path file=dir.resolve("draft.nbt");AtomicDraft.write(file,p->Files.writeString(p,"first"));AtomicDraft.write(file,p->Files.writeString(p,"second"));check(Files.readString(file).equals("second"),"atomic new draft");check(Files.readString(dir.resolve("draft.nbt.bak")).equals("first"),"previous backup");try{AtomicDraft.write(file,p->{Files.writeString(p,"partial");throw new IOException("failure");});throw new AssertionError("failure not propagated");}catch(IOException ex){n++;}check(Files.readString(file).equals("second"),"failed write retains original");check(Files.readString(dir.resolve("draft.nbt.bak")).equals("first"),"failed write retains backup");try(var files=Files.list(dir)){check(files.count()==2,"temporary files removed");}}finally{try(var files=Files.list(dir)){for(Path p:files.toList())Files.delete(p);}Files.delete(dir);}
  // Reverse topological order: B makes a guaranteed coproduct X before A consumes X.
  var cat=new Catalog();cat.add(method("root","R",List.of(in("A"),in("B")),Map.of()));cat.add(method("a","A",List.of(in("X")),Map.of()));cat.add(method("b","B",List.of(in("Y")),Map.of("X",1L)));var r=Planner.calculate(cat,project("R",10));check(!r.bases().containsKey("X")&&r.bases().get("Y")==10,"credit existing guaranteed stock");check(r.nodes().get("X").demand==10,"gross diagram preserved");
  var exchange=new Catalog();exchange.add(method("root","R",List.of(in("A"),in("B")),Map.of()));exchange.add(method("a","A",List.of(in("X")),Map.of("Y",1L)));exchange.add(method("b","B",List.of(in("Y")),Map.of("X",1L)));r=Planner.calculate(exchange,project("R",10));check(r.bases().values().stream().mapToLong(Long::longValue).sum()>=10,"no free cyclic supply");
  var self=new Catalog();self.add(method("self","A",List.of(in("X")),Map.of("X",1L)));r=Planner.calculate(self,project("A",10));check(r.bases().get("X")==10,"no credit before production");
  var probabilistic=new Catalog();probabilistic.addExpected("rare","test","washer",.25);r=Planner.calculate(probabilistic,project("rare",64));check(r.nodes().get("rare").method==null,"random output not guaranteed");check(probabilistic.expected.get("rare").getFirst().operations(64)==256,"expected operations");
  System.out.println("Engineering Core: "+n+" checks passed");
 }
}
