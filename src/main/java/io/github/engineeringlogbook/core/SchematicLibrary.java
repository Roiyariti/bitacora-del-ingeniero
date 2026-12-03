package io.github.engineeringlogbook.core;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
/** Local library operations. Never overwrites files, follows symbolic links, or deletes permanently. */
public final class SchematicLibrary {
 public record Entry(Path path,long bytes,long modified) {public String name(){return path.getFileName().toString();}}
 private static Path root(Path root,boolean trash,boolean create)throws IOException{
  Path r=root.toAbsolutePath().normalize();if(Files.isSymbolicLink(r))throw new IOException("Symbolic library root");if(create)Files.createDirectories(r);
  if(trash){r=r.resolve(".logbook-trash");if(Files.isSymbolicLink(r))throw new IOException("Symbolic trash");if(create)Files.createDirectories(r);}
  return r;
 }
 public static List<Entry> list(Path base,boolean trash,String query,boolean recent)throws IOException{
  Path r=root(base,trash,false);if(!Files.exists(r))return List.of();String q=ItemSearch.normalize(query);var matches=ItemSearch.compiled(q);
  List<Entry> result=new ArrayList<>();try(Stream<Path> s=Files.list(r)){for(Path p:(Iterable<Path>)s::iterator){if(!valid(p)||!matches.test(ItemSearch.normalize(p.getFileName().toString())))continue;try{result.add(new Entry(p,Files.size(p),Files.getLastModifiedTime(p,LinkOption.NOFOLLOW_LINKS).toMillis()));}catch(IOException ignored){}}}
  Comparator<Entry> name=Comparator.comparing(Entry::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::name);result.sort(recent?Comparator.comparingLong(Entry::modified).reversed().thenComparing(name):name);return List.copyOf(result);
 }
 public static List<Entry> filter(List<Entry> entries,String query){var matches=ItemSearch.compiled(ItemSearch.normalize(query));return entries.stream().filter(e->matches.test(ItemSearch.normalize(e.name()))).toList();}
 private static boolean valid(Path p){return Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".nbt");}
 private static Path checked(Path base,boolean trash,Path p)throws IOException{Path r=root(base,trash,false),v=p.toAbsolutePath().normalize();if(!r.equals(v.getParent())||!valid(v))throw new IOException("Invalid schematic path");return v;}
 private static Path unique(Path dir,String name)throws IOException{String stem=name.substring(0,name.length()-4);for(int i=1;i<10000;i++){Path p=dir.resolve(i==1?name:stem+"_"+i+".nbt");if(!Files.exists(p,LinkOption.NOFOLLOW_LINKS))return p;}throw new IOException("No free filename");}
 public static Path transfer(Path base,boolean fromTrash,Path p)throws IOException{Path source=checked(base,fromTrash,p),destination=root(base,!fromTrash,true);return Files.move(source,unique(destination,source.getFileName().toString()));}
 public static Path duplicate(Path base,Path p)throws IOException{Path source=checked(base,false,p),dir=root(base,false,false);String n=source.getFileName().toString();Path target=unique(dir,n.substring(0,n.length()-4)+"_copy.nbt");Path tmp=Files.createTempFile(dir,".copy-",".tmp");try{Files.copy(source,tmp,StandardCopyOption.REPLACE_EXISTING);return Files.move(tmp,target);}finally{Files.deleteIfExists(tmp);}}
 private SchematicLibrary(){}
}
