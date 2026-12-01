package io.github.engineeringlogbook.core;
import java.io.IOException;
import java.nio.file.*;
public final class AtomicDraft {
 @FunctionalInterface public interface Writer {void write(Path p)throws IOException;}
 public static void write(Path target,Writer writer)throws IOException{
  Files.createDirectories(target.toAbsolutePath().getParent());Path tmp=Files.createTempFile(target.toAbsolutePath().getParent(),".draft-",".tmp");
  try{writer.write(tmp);try(var c=java.nio.channels.FileChannel.open(tmp,StandardOpenOption.WRITE)){c.force(true);}if(Files.isRegularFile(target)){Path backup=target.resolveSibling(target.getFileName()+".bak");Path b=Files.createTempFile(tmp.getParent(),".backup-",".tmp");try{Files.copy(target,b,StandardCopyOption.REPLACE_EXISTING);move(b,backup);}finally{Files.deleteIfExists(b);}}move(tmp,target);}finally{Files.deleteIfExists(tmp);}
 }
 private static void move(Path a,Path b)throws IOException{try{Files.move(a,b,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(a,b,StandardCopyOption.REPLACE_EXISTING);}}
 private AtomicDraft(){}
}
