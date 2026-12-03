package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.core.WorkshopDesign;
import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class WorkshopFiles {
    private static ListTag vec(int x,int y,int z){ListTag list=new ListTag();list.add(IntTag.valueOf(x));list.add(IntTag.valueOf(y));list.add(IntTag.valueOf(z));return list;}
    static CompoundTag encode(WorkshopDesign<BlockState> design,boolean crop){
        if(crop&&design.cells().isEmpty())throw new IllegalArgumentException("El plano está vacío");
        Map<Cell,BlockState> exportStates=WorkshopTopology.normalize(design.cells());
        if(crop)appendWheelStructures(exportStates);
        WorkshopDesign.Bounds b=bounds(exportStates.keySet());
        int x=crop?b.minX():0,y=crop?b.minY():0,z=crop?b.minZ():0;
        CompoundTag out=new CompoundTag();out.putInt("DataVersion",3955);
        out.put("size",crop?vec(b.maxX()-x+1,b.maxY()-y+1,b.maxZ()-z+1):vec(32,32,32));
        ListTag palette=new ListTag(),blocks=new ListTag();Map<BlockState,Integer> ids=new LinkedHashMap<>();
        var entries=new ArrayList<>(exportStates.entrySet());entries.sort(Comparator.comparingInt((Map.Entry<Cell,BlockState> e)->e.getKey().y()).thenComparingInt(e->e.getKey().z()).thenComparingInt(e->e.getKey().x()));
        for(var e:entries){int id=ids.computeIfAbsent(e.getValue(),s->{palette.add(NbtUtils.writeBlockState(s));return palette.size()-1;});var p=e.getKey();CompoundTag block=new CompoundTag();block.put("pos",vec(p.x()-x,p.y()-y,p.z()-z));block.putInt("state",id);blocks.add(block);}
        out.put("palette",palette);out.put("blocks",blocks);out.put("entities",new ListTag());
        if(!crop){ListTag links=new ListTag();for(var link:design.links()){CompoundTag l=new CompoundTag();l.put("a",vec(link.a().x(),link.a().y(),link.a().z()));l.put("b",vec(link.b().x(),link.b().y(),link.b().z()));links.add(l);}out.put("LogbookChainLinks",links);}
        // Native Create uses relative BlockPos lists for chain conveyor connections.
        if(crop)for(int i=0;i<entries.size();i++){Cell p=entries.get(i).getKey();if(!WorkshopMechanics.conveyor(entries.get(i).getValue()))continue;ListTag offsets=new ListTag();for(var link:design.links())if(link.touches(p)){Cell q=link.other(p);if(WorkshopMechanics.conveyor(design.get(q)))offsets.add(new IntArrayTag(new int[]{q.x()-p.x(),q.y()-p.y(),q.z()-p.z()}));}if(!offsets.isEmpty()){CompoundTag data=new CompoundTag();data.putString("id","create:chain_conveyor");data.put("Connections",offsets);blocks.getCompound(i).put("nbt",data);}}
        return out;
    }
    private static WorkshopDesign.Bounds bounds(Set<Cell> cells){if(cells.isEmpty())return new WorkshopDesign.Bounds(0,0,0,0,0,0);return new WorkshopDesign.Bounds(cells.stream().mapToInt(Cell::x).min().orElseThrow(),cells.stream().mapToInt(Cell::y).min().orElseThrow(),cells.stream().mapToInt(Cell::z).min().orElseThrow(),cells.stream().mapToInt(Cell::x).max().orElseThrow(),cells.stream().mapToInt(Cell::y).max().orElseThrow(),cells.stream().mapToInt(Cell::z).max().orElseThrow());}
    private static void appendWheelStructures(Map<Cell,BlockState> states){
        var structure=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create","water_wheel_structure"));
        for(var e:List.copyOf(states.entrySet())){if(WorkshopMechanics.sourceKind(e.getValue())!=io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER)continue;
            var a=WorkshopPlacement.axis(e.getValue());if(a==null||structure.defaultBlockState().isAir())throw new IllegalArgumentException("Rueda grande sin estructura disponible");
            for(var d:net.minecraft.core.Direction.values()){if(d.getAxis().name().equals(a.name()))continue;for(boolean diagonal:new boolean[]{false,true}){
                var side=diagonal?d.getClockWise(net.minecraft.core.Direction.Axis.valueOf(a.name())):d;
                Cell c=e.getKey();if(diagonal)c=WorkshopMechanics.offset(c,d.getStepX(),d.getStepY(),d.getStepZ());c=WorkshopMechanics.offset(c,side.getStepX(),side.getStepY(),side.getStepZ());
                var state=WorkshopMechanics.with(structure.defaultBlockState(),"facing",side.getOpposite().getName());
                if(!c.valid()||states.containsKey(c)&&!states.get(c).equals(state))throw new IllegalArgumentException("Rueda grande obstruida en "+c);
                states.put(c,state);
            }}
        }
    }
    static CompoundTag schematic(WorkshopDesign<BlockState> design,Map<Cell,Integer> motors){CompoundTag t=encode(design,true);var expanded=WorkshopTopology.normalize(design.cells());appendWheelStructures(expanded);var b=bounds(expanded.keySet());ListTag blocks=t.getList("blocks",Tag.TAG_COMPOUND);for(int i=0;i<blocks.size();i++){CompoundTag v=blocks.getCompound(i);ListTag pos=v.getList("pos",Tag.TAG_INT);Cell c=new Cell(pos.getInt(0)+b.minX(),pos.getInt(1)+b.minY(),pos.getInt(2)+b.minZ());if(motors.containsKey(c)&&design.get(c)!=null&&Set.of("create:creative_motor","create:rotation_speed_controller").contains(WorkshopMechanics.id(design.get(c)))){CompoundTag nbt=v.getCompound("nbt");nbt.putString("id",WorkshopMechanics.controller(design.get(c))?"create:rotation_speed_controller":"create:motor");nbt.putInt("ScrollValue",motors.get(c));v.put("nbt",nbt);}}return t;}
    static CompoundTag local(WorkshopDesign<BlockState> design,Map<Cell,Integer> motors,String name,double[] camera){CompoundTag tag=encode(design,false);tag.putString("LogbookName",name);ListTag entries=new ListTag();for(var e:motors.entrySet()){if(design.get(e.getKey())==null||!WorkshopMechanics.configurable(design.get(e.getKey())))continue;CompoundTag m=new CompoundTag();Cell c=e.getKey();m.put("pos",vec(c.x(),c.y(),c.z()));m.putInt("rpm",e.getValue());entries.add(m);}tag.put("LogbookMotors",entries);ListTag cam=new ListTag();for(double v:camera)cam.add(DoubleTag.valueOf(v));tag.put("LogbookCamera",cam);return tag;}
    static void draft(Path target,CompoundTag data)throws IOException{io.github.engineeringlogbook.core.AtomicDraft.write(target,p->NbtIo.writeCompressed(data,p),p->read(p));}
    record Saved(Map<Cell,BlockState> cells,Set<WorkshopDesign.Link> links,Map<Cell,Integer> motors,String name,double[] camera){}
    static Saved read(Path path)throws IOException{
        if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)||Files.size(path)>8*1024*1024)throw new IOException("Archivo demasiado grande");
        CompoundTag t=NbtIo.readCompressed(path,NbtAccounter.create(16L*1024*1024));
        if(!(t.get("palette") instanceof ListTag rawPalette)||!(t.get("blocks") instanceof ListTag rawBlocks)||(!rawPalette.isEmpty()&&rawPalette.getElementType()!=Tag.TAG_COMPOUND)||(!rawBlocks.isEmpty()&&rawBlocks.getElementType()!=Tag.TAG_COMPOUND))throw new IOException("Paleta o tamaño inválido");
        ListTag pal=t.getList("palette",Tag.TAG_COMPOUND), blocks=t.getList("blocks",Tag.TAG_COMPOUND);
        if((pal.isEmpty()&&!blocks.isEmpty())||pal.size()>WorkshopDesign.LIMIT||blocks.size()>WorkshopDesign.LIMIT)throw new IOException("Paleta o tamaño inválido");
        List<BlockState> states=new ArrayList<>();for(int i=0;i<pal.size();i++)states.add(decodeState(pal.getCompound(i)));
        Map<Cell,BlockState> result=new LinkedHashMap<>();for(int i=0;i<blocks.size();i++){CompoundTag v=blocks.getCompound(i);ListTag p=v.getList("pos",Tag.TAG_INT);int id=v.getInt("state");if(!v.contains("state",Tag.TAG_INT)||p.size()!=3||id<0||id>=states.size())throw new IOException("Bloque inválido");Cell cell=new Cell(p.getInt(0),p.getInt(1),p.getInt(2));if(!cell.valid())throw new IOException("Bloque fuera de 32³");if(result.putIfAbsent(cell,states.get(id))!=null)throw new IOException("Posición duplicada");}
        Set<WorkshopDesign.Link> links=new LinkedHashSet<>();ListTag savedLinks=optionalList(t,"LogbookChainLinks",Tag.TAG_COMPOUND);if(savedLinks.size()>WorkshopDesign.LIMIT*2)throw new IOException("Demasiados enlaces");
        for(int i=0;i<savedLinks.size();i++){CompoundTag link=savedLinks.getCompound(i);Cell a=readCell(link.getList("a",Tag.TAG_INT)),b=readCell(link.getList("b",Tag.TAG_INT));if(!WorkshopMechanics.conveyor(result.get(a))||!WorkshopMechanics.conveyor(result.get(b))||a.equals(b))throw new IOException("Enlace inválido");links.add(new WorkshopDesign.Link(a,b));}
        Map<Cell,Integer> motors=new HashMap<>();ListTag ms=optionalList(t,"LogbookMotors",Tag.TAG_COMPOUND);if(ms.size()>WorkshopDesign.LIMIT)throw new IOException("Demasiados motores");for(int i=0;i<ms.size();i++){CompoundTag m=ms.getCompound(i);Cell pos=readCell(m.getList("pos",Tag.TAG_INT));int rpm=m.getInt("rpm");if(!m.contains("rpm",Tag.TAG_INT)||!result.containsKey(pos)||!WorkshopMechanics.configurable(result.get(pos))||rpm< -256||rpm>256||motors.putIfAbsent(pos,rpm)!=null)throw new IOException("Motor inválido");}
        ListTag cam=t.getList("LogbookCamera",Tag.TAG_DOUBLE);double[] camera=new double[cam.size()==6?6:0];for(int i=0;i<camera.length;i++)camera[i]=cam.getDouble(i);if(java.util.Arrays.stream(camera).anyMatch(v->!Double.isFinite(v)))camera=new double[0];
        return new Saved(result,links,motors,t.getString("LogbookName"),camera);
    }
    record NativeImport(Saved saved,io.github.engineeringlogbook.core.SchematicImport.Dimensions dimensions,int blockData,int entities,int skippedLinks,int palettes,int version){}
    /** Reads a native Create/vanilla structure without writing it or instantiating its entities. */
    static NativeImport readNative(Path path)throws IOException{
        if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)||Files.size(path)>8*1024*1024)throw new IOException(UiText.t("Archivo NBT no válido o demasiado grande"));
        CompoundTag t=NbtIo.readCompressed(path,NbtAccounter.create(32L*1024*1024));
        ListTag size=t.getList("size",Tag.TAG_INT);
        if(size.size()!=3)throw new IOException(UiText.t("Dimensiones NBT inválidas"));
        io.github.engineeringlogbook.core.SchematicImport.Dimensions dims;
        try{dims=new io.github.engineeringlogbook.core.SchematicImport.Dimensions(size.getInt(0),size.getInt(1),size.getInt(2));}catch(IllegalArgumentException e){throw new IOException(UiText.t("El esquema supera el espacio del taller: 32³"));}
        int version=t.getInt("DataVersion");if(version>3955)throw new IOException(UiText.t("Esquema de una versión posterior de Minecraft"));
        ListTag pal=t.getList("palette",Tag.TAG_COMPOUND), blocks=t.getList("blocks",Tag.TAG_COMPOUND);
        ListTag variants=t.getList("palettes",Tag.TAG_LIST);if(pal.isEmpty()&&!variants.isEmpty())pal=variants.getList(0);
        if(pal.isEmpty()||pal.size()>32768||!t.contains("blocks",Tag.TAG_LIST)||blocks.isEmpty()||blocks.size()>dims.volume())throw new IOException(UiText.t("Paleta o tamaño inválido"));
        List<BlockState> states=new ArrayList<>();for(int i=0;i<pal.size();i++){CompoundTag entry=pal.getCompound(i);states.add(io.github.engineeringlogbook.core.SchematicImport.empty(entry.getString("Name"))?null:decodeState(entry));}
        Map<Cell,BlockState> result=new LinkedHashMap<>();Map<Cell,CompoundTag> data=new LinkedHashMap<>();Set<Cell> visited=new HashSet<>();
        for(int i=0;i<blocks.size();i++){
            CompoundTag v=blocks.getCompound(i);if(!v.contains("state",Tag.TAG_INT))throw new IOException(UiText.t("Bloque inválido"));
            ListTag pos=v.getList("pos",Tag.TAG_INT);Cell cell=readCell(pos);int id=v.getInt("state");
            if(!dims.contains(cell)||id<0||id>=states.size()||!visited.add(cell))throw new IOException(UiText.t("Bloque inválido"));
            BlockState state=states.get(id);if(state==null)continue;result.put(cell,state);
            if(v.contains("nbt",Tag.TAG_COMPOUND))data.put(cell,v.getCompound("nbt"));
        }
        // A large wheel occupies eight auxiliary blocks in native structures; the editor stores its center only.
        Map<Cell,BlockState> expected=new LinkedHashMap<>();for(var e:result.entrySet())if(WorkshopMechanics.id(e.getValue()).equals("create:large_water_wheel"))expected.put(e.getKey(),e.getValue());
        appendWheelStructures(expected);
        for(var e:List.copyOf(result.entrySet()))if(WorkshopMechanics.id(e.getValue()).equals("create:water_wheel_structure")){
            if(!expected.containsKey(e.getKey()))throw new IOException(UiText.t("Estructura de rueda hidráulica incompleta"));result.remove(e.getKey());
        }
        for(var e:expected.entrySet())if(WorkshopMechanics.id(e.getValue()).equals("create:water_wheel_structure")&&result.containsKey(e.getKey()))throw new IOException(UiText.t("Estructura de rueda hidráulica incompleta"));
        if(result.isEmpty()||result.size()>WorkshopDesign.LIMIT)throw new IOException(UiText.t("Esquema vacío o supera el límite de bloques"));
        Map<Cell,Integer> motors=new HashMap<>();Set<WorkshopDesign.Link> links=new LinkedHashSet<>();int skipped=0;
        for(var e:data.entrySet()){
            Cell p=e.getKey();BlockState state=result.get(p);if(state==null)continue;CompoundTag nbt=e.getValue();
            if(Set.of("create:creative_motor","create:rotation_speed_controller").contains(WorkshopMechanics.id(state))&&nbt.contains("ScrollValue",Tag.TAG_INT)){
                int rpm=nbt.getInt("ScrollValue");if(rpm>=-256&&rpm<=256)motors.put(p,rpm);
            }
            if(WorkshopMechanics.conveyor(state)&&nbt.contains("Connections",Tag.TAG_LIST)){
                ListTag offsets=(ListTag)nbt.get("Connections");for(Tag offset:offsets){int[] a=null;if(offset instanceof IntArrayTag array)a=array.getAsIntArray();else if(offset instanceof ListTag list&&list.size()==3&&list.getElementType()==Tag.TAG_INT)a=new int[]{list.getInt(0),list.getInt(1),list.getInt(2)};
                    Cell q=a!=null&&a.length==3?io.github.engineeringlogbook.core.SchematicImport.relative(p,a[0],a[1],a[2]):null;
                    if(q==null||q.equals(p)||!WorkshopMechanics.conveyor(result.get(q))){skipped++;continue;}
                    links.add(new WorkshopDesign.Link(p,q));if(links.size()>WorkshopDesign.LIMIT*2)throw new IOException(UiText.t("Demasiados enlaces"));
                }
            }
        }
        String name=path.getFileName().toString();name=name.substring(0,name.length()-4);name=name.substring(0,Math.min(64,name.length()));
        return new NativeImport(new Saved(result,links,motors,name,new double[0]),dims,data.size(),t.getList("entities",Tag.TAG_COMPOUND).size(),skipped,Math.max(1,variants.size()),version);
    }
    private static ListTag optionalList(CompoundTag tag,String key,int type)throws IOException{if(!tag.contains(key))return new ListTag();if(!(tag.get(key) instanceof ListTag list)||(!list.isEmpty()&&list.getElementType()!=type))throw new IOException("Invalid list: "+key);return list;}
    private static Cell readCell(ListTag tag)throws IOException{if(tag.size()!=3)throw new IOException("Posición inválida");Cell p=new Cell(tag.getInt(0),tag.getInt(1),tag.getInt(2));if(!p.valid())throw new IOException("Posición fuera del taller");return p;}
    private static BlockState decodeState(CompoundTag t)throws IOException{
        ResourceLocation id=ResourceLocation.tryParse(t.getString("Name"));if(id==null||!BuiltInRegistries.BLOCK.containsKey(id))throw new IOException("Falta el bloque "+t.getString("Name"));
        Block b=BuiltInRegistries.BLOCK.get(id);BlockState state=b.defaultBlockState();if(state.isAir())throw new IOException("Estado de aire no válido");CompoundTag props=t.getCompound("Properties");
        for(String key:props.getAllKeys()){Property<?> p=b.getStateDefinition().getProperty(key);if(p==null)throw new IOException("Propiedad ausente: "+key);state=apply(state,p,props.getString(key));}return state;
    }
    private static <T extends Comparable<T>> BlockState apply(BlockState s,Property<T> p,String v)throws IOException{return s.setValue(p,p.getValue(v).orElseThrow(()->new IOException("Valor inválido: "+v)));}
    static String safeName(String name){String n=name.replaceAll("[^\\p{L}\\p{N}_-]+","_").replaceAll("^_+|_+$","");return n.isBlank()?"taller":n.substring(0,Math.min(48,n.length()));}
    static Path write(Path dir,String name,CompoundTag data)throws IOException{
        Files.createDirectories(dir);String base=safeName(name);Path target=dir.resolve(base+".nbt");for(int i=2;Files.exists(target);i++){if(i>9999)throw new IOException("Demasiados planos con este nombre");target=dir.resolve(base+"_"+i+".nbt");}
        Path tmp=Files.createTempFile(dir,".taller-",".tmp");try{NbtIo.writeCompressed(data,tmp);Files.move(tmp,target);return target;}finally{Files.deleteIfExists(tmp);}
    }
    private WorkshopFiles(){}
}
