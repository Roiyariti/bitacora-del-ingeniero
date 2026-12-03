package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.Planner.*;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;
public class FoundationRefinementTest {
 static int checks; static void ok(boolean v){if(!v)throw new AssertionError("check "+(checks+1));checks++;}
 public static void main(String[] args)throws Exception{
  var slots=MechanicalPlanning.expandSlots(List.of("zinc"),1);
  var inputs=new ArrayList<>(slots);inputs.addAll(MechanicalPlanning.expandSlots(List.of("gear"),2));inputs.addAll(MechanicalPlanning.expandSlots(List.of("engine"),1));inputs.addAll(MechanicalPlanning.expandSlots(List.of("coupling"),6));inputs.addAll(MechanicalPlanning.expandSlots(List.of("whisk"),1));
  var m=MechanicalPlanning.method("test:mechanical","grapplin",1,inputs,2);ok(MechanicalPlanning.crafters(m)==11);ok(m.stressPerRpm()==22);
  Catalog c=new Catalog();c.add(m);Project p=new Project();p.target="grapplin";p.amount=3;var result=Planner.calculate(c,p);ok(result.bases().get("coupling")==18);ok(result.bases().get("gear")==6);
  ok(RecipeViewMatch.sameCategory("create:mechanical_crafter","toomanyrecipeviewers:/create/mechanical_crafting"));ok(!RecipeViewMatch.sameCategory("create:mechanical_crafting","other:mechanical_crafting"));
  try{MechanicalPlanning.expandSlots(List.of("a"),257);throw new AssertionError();}catch(IllegalArgumentException e){checks++;}
  ok(GraphZoom.wheel(.5,Double.NaN)==.5);ok(GraphZoom.wheel(Double.NaN,0)==1);ok(GraphZoom.wheel(1,10000)==GraphZoom.MAX);ok(GraphZoom.wheel(1,-10000)==GraphZoom.MIN);
  Path dir=Files.createTempDirectory("foundation77");try{Path target=dir.resolve("draft.nbt"),backup=dir.resolve("draft.nbt.bak");AtomicDraft.Validator validator=f->{if(!Files.readString(f).startsWith("valid"))throw new IOException("invalid");};
   AtomicDraft.write(target,f->Files.writeString(f,"valid one"),validator);AtomicDraft.write(target,f->Files.writeString(f,"valid two"),validator);ok(Files.readString(backup).equals("valid one"));
   try{AtomicDraft.write(target,f->Files.writeString(f,"bad"),validator);throw new AssertionError();}catch(IOException e){checks++;}ok(Files.readString(target).equals("valid two"));ok(Files.readString(backup).equals("valid one"));
   Files.writeString(target,"broken");AtomicDraft.write(target,f->Files.writeString(f,"valid three"),validator);ok(Files.readString(backup).equals("valid one"));ok(Files.readString(target).equals("valid three"));try(var files=Files.list(dir)){ok(files.anyMatch(path->path.getFileName().toString().startsWith("draft.nbt.corrupt-")));}
   Files.writeString(dir.resolve("Fábrica de hierro.nbt"),"valid");var all=SchematicLibrary.list(dir,false,"",false);ok(SchematicLibrary.filter(all,"hierro fabrica").size()==1);ok(SchematicLibrary.filter(all,"xyz").isEmpty());ok(SchematicLibrary.filter(all,"").equals(all));
  }finally{try(var walk=Files.walk(dir)){for(Path path:walk.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
  System.out.println("FoundationRefinementTest: "+checks+" checks passed");
 }
}
