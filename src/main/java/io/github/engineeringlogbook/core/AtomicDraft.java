package io.github.engineeringlogbook.core;
import java.io.IOException;
import java.nio.file.*;
public final class AtomicDraft {
 @FunctionalInterface public interface Writer {void write(Path p)throws IOException;}
 @FunctionalInterface public interface Validator {void validate(Path p)throws IOException;}
 public static void write(Path target,Writer writer)throws IOException{write(target,writer,p->{});}
 public static void write(Path target,Writer writer,Validator validator)throws IOException{
  target=target.toAbsolutePath().normalize();Files.createDirectories(target.getParent());Path backup=target.resolveSibling(target.getFileName()+".bak");
  if(Files.exists(target,LinkOption.NOFOLLOW_LINKS)&&!Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS)||Files.exists(backup,LinkOption.NOFOLLOW_LINKS)&&!Files.isRegularFile(backup,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid draft or backup");
  Path tmp=Files.createTempFile(target.toAbsolutePath().getParent(),".draft-",".tmp");
  try{writer.write(tmp);if(!Files.isRegularFile(tmp,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid temporary draft");validator.validate(tmp);try(var c=java.nio.channels.FileChannel.open(tmp,StandardOpenOption.WRITE)){c.force(true);}if(Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS)&&valid(target,validator)){Path b=Files.createTempFile(tmp.getParent(),".backup-",".tmp");try{Files.copy(target,b,StandardCopyOption.REPLACE_EXISTING);try(var c=java.nio.channels.FileChannel.open(b,StandardOpenOption.WRITE)){c.force(true);}move(b,backup);}finally{Files.deleteIfExists(b);}}else if(Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS)){Path quarantined=target.resolveSibling(target.getFileName()+".corrupt-"+java.util.UUID.randomUUID());Files.copy(target,quarantined);try(var channel=java.nio.channels.FileChannel.open(quarantined,StandardOpenOption.WRITE)){channel.force(true);}}move(tmp,target);syncDirectory(target.getParent());}finally{Files.deleteIfExists(tmp);}
 }
 private static void syncDirectory(Path p){try(var c=java.nio.channels.FileChannel.open(p,StandardOpenOption.READ)){c.force(true);}catch(IOException|UnsupportedOperationException|SecurityException ignored){/* not supported on every filesystem */}}
 private static boolean valid(Path p,Validator v){try{v.validate(p);return true;}catch(IOException|RuntimeException e){return false;}}
 private static void move(Path a,Path b)throws IOException{try{Files.move(a,b,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(a,b,StandardCopyOption.REPLACE_EXISTING);}}
 private AtomicDraft(){}
}
