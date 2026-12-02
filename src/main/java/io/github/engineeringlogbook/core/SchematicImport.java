package io.github.engineeringlogbook.core;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;

/** Bounded, read-only schematic discovery and geometry validation. */
public final class SchematicImport {
    public static final int MAX_FILES=500;
    public record Dimensions(int x,int y,int z) {
        public Dimensions { if(x<1||y<1||z<1||x>WorkshopDesign.SIZE||y>WorkshopDesign.SIZE||z>WorkshopDesign.SIZE)throw new IllegalArgumentException("32 x 32 x 32"); }
        public int volume(){return x*y*z;}
        public boolean contains(Cell p){return p.valid()&&p.x()<x&&p.y()<y&&p.z()<z;}
        @Override public String toString(){return x+" × "+y+" × "+z;}
    }
    public static List<Path> list(Path directory)throws IOException{
        if(!Files.exists(directory))return List.of();
        try(Stream<Path> files=Files.list(directory)){
            return files.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".nbt"))
                .sorted(Comparator.comparing(p->p.getFileName().toString(),String.CASE_INSENSITIVE_ORDER)).limit(MAX_FILES).toList();
        }
    }
    public static Cell relative(Cell p,int x,int y,int z){
        long a=(long)p.x()+x,b=(long)p.y()+y,c=(long)p.z()+z;
        if(a<0||b<0||c<0||a>=WorkshopDesign.SIZE||b>=WorkshopDesign.SIZE||c>=WorkshopDesign.SIZE)return null;
        return new Cell((int)a,(int)b,(int)c);
    }
    public static boolean empty(String id){return Set.of("minecraft:air","minecraft:cave_air","minecraft:void_air","minecraft:structure_void").contains(id);}
    private SchematicImport(){}
}
