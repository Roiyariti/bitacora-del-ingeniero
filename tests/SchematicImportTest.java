import io.github.engineeringlogbook.core.SchematicImport;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.nio.file.*;
import java.util.*;
public class SchematicImportTest {
 static int checks;
 static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 public static void main(String[] args)throws Exception{
  var d=new SchematicImport.Dimensions(32,16,8);ok(d.volume()==4096);ok(d.contains(new Cell(31,15,7)));ok(!d.contains(new Cell(31,16,7)));
  for(int n:new int[]{-1,0,33,Integer.MAX_VALUE})try{new SchematicImport.Dimensions(n,1,1);throw new AssertionError();}catch(IllegalArgumentException e){checks++;}
  for(int x=0;x<32;x++)for(int dx=-33;dx<=33;dx++){Cell c=SchematicImport.relative(new Cell(x,0,0),dx,0,0);ok((c!=null)==(x+dx>=0&&x+dx<32));if(c!=null)ok(c.x()==x+dx);}
  ok(SchematicImport.relative(new Cell(31,0,0),Integer.MAX_VALUE,0,0)==null);
  for(String id:List.of("minecraft:air","minecraft:cave_air","minecraft:void_air","minecraft:structure_void"))ok(SchematicImport.empty(id));ok(!SchematicImport.empty("create:shaft"));
  Path root=Files.createTempDirectory("schematics-test");try{ok(SchematicImport.list(root.resolve("missing")).isEmpty());Files.writeString(root.resolve("z.nbt"),"original");Files.writeString(root.resolve("A.NBT"),"original2");Files.writeString(root.resolve("ignored.txt"),"");Files.createDirectory(root.resolve("uploaded"));Files.writeString(root.resolve("uploaded/hidden.nbt"),"");Files.createDirectory(root.resolve("directory.nbt"));try{Files.createSymbolicLink(root.resolve("link.nbt"),root.resolve("z.nbt"));}catch(UnsupportedOperationException|java.io.IOException ignored){} var files=SchematicImport.list(root);ok(files.size()==2);ok(files.get(0).getFileName().toString().equals("A.NBT"));ok(Files.readString(root.resolve("z.nbt")).equals("original"));}finally{try(var paths=Files.walk(root)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}}
  System.out.println("SchematicImportTest OK: "+checks+" checks");
 }
}
