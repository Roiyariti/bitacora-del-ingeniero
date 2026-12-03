package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.KineticPreviewGraph;
import io.github.engineeringlogbook.core.PowerSources;
import io.github.engineeringlogbook.core.BeltNetwork;
import io.github.engineeringlogbook.core.KineticPlacement;
import io.github.engineeringlogbook.core.TransmissionShape;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.lang.reflect.Method;
import java.util.*;

/** Client-only bridge. Never invokes server propagation or live-world ticks. */
final class WorkshopMechanics {
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    private static final String KINETIC="com.simibubi.create.content.kinetics.base.KineticBlockEntity";
    record Belt(List<Cell> cells) {}
    static String id(BlockState s){return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();}
    static String prop(BlockState s,String name){for(Property<?> p:s.getProperties())if(p.getName().equals(name))return value(s,p);return "";}
    private static <T extends Comparable<T>> String value(BlockState s,Property<T> p){return p.getName(s.getValue(p));}
    static BlockState with(BlockState s,String name,String value){for(Property<?> p:s.getProperties())if(p.getName().equals(name))return set(s,p,value);return s;}
    private static <T extends Comparable<T>> BlockState set(BlockState s,Property<T> p,String value){return p.getValue(value).map(v->s.setValue(p,v)).orElse(s);}
    static Cell offset(Cell p,int x,int y,int z){return new Cell(p.x()+x,p.y()+y,p.z()+z);}
    static BlockPos pos(Cell p){return new BlockPos(p.x(),p.y(),p.z());}
    static boolean belt(BlockState s){return s!=null&&id(s).equals("create:belt");}
    private static Class<?> crankBlock;
    private static boolean crankLookedUp;
    private static final Map<String,Boolean> extensionGenerators=new HashMap<>();
    private static boolean extensionGenerator(BlockState s){String key=id(s);if(key.startsWith("create:")||key.startsWith("minecraft:"))return false;
        return extensionGenerators.computeIfAbsent(key,k->{try{Object type=s.getBlock().getClass().getMethod("getBlockEntityClass").invoke(s.getBlock());return type instanceof Class<?> c&&Class.forName("com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity").isAssignableFrom(c);}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return false;}});
    }
    static PowerSources.Kind sourceKind(BlockState s){
        if(s==null)return PowerSources.Kind.OTHER;
        return switch(id(s)){
            case "create:creative_motor"->PowerSources.Kind.MOTOR;
            case "create:water_wheel"->PowerSources.Kind.WATER;
            case "create:large_water_wheel"->PowerSources.Kind.LARGE_WATER;
            case "create:hand_crank"->PowerSources.Kind.CRANK;
            case "create:windmill_bearing"->PowerSources.Kind.WINDMILL;
            case "create:steam_engine"->PowerSources.Kind.STEAM;
            default->{if(!crankLookedUp){crankLookedUp=true;try{crankBlock=Class.forName("com.simibubi.create.content.kinetics.crank.HandCrankBlock");}catch(ReflectiveOperationException|LinkageError ignored){}}yield crankBlock!=null&&crankBlock.isInstance(s.getBlock())?PowerSources.Kind.CRANK:extensionGenerator(s)?PowerSources.Kind.CUSTOM:PowerSources.Kind.OTHER;}
        };
    }
    static boolean source(BlockState s){return sourceKind(s)!=PowerSources.Kind.OTHER;}
    static int crankRpm(BlockState s){try{return Math.max(1,Math.min(256,((Number)s.getBlock().getClass().getMethod("getRotationSpeed").invoke(s.getBlock())).intValue()));}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return 32;}}
    static boolean controller(BlockState s){return s!=null&&id(s).equals("create:rotation_speed_controller");}
    static boolean configurable(BlockState s){return source(s)||controller(s);}
    private static boolean controllerPair(Cell a,BlockState sa,Cell b,BlockState sb){
        if(!controller(sa))return controller(sb)&&controllerPair(b,sb,a,sa);
        var gear=WorkshopPlacement.basic(sb);String axis=prop(sa,"horizontal_axis");
        return b.equals(offset(a,0,1,0))&&gear.kind()==KineticPlacement.Kind.LARGE&&gear.axis()!=null&&gear.axis()!=KineticPlacement.Axis.Y&&!gear.axis().name().equalsIgnoreCase(axis);
    }
    static boolean interactable(BlockState s){return s!=null&&(source(s)||controller(s)||io.github.engineeringlogbook.core.WorkshopInspection.action(id(s),false,false,false,false,!prop(s,"powered").isEmpty())==io.github.engineeringlogbook.core.WorkshopInspection.Action.SWITCH);}
    static boolean powered(Map<Cell,BlockState> cells,Cell p){
        for(int[] d:new int[][]{{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}}){
            BlockState s=cells.get(offset(p,d[0],d[1],d[2]));
            if(s!=null&&(id(s).equals("minecraft:redstone_block")||id(s).equals("minecraft:lever")&&prop(s,"powered").equals("true")))return true;
        }return false;
    }
    static Map<Cell,BlockState> states(Map<Cell,BlockState> cells){
        Map<Cell,BlockState> result=WorkshopTopology.normalize(cells);
        cells.forEach((p,s)->{String id=id(s);if(Set.of("create:clutch","create:gearshift","create:adjustable_chain_gearshift","create:gantry_shaft").contains(id))result.put(p,with(result.get(p),"powered",Boolean.toString(powered(cells,p)||prop(s,"powered").equals("true"))));});
        WorkshopSteam.normalize(result);return result;
    }
    static BlockState rotate(BlockState s){
        String axis=prop(s,"axis");if(!axis.isEmpty()){
            BlockState next=with(s,"axis",axis.equals("x")?"z":axis.equals("z")?"y":"x");if(!next.equals(s))return next;
        }
        String facing=prop(s,"facing");if(!facing.isEmpty()){
            String next=switch(facing){case "north"->"east";case "east"->"south";case "south"->"west";case "west"->"up";case "up"->"down";default->"north";};
            for(int i=0;i<6;i++){BlockState rotated=with(s,"facing",next);if(!rotated.equals(s))return rotated;next=switch(next){case "north"->"east";case "east"->"south";case "south"->"west";case "west"->"up";case "up"->"down";default->"north";};}
        }
        return s.rotate(Rotation.CLOCKWISE_90);
    }
    static String orientation(BlockState s){String axis=prop(s,"axis"),facing=prop(s,"facing");return !axis.isEmpty()?axis.toUpperCase(Locale.ROOT):!facing.isEmpty()?facing:s.toString();}
    static List<Belt> belts(Map<Cell,BlockState> cells){
        List<Belt> out=new ArrayList<>();
        for(var e:cells.entrySet()){
            BlockState s=e.getValue();if(!belt(s)||!prop(s,"part").equals("start"))continue;
            String facing=prop(s,"facing"),slope=prop(s,"slope");int x=facing.equals("east")?1:facing.equals("west")?-1:0,z=facing.equals("south")?1:facing.equals("north")?-1:0;
            if(x==0&&z==0)continue;
            int y=slope.equals("upward")?1:slope.equals("downward")?-1:0;
            if(slope.equals("vertical")){y=x+z;x=z=0;}else if(!Set.of("horizontal","upward","downward").contains(slope))continue;
            List<Cell> line=new ArrayList<>();line.add(e.getKey());
            for(int i=1;i<32;i++){Cell p=offset(e.getKey(),x*i,y*i,z*i);BlockState n=cells.get(p);
                if(!belt(n)||!prop(n,"facing").equals(facing)||!prop(n,"slope").equals(slope))break;
                String part=prop(n,"part");if(part.equals("start"))break;line.add(p);
                if(part.equals("end")){out.add(new Belt(List.copyOf(line)));break;}
                if(!part.equals("middle")&&!part.equals("pulley"))break;
            }
        }return out;
    }
    static Map<Cell,BeltNetwork.Segment> beltSegments(Map<Cell,BlockState> cells){
        Map<Cell,BeltNetwork.Segment> result=new HashMap<>();
        for(Belt belt:belts(cells))for(Cell p:belt.cells()){
            BlockState s=cells.get(p);String part=prop(s,"part");
            result.put(p,new BeltNetwork.Segment(belt.cells().getFirst(),BeltNetwork.shaft(prop(s,"facing"),prop(s,"slope")),Set.of("start","end","pulley").contains(part)));
        }return result;
    }
    private static void edge(Map<Cell,List<KineticPreviewGraph.Edge>> graph,Cell a,Cell b,double ratio){
        if(a.equals(b)||!Double.isFinite(ratio)||ratio==0)return;
        graph.get(a).add(new KineticPreviewGraph.Edge(b,ratio));
        graph.get(b).add(new KineticPreviewGraph.Edge(a,1/ratio));
    }
    Map<Cell,List<Cell>> axialPhaseLinks(Map<Cell,BlockState> cells,Map<Cell,BlockEntity> entities){
        Map<Cell,List<Cell>> out=new HashMap<>();
        for(var e:connections.entrySet()){Cell a=e.getKey();BlockState sa=cells.get(a);if(sa==null||!phaseRelay(sa)||entities.get(a)==null)continue;
            for(var edge:e.getValue()){Cell b=edge.to();BlockState sb=cells.get(b);var f=KineticPlacement.face(a,b);if(sb==null||!phaseRelay(sb)||f==null||Math.abs(edge.ratio()-1)>1e-6||WorkshopPlacement.axis(sa)!=f.axis()||WorkshopPlacement.axis(sb)!=f.axis())continue;
                var level=entities.get(a).getLevel();if(WorkshopPlacement.port(level,a,sa,f)&&WorkshopPlacement.port(level,b,sb,new KineticPlacement.Face(f.axis(),-f.sign())))out.computeIfAbsent(a,k->new ArrayList<>()).add(b);
            }
        }return out;
    }
    private static boolean phaseRelay(BlockState s){return WorkshopPlacement.plain(s)||io.github.engineeringlogbook.core.CasingRules.parts(id(s))!=null||source(s)||controller(s);}
    Map<Cell,Double> renderSpeeds(KineticPreviewGraph.Result result,Map<Cell,BlockEntity> entities){Map<Cell,Double> out=new HashMap<>(result.rpm());if(kinetic!=null)try{var method=kinetic.getMethod("getTheoreticalSpeed");for(var e:entities.entrySet())if(kinetic.isInstance(e.getValue()))out.put(e.getKey(),((Number)method.invoke(e.getValue())).doubleValue());}catch(ReflectiveOperationException|RuntimeException e){warn("render speed",e);}return Map.copyOf(out);}
    private Class<?> kinetic;private Method modifier,setSpeed,neighbours;private boolean failed;
    private Map<Cell,List<KineticPreviewGraph.Edge>> connections=Map.of();
    private Set<io.github.engineeringlogbook.core.WorkshopDesign.Link> virtualChains=Set.of();
    List<KineticPreviewGraph.Edge> links(Cell p){return connections.getOrDefault(p,List.of());}
    int connectionCount(){return connections.values().stream().mapToInt(List::size).sum()/2;}
    private Map<Cell,io.github.engineeringlogbook.core.KineticNetworks.Network> networks=Map.of();
    private Map<Cell,Cell> steamOutputs=Map.of();
    private Set<String> unsupportedGenerators=Set.of();
    private int activeRegulators,unresolvedRegulators,customGenerators;
    int customCount(){return customGenerators;}
    String regulatorDiagnostics(){return activeRegulators+" activos / "+unresolvedRegulators+" sin entrada o pendientes";}
    String generatorDiagnostics(){return unsupportedGenerators.isEmpty()?"ninguno detectado":String.join(", ",new TreeSet<>(unsupportedGenerators));}
    Cell output(Cell p){return steamOutputs.getOrDefault(p,p);}
    int steamCount(){return steamOutputs.size();}
    io.github.engineeringlogbook.core.KineticNetworks.Network network(Cell p){return networks.get(p);}
    int networkCount(){return (int)networks.values().stream().distinct().count();}
    void clearConnections(){connections=Map.of();networks=Map.of();steamOutputs=Map.of();unsupportedGenerators=Set.of();activeRegulators=unresolvedRegulators=customGenerators=0;}
    private boolean init(){if(failed)return false;if(kinetic!=null&&modifier!=null&&setSpeed!=null)return true;
        try{kinetic=Class.forName(KINETIC);setSpeed=kinetic.getMethod("setSpeed",float.class);
            modifier=Class.forName("com.simibubi.create.content.kinetics.RotationPropagator").getDeclaredMethod("getRotationSpeedModifier",kinetic,kinetic);
            if(!modifier.trySetAccessible())throw new IllegalAccessException("rotation modifier");
            neighbours=Class.forName("com.simibubi.create.content.kinetics.RotationPropagator").getDeclaredMethod("getPotentialNeighbourLocations",kinetic);
            if(!neighbours.trySetAccessible())neighbours=null;
            return true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){failed=true;LOG.warn("Workshop native kinetic bridge unavailable",e);return false;}}
    boolean available(){return init();}
    private final Set<String> logged=new HashSet<>();
    private void warn(String key,Throwable e){if(logged.add(key))LOG.warn("Workshop kinetic preview: {}",key,e);}
    void configureBelts(Map<Cell,BlockState> cells,Map<Cell,BlockEntity> entities){
        for(Belt belt:belts(cells)){
            List<Cell> line=belt.cells();
            for(int i=0;i<line.size();i++){
                BlockEntity be=entities.get(line.get(i));if(be==null)continue;
                try{Class<?> type=be.getClass();type.getMethod("setController",BlockPos.class).invoke(be,pos(line.getFirst()));
                    type.getField("beltLength").setInt(be,line.size());type.getField("index").setInt(be,i);
                }catch(ReflectiveOperationException|RuntimeException|LinkageError e){warn("belt controller",e);}
            }
        }
    }
    static boolean conveyor(BlockState s){return s!=null&&id(s).equals("create:chain_conveyor");}
    @SuppressWarnings("unchecked") void configureChains(Set<io.github.engineeringlogbook.core.WorkshopDesign.Link> links,Map<Cell,BlockEntity> entities){
        virtualChains=Set.copyOf(links);
        for(var be:entities.values())if(conveyor(be.getBlockState()))try{((Set<?>)be.getClass().getField("connections").get(be)).clear();}catch(ReflectiveOperationException|RuntimeException|LinkageError e){warn("clear chain links",e);}
        for(var link:links)for(Cell a:List.of(link.a(),link.b())){Cell b=link.other(a);BlockEntity be=entities.get(a);if(be==null||!conveyor(be.getBlockState())||!entities.containsKey(b)||!conveyor(entities.get(b).getBlockState()))continue;
            try{Set<BlockPos> offsets=(Set<BlockPos>)be.getClass().getField("connections").get(be);offsets.add(pos(b).subtract(pos(a)));}catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn("chain conveyor link",ex);}}
    }
    void refreshChains(Map<Cell,BlockEntity> entities){for(var be:entities.values())if(conveyor(be.getBlockState()))try{be.getClass().getMethod("prepareStats").invoke(be);}catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn("chain conveyor geometry",ex);}}
    // Native split shaft ratio is relative to its upstream source. In a graph without
    // a source BE, use the positive port as reference; opposite ports invert when powered.
    private static int portSign(BlockState s,Cell a,Cell b){
        var face=KineticPlacement.face(a,b);
        if(id(s).equals("create:gearbox")&&face!=null)return TransmissionShape.gearboxPort(WorkshopTopology.axis(prop(s,"axis")),face.axis(),face.sign());
        if(!id(s).equals("create:gearshift")||!prop(s,"powered").equals("true"))return 1;
        int delta=switch(prop(s,"axis")){case "x"->b.x()-a.x();case "y"->b.y()-a.y();case "z"->b.z()-a.z();default->0;};return delta<0?-1:1;
    }
    static Object kineticConfig(String name){try{Object server=Class.forName("com.simibubi.create.infrastructure.config.AllConfigs").getMethod("server").invoke(null);Object k=server.getClass().getField("kinetics").get(server);Object value=k.getClass().getField(name).get(k);return value.getClass().getMethod("get").invoke(value);}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return null;}}
    private boolean enforceStress=true;
    void enforceStress(boolean value){enforceStress=value;}
    int overloadedCount(){return (int)networks.values().stream().distinct().filter(io.github.engineeringlogbook.core.KineticNetworks.Network::overloaded).count();}
    private boolean clutch(BlockState s){return id(s).equals("create:clutch")&&prop(s,"powered").equals("true");}
    KineticPreviewGraph.Result solve(Map<Cell,BlockState> cells,Map<Cell,BlockEntity> entities,boolean running,int sourceRpm,Map<Cell,Integer> motorSpeeds){
        Map<Cell,List<KineticPreviewGraph.Edge>> graph=new LinkedHashMap<>();Map<Cell,Double> sources=new HashMap<>();
        List<io.github.engineeringlogbook.core.RegulatedNetwork.Regulator> regulators=new ArrayList<>();
        clearConnections();if(!init())return KineticPreviewGraph.solve(graph,sources,256);
        entities.forEach((p,be)->{if(kinetic.isInstance(be))graph.put(p,new ArrayList<>());});
        Set<String> unhandled=new TreeSet<>();try{Class<?> generator=Class.forName("com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity");entities.forEach((p,be)->{BlockState s=cells.get(p);if(generator.isInstance(be)&&!source(s)&&!Set.of("create:powered_shaft","create:mechanical_bearing","create:clockwork_bearing").contains(id(s)))unhandled.add(id(s));});}catch(ReflectiveOperationException|LinkageError e){warn("generator discovery",e);}unsupportedGenerators=Set.copyOf(unhandled);
        for(var be:entities.values())if(kinetic.isInstance(be))try{kinetic.getField("source").set(be,null);setSpeed.invoke(be,0f);}catch(ReflectiveOperationException|RuntimeException ex){warn("reset virtual source",ex);}
        Map<Cell,Cell> steam=WorkshopSteam.links(cells);Map<Cell,Cell> outputs=new HashMap<>();steam.forEach((shaft,engine)->{if(graph.containsKey(shaft)&&id(cells.get(shaft)).equals("create:powered_shaft"))outputs.put(engine,shaft);});steamOutputs=Map.copyOf(outputs);
        var windmills=WorkshopWindmill.scan(cells);int windmillPerRpm=WorkshopWindmill.perRpm();
        Map<Cell,Set<Cell>> possible=new HashMap<>();
        Map<Cell,BeltNetwork.Segment> beltSegments=beltSegments(cells);
        for(Cell a:graph.keySet()){
            Set<Cell> near=new HashSet<>();possible.put(a,near);
            for(var direction:net.minecraft.core.Direction.values())near.add(offset(a,direction.getStepX(),direction.getStepY(),direction.getStepZ()));
            if(neighbours!=null)try{
                if(neighbours.invoke(null,entities.get(a)) instanceof Iterable<?> list)for(Object p:list)if(p instanceof BlockPos b)near.add(new Cell(b.getX(),b.getY(),b.getZ()));
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn("native propagation locations",ex);}
            var part=WorkshopPlacement.basic(cells.get(a));
            if(part.gear())for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
                Cell b=offset(a,x,y,z);if(graph.containsKey(b)&&KineticPlacement.ratio(a,part,b,WorkshopPlacement.basic(cells.get(b)))!=0)near.add(b);
            }
        }
        for(var link:virtualChains)if(graph.containsKey(link.a())&&graph.containsKey(link.b())&&conveyor(cells.get(link.a()))&&conveyor(cells.get(link.b()))){possible.get(link.a()).add(link.b());possible.get(link.b()).add(link.a());}
        // Symmetrize locations: extension blocks may advertise a connection from one side only.
        for(Cell a:graph.keySet())for(Cell b:List.copyOf(possible.get(a)))if(graph.containsKey(b))possible.get(b).add(a);
        Map<Cell,Integer> order=new HashMap<>();int ordinal=0;for(Cell p:graph.keySet())order.put(p,ordinal++);
        for(Cell a:graph.keySet()){
            BlockState sa=cells.get(a);
            var kind=sourceKind(sa);if(kind==PowerSources.Kind.CUSTOM)customGenerators++;
            int setting=PowerSources.normalize(kind,motorSpeeds.getOrDefault(a,PowerSources.initial(kind,sourceRpm)),kind==PowerSources.Kind.CRANK?crankRpm(sa):32);
            int drive=running?setting:0;
            if(kind==PowerSources.Kind.WINDMILL){var rotor=windmills.get(a);drive=running&&rotor!=null?rotor.rpm(setting,windmillPerRpm):0;}
            BlockEntity driver=entities.get(a);
            if(controller(sa)){int target=motorSpeeds.getOrDefault(a,16);Cell gear=offset(a,0,1,0);if(graph.containsKey(gear)&&controllerPair(a,sa,gear,cells.get(gear)))regulators.add(new io.github.engineeringlogbook.core.RegulatedNetwork.Regulator(a,gear,target));
                try{Object behaviour=driver.getClass().getField("targetSpeed").get(driver);behaviour.getClass().getField("value").setInt(behaviour,target);driver.getClass().getMethod("updateBracket").invoke(driver);}catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn("speed controller preview",ex);}}

            Cell engine=steam.get(a);if(engine!=null&&id(sa).equals("create:powered_shaft")){int v=PowerSources.normalize(PowerSources.Kind.STEAM,motorSpeeds.getOrDefault(engine,48),32);int steamDrive=running?v:0;try{WorkshopSteam.configure(driver,engine,cells.get(engine),steamDrive);if(steamDrive!=0)sources.put(a,(double)steamDrive);}catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn("virtual steam output",ex);}}
            try{
                switch(kind){
                    case MOTOR->{Object behaviour=driver.getClass().getField("generatedSpeed").get(driver);behaviour.getClass().getField("value").setInt(behaviour,setting);}
                    case WATER,LARGE_WATER->driver.getClass().getField("flowScore").setInt(driver,Integer.signum(drive));
                    case CRANK->{driver.getClass().getField("inUse").setInt(driver,drive==0?0:10);driver.getClass().getField("backwards").setBoolean(driver,drive<0);}
                    default->{}
                }
            }catch(ReflectiveOperationException|RuntimeException|LinkageError e){warn("virtual source setting "+id(sa),e);}
            if(drive!=0&&kind!=PowerSources.Kind.STEAM){double oriented=drive;if(kind==PowerSources.Kind.MOTOR||kind==PowerSources.Kind.CRANK||kind==PowerSources.Kind.CUSTOM)oriented*=Set.of("west","north","down").contains(prop(sa,"facing"))?-1:1;sources.put(a,oriented);}
            if(clutch(sa))continue;
            for(Cell b:possible.get(a)){
                if(!graph.containsKey(b)||order.get(b)<=order.get(a)||clutch(cells.get(b)))continue;
                if(controllerPair(a,sa,b,cells.get(b)))continue;
                // Internal belt edges are assembled below. Distinct belts may share a shaft
                // through adjacent end/pulley segments, just as Create.hasShaftTowards permits.
                if(belt(sa)&&belt(cells.get(b))){
                    if(BeltNetwork.axial(a,beltSegments.get(a),b,beltSegments.get(b)))edge(graph,a,b,1);
                    continue;
                }
                double ratio=0;var from=WorkshopPlacement.basic(sa);var to=WorkshopPlacement.basic(cells.get(b));
                try{float f=((Number)modifier.invoke(null,entities.get(a),entities.get(b))).floatValue();
                    if(f!=0)ratio=f;
                    else{float reverse=((Number)modifier.invoke(null,entities.get(b),entities.get(a))).floatValue();if(reverse!=0)ratio=1d/reverse;}
                }catch(ReflectiveOperationException|RuntimeException|LinkageError e){warn("native connection "+id(sa),e);}
                // Ordinary unencased gears/shafts have deterministic geometry even if a virtual BE lacks data.
                if(WorkshopPlacement.plain(sa)&&WorkshopPlacement.plain(cells.get(b)))ratio=KineticPlacement.ratio(a,from,b,to);
                else if(ratio==0&&(io.github.engineeringlogbook.core.CasingRules.parts(id(sa))!=null||io.github.engineeringlogbook.core.CasingRules.parts(id(cells.get(b)))!=null)){
                    var f=KineticPlacement.face(a,b);if(f!=null&&WorkshopPlacement.port(entities.get(a).getLevel(),a,sa,f)&&WorkshopPlacement.port(entities.get(b).getLevel(),b,cells.get(b),new KineticPlacement.Face(f.axis(),-f.sign())))ratio=1;
                    else if(from.gear()&&to.gear()&&(f==null||f.axis()!=from.axis()||f.axis()!=to.axis()))ratio=KineticPlacement.ratio(a,from,b,to);
                }
                if(ratio==0&&(source(sa)||source(cells.get(b))||controller(sa)||controller(cells.get(b)))){var f=KineticPlacement.face(a,b);if(f!=null&&WorkshopPlacement.port(entities.get(a).getLevel(),a,sa,f)&&WorkshopPlacement.port(entities.get(b).getLevel(),b,cells.get(b),new KineticPlacement.Face(f.axis(),-f.sign())))ratio=1;}
                var ca=WorkshopTopology.chainState(sa);var cb=WorkshopTopology.chainState(cells.get(b));var face=KineticPlacement.face(a,b);
                if(ca!=null&&cb!=null&&face!=null&&TransmissionShape.connected(ca,cb,face.axis(),face.sign())){
                    double ma=id(sa).equals("create:adjustable_chain_gearshift")?TransmissionShape.chainModifier(prop(sa,"powered").equals("true")?15:0):1;
                    BlockState sb=cells.get(b);double mb=id(sb).equals("create:adjustable_chain_gearshift")?TransmissionShape.chainModifier(prop(sb,"powered").equals("true")?15:0):1;
                    ratio=ma/mb;
                }
                if(conveyor(sa)&&conveyor(cells.get(b))&&virtualChains.contains(new io.github.engineeringlogbook.core.WorkshopDesign.Link(a,b)))ratio=1;
                // Native external ports remain authoritative; additionally validate that a belt
                // segment belongs to a complete path and actually contains a pulley.
                if(belt(sa)||belt(cells.get(b))){
                    boolean first=belt(sa);Cell beltCell=first?a:b,other=first?b:a;
                    var f=KineticPlacement.face(beltCell,other);
                    if(!BeltNetwork.port(beltSegments.get(beltCell),f))ratio=0;
                    else if(ratio==0&&WorkshopPlacement.port(entities.get(other).getLevel(),other,cells.get(other),new KineticPlacement.Face(f.axis(),-f.sign())))ratio=1;
                }
                if(ratio!=0)edge(graph,a,b,ratio*portSign(sa,a,b)*portSign(cells.get(b),b,a));
            }
        }
        for(Belt belt:belts(cells))for(int i=1;i<belt.cells().size();i++){
            Cell a=belt.cells().get(i-1),b=belt.cells().get(i);if(graph.containsKey(a)&&graph.containsKey(b))edge(graph,a,b,1);
        }
        Object max=kineticConfig("maxRotationSpeed");var regulated=io.github.engineeringlogbook.core.RegulatedNetwork.solve(graph,sources,regulators,max instanceof Number n?Math.max(1,n.doubleValue()):256);
        graph.clear();graph.putAll(regulated.graph());connections=regulated.graph();activeRegulators=regulated.active();unresolvedRegulators=regulated.unresolved();var result=regulated.motion();
        Map<Cell,Double> impacts=new HashMap<>(),capacities=new HashMap<>();
        try{Class<?> stress=Class.forName("com.simibubi.create.api.stress.BlockStressValues");var impact=stress.getMethod("getImpact",net.minecraft.world.level.block.Block.class);var capacity=stress.getMethod("getCapacity",net.minecraft.world.level.block.Block.class);
            for(Cell p:graph.keySet()){try{double i=((Number)impact.invoke(null,cells.get(p).getBlock())).doubleValue();if(Double.isFinite(i)&&i>=0)impacts.put(p,i);if(sources.containsKey(p)){double c=steam.containsKey(p)?((Number)entities.get(p).getClass().getMethod("calculateAddedStressCapacity").invoke(entities.get(p))).doubleValue():((Number)capacity.invoke(null,cells.get(p).getBlock())).doubleValue();if(Double.isFinite(c)&&c>0)capacities.put(p,c);}}catch(ReflectiveOperationException|RuntimeException e){warn("stress value",e);}}
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){warn("stress API",e);}
        networks=io.github.engineeringlogbook.core.KineticNetworks.inspect(graph,result.rpm(),result.conflicts(),sources,impacts,capacities);
        var effectiveRpm=PowerSources.stopOverloaded(result.rpm(),networks,enforceStress&&!Boolean.TRUE.equals(kineticConfig("disableStress")));
        var operating=new KineticPreviewGraph.Result(effectiveRpm,result.conflicts());
        operating.rpm().forEach((p,rpm)->{try{setSpeed.invoke(entities.get(p),rpm.floatValue());}catch(ReflectiveOperationException|RuntimeException|LinkageError e){warn("setSpeed",e);}});
        // Supply upstream positions to directional renderers without invoking attachKinetics or world ticks.
        Set<Cell> seen=new HashSet<>();ArrayDeque<Cell> queue=new ArrayDeque<>();
        for(Cell p:sources.keySet())if(Math.abs(operating.rpm().getOrDefault(p,0d))>.001&&seen.add(p))queue.add(p);
        while(!queue.isEmpty()){Cell a=queue.remove();for(var link:graph.getOrDefault(a,List.of())){Cell b=link.to();if(Math.abs(operating.rpm().getOrDefault(b,0d))<.001||!seen.add(b))continue;queue.add(b);
            try{kinetic.getField("source").set(entities.get(b),pos(a));if(id(cells.get(b)).equals("create:gearbox")||id(cells.get(b)).equals("create:gearshift"))setSpeed.invoke(entities.get(b),(float)(operating.rpm().get(b)*portSign(cells.get(b),b,a)));}catch(ReflectiveOperationException|RuntimeException ex){warn("virtual source",ex);}}}
        return operating;
    }
}
