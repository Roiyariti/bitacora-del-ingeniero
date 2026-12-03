import io.github.engineeringlogbook.core.*;
import io.github.engineeringlogbook.core.Planner.*;
import io.github.engineeringlogbook.core.RecipeViewMatch.Candidate;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;
public class ConsolidationTest {
 static int checks; static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
 static Method recipe(String id,String out,String input,int rank){return new Method(id,out,1,List.of(new Input(List.of(input),1)),"Machine",20,0,false,rank,"");}
 public static void main(String[] args)throws Exception{
  // A cheap-looking root with an indirect rare dependency must lose to ordinary materials in balanced mode.
  Catalog c=new Catalog();c.add(recipe("root_rare","root","part",0));c.add(recipe("root_normal","root","ore",1));c.add(recipe("part","part","minecraft:infested_stone",0));c.sort();
  Project p=new Project();p.target="root";check(Planner.calculate(c,p).nodes().get("root").method.id().equals("root_normal"),"avoid indirect rare input");
  p.methods.put("root","root_rare");check(Planner.calculate(c,p).nodes().get("root").method.id().equals("root_rare"),"manual choice preserved");
  for(String[] cats:new String[][]{{"compacting","packing"},{"cutting","sawing"},{"filling","spout_filling"},{"emptying","draining"},{"splashing","fan_washing"},{"haunting","fan_haunting"}}){
   String id="create:"+cats[0]+"/test",a="create:"+cats[0],b="create:"+cats[1];
   var good=new Candidate(id,"","",b,true,false);var wrong=new Candidate(id,"","","other:"+cats[1],true,true);
   check(RecipeViewMatch.choose(id,a,List.of(wrong,good))==1,"category alias");check(RecipeViewMatch.choose(id,a,List.of(wrong))==-1,"namespace isolation");check(RecipeViewMatch.choose(id,a,List.of(good,good))==-1,"ambiguous identity rejected");
  }
  var camera=new WorkshopCamera(0,0,0,0,0,10,0,0);Cell a=new Cell(0,0,1),b=new Cell(1,0,1);var point=camera.project(1,.5,1.5);
  var forward=new LinkedHashMap<Cell,String>();forward.put(a,"a");forward.put(b,"b");var backward=new LinkedHashMap<Cell,String>();backward.put(b,"b");backward.put(a,"a");
  check(camera.pick(point.x(),point.y(),forward).equals(camera.pick(point.x(),point.y(),backward)),"stable boundary pick");
  Path dir=Files.createTempDirectory("consolidation");try{
   Files.writeString(dir.resolve("Fabrica_de_Hierro.nbt"),"data");check(SchematicLibrary.list(dir,false,"hierro fábrica",false).size()==1,"accent insensitive multi-token query");
   Path target=dir.resolve("draft.nbt");AtomicDraft.write(target,t->Files.writeString(t,"one"));AtomicDraft.write(target,t->Files.writeString(t,"two"));check(Files.readString(dir.resolve("draft.nbt.bak")).equals("one"),"backup contents");
   Path link=dir.resolve("alias.nbt");Files.createSymbolicLink(link,target);try{AtomicDraft.write(link,t->Files.writeString(t,"bad"));throw new AssertionError("symlink accepted");}catch(IOException expected){checks++;}check(Files.readString(target).equals("two"),"symlink target unchanged");
   Path backup=dir.resolve("draft.nbt.bak");Files.delete(backup);Files.createSymbolicLink(backup,link);try{AtomicDraft.write(target,t->Files.writeString(t,"bad"));throw new AssertionError("backup symlink accepted");}catch(IOException expected){checks++;}check(Files.readString(target).equals("two"),"invalid backup preserves current file");
  }finally{try(var walk=Files.walk(dir)){for(Path path:walk.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
  System.out.println("ConsolidationTest: "+checks+" checks passed");
 }
}
