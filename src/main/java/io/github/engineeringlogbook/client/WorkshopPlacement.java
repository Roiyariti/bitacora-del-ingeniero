package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.core.KineticPlacement;
import io.github.engineeringlogbook.core.KineticPlacement.*;
import io.github.engineeringlogbook.core.WorkshopCamera;
import io.github.engineeringlogbook.core.WorkshopDesign;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import java.lang.reflect.Method;
import java.util.*;

/** One placement decision is used for preview and commit. No live-world mutation. */
final class WorkshopPlacement {
    record Choice(Cell cell,BlockState state,Cell anchor,double ratio,boolean connected,boolean valid,String reason) {}
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    private static final String ROTATE="com.simibubi.create.content.kinetics.base.IRotate";
    private static final String COG="com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock";
    private static Class<?> rotate;private static Method rotationAxis,shaft,validCog,smallCog,largeCog;private static boolean initialized,warned;
    private static void init(){if(initialized)return;initialized=true;try{
        rotate=Class.forName(ROTATE);rotationAxis=rotate.getMethod("getRotationAxis",BlockState.class);
        shaft=rotate.getMethod("hasShaftTowards",LevelReader.class,net.minecraft.core.BlockPos.class,BlockState.class,Direction.class);
        Class<?> cog=Class.forName("com.simibubi.create.content.kinetics.simpleRelays.ICogWheel");smallCog=cog.getMethod("isSmallCog",BlockState.class);largeCog=cog.getMethod("isLargeCog",BlockState.class);
        validCog=Class.forName(COG).getMethod("isValidCogwheelPosition",boolean.class,LevelReader.class,net.minecraft.core.BlockPos.class,Direction.Axis.class);
    }catch(ReflectiveOperationException|LinkageError|RuntimeException ex){warn(ex);}}
    private static void warn(Throwable ex){if(!warned){warned=true;LOG.warn("Workshop: native placement helper unavailable for a block; using basic geometry",ex);}}
    private static Axis parse(String s){try{return Axis.valueOf(s.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException e){return null;}}
    static boolean plain(BlockState s){return s!=null&&Set.of("create:shaft","create:cogwheel","create:large_cogwheel").contains(WorkshopMechanics.id(s));}
    static Part basic(BlockState s){if(s==null)return new Part(Kind.OTHER,null);String id=WorkshopMechanics.id(s);
        Kind kind=switch(id){case "create:shaft","create:andesite_encased_shaft","create:brass_encased_shaft"->Kind.SHAFT;case "create:cogwheel","create:andesite_encased_cogwheel","create:brass_encased_cogwheel"->Kind.SMALL;case "create:large_cogwheel","create:andesite_encased_large_cogwheel","create:brass_encased_large_cogwheel"->Kind.LARGE;default->Kind.OTHER;};
        if(kind==Kind.OTHER){init();try{if(largeCog!=null&&Boolean.TRUE.equals(largeCog.invoke(null,s)))kind=Kind.LARGE;else if(smallCog!=null&&Boolean.TRUE.equals(smallCog.invoke(null,s)))kind=Kind.SMALL;}catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);}}
        return new Part(kind,parse(WorkshopMechanics.prop(s,"axis")));
    }
    private static Direction direction(Face f){return switch(f.axis()){case X->f.sign()>0?Direction.EAST:Direction.WEST;case Y->f.sign()>0?Direction.UP:Direction.DOWN;case Z->f.sign()>0?Direction.SOUTH:Direction.NORTH;};}
    static Axis axis(BlockState state){init();if(rotate!=null&&rotationAxis!=null&&rotate.isInstance(state.getBlock()))try{
        Object a=rotationAxis.invoke(state.getBlock(),state);if(a instanceof Direction.Axis d)return parse(d.name());
    }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);}return parse(WorkshopMechanics.prop(state,"axis"));}
    static boolean port(LevelReader level,Cell cell,BlockState state,Face face){
        // A virtual placement may not have a BE at its candidate position yet.
        if(WorkshopMechanics.belt(state))return Set.of("start","end","pulley").contains(WorkshopMechanics.prop(state,"part"))&&io.github.engineeringlogbook.core.BeltNetwork.shaft(WorkshopMechanics.prop(state,"facing"),WorkshopMechanics.prop(state,"slope"))==face.axis();
        if(level!=null){init();if(rotate!=null&&shaft!=null&&rotate.isInstance(state.getBlock()))try{
            return Boolean.TRUE.equals(shaft.invoke(state.getBlock(),level,WorkshopMechanics.pos(cell),state,direction(face)));
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);}}
        var b=basic(state);var parts=io.github.engineeringlogbook.core.CasingRules.parts(WorkshopMechanics.id(state));if(parts!=null)return b.axis()==face.axis()&&(!b.gear()||WorkshopMechanics.prop(state,face.sign()>0?"top_shaft":"bottom_shaft").equals("true"));return plain(state)&&b.kind()!=Kind.OTHER&&b.axis()==face.axis();
    }
    private static List<BlockState> orientations(BlockState state,Face face){
        LinkedHashSet<BlockState> states=new LinkedHashSet<>();
        String a=face.axis().name().toLowerCase(Locale.ROOT),d=direction(face).name().toLowerCase(Locale.ROOT),op=direction(face).getOpposite().name().toLowerCase(Locale.ROOT);
        BlockState oriented=WorkshopMechanics.with(WorkshopMechanics.with(state,"axis",a),"horizontal_axis",a);
        oriented=WorkshopMechanics.with(oriented,"facing",op);states.add(oriented);states.add(WorkshopMechanics.with(oriented,"facing",d));states.add(state);
        // Only enumerate orientation properties; never mutate powered/waterlogged/etc.
        for(String property:List.of("axis","horizontal_axis","facing","horizontal_facing","axis_along_first")){
            var previous=List.copyOf(states);
            for(BlockState s:previous)for(String value:switch(property){case "axis","horizontal_axis"->List.of("x","y","z");case "axis_along_first"->List.of("true","false");default->List.of("north","south","east","west","up","down");})states.add(WorkshopMechanics.with(s,property,value));
        }return List.copyOf(states);
    }
    static String rotationIssue(Map<Cell,BlockState> cells,LevelReader level,Cell cell,BlockState state){
        Map<Cell,BlockState> others=new HashMap<>(cells);others.remove(cell);return invalid(others,level,cell,state);
    }
    static String wheelIssue(Map<Cell,BlockState> cells,Cell cell,BlockState state){
        if(cell==null||!cell.valid())return "Fuera del taller";
        Set<Cell> target=Set.of(cell);
        if(WorkshopMechanics.sourceKind(state)==io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER){Axis a=axis(state);if(a==null)return "Rueda sin eje";target=io.github.engineeringlogbook.core.WheelSpace.footprint(cell,a);if(target.stream().anyMatch(p->!p.valid()))return "Rueda: necesita espacio 3×3";}
        for(Cell p:target)if(!p.equals(cell)&&cells.containsKey(p))return "Espacio de rueda ocupado";
        for(Cell q:target)for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){
            Cell p=WorkshopMechanics.offset(q,dx,dy,dz);if(p.equals(cell))continue;BlockState existing=cells.get(p);
            if(WorkshopMechanics.sourceKind(existing)==io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER){Axis a=axis(existing);if(a!=null&&io.github.engineeringlogbook.core.WheelSpace.footprint(p,a).contains(q))return "Espacio reservado por rueda hidráulica";}
        }
        return "";
    }
    private static String invalid(Map<Cell,BlockState> cells,LevelReader level,Cell cell,BlockState state){
        if(cell==null||!cell.valid())return "Fuera del taller";if(cells.containsKey(cell))return "Espacio ocupado";
        if(cells.size()>=WorkshopDesign.LIMIT)return "Límite de bloques";
        String wheel=wheelIssue(cells,cell,state);if(!wheel.isEmpty())return wheel;
        Part p=basic(state);if(!p.gear())return "";
        for(Axis a:Axis.values())for(int sign:new int[]{-1,1}){Cell q=KineticPlacement.offset(cell,a,sign);if(KineticPlacement.obstructs(cell,p,q,basic(cells.get(q))))return "Engranajes superpuestos";}
        init();if(level!=null&&validCog!=null&&p.axis()!=null)try{
            if(!Boolean.TRUE.equals(validCog.invoke(null,p.kind()==Kind.LARGE,level,WorkshopMechanics.pos(cell),Direction.Axis.valueOf(p.axis().name()))))return "Separación de engranajes no válida";
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);}
        return "";
    }
    private static Choice choice(Map<Cell,BlockState> cells,LevelReader level,Cell cell,BlockState state,Cell anchor,double ratio,boolean connected){
        String issue=invalid(cells,level,cell,state);
        if(issue.isEmpty()&&(WorkshopTopology.chain(state)||WorkshopTopology.gantry(state)))state=WorkshopTopology.candidate(cells,cell,state);
        return new Choice(cell,state,anchor,ratio,connected,issue.isEmpty(),issue);
    }
    private static double distance(WorkshopCamera camera,Cell p,double x,double y){var v=camera.project(p.x()+.5,p.y()+.5,p.z()+.5);return Math.hypot(v.x()-x,v.y()-y);}
    static List<Choice> choices(Map<Cell,BlockState> cells,LevelReader level,BlockState brush,WorkshopCamera camera,WorkshopCamera.Hit hit,Cell plane,double mx,double my,boolean smart){
        if(hit==null){return plane==null?List.of():List.of(choice(cells,level,plane,brush,null,0,false));}
        Cell anchor=hit.cell();BlockState base=cells.get(anchor);Face face=KineticPlacement.face(anchor,hit.adjacent());
        if(face==null||base==null)return List.of();
        if(!smart)return List.of(choice(cells,level,hit.adjacent(),brush,anchor,0,false));
        // Sail panels expand in the plane of the rotor, not along its rotation axis.
        if(WorkshopWindmill.sail(brush)){
            Cell windmillBearing=WorkshopWindmill.bearingForMember(cells,anchor);
            Axis normal=windmillBearing==null?null:WorkshopWindmill.axis(cells.get(windmillBearing));
            int sign=windmillBearing==null?1:WorkshopWindmill.direction(cells.get(windmillBearing));
            Cell seed=anchor;
            if(WorkshopWindmill.bearing(base)){
                Cell hub=WorkshopWindmill.hubForBearing(cells,anchor);
                if(hub!=null&&WorkshopWindmill.hub(cells.get(hub)))seed=hub;else return List.of(new Choice(anchor,brush,anchor,0,false,false,"Primero coloca el bloque de unión delante del molino"));
            }
            if(normal!=null){
                final Axis n=normal;BlockState panel=WorkshopMechanics.with(brush,"facing",WorkshopWindmill.facing(n,sign));
                LinkedHashMap<Cell,Choice> options=new LinkedHashMap<>();
                if(seed.equals(anchor)&&face.axis()!=n)options.put(hit.adjacent(),choice(cells,level,hit.adjacent(),panel,anchor,0,true));
                for(Axis a:Axis.values())if(a!=n)for(int d:new int[]{-1,1}){
                    Cell target=KineticPlacement.offset(seed,a,d);
                    options.putIfAbsent(target,choice(cells,level,target,panel,anchor,0,true));
                }
                List<Choice> ordered=new ArrayList<>(options.values());
                ordered.sort(Comparator.comparing((Choice c)->!c.valid()).thenComparingDouble(c->distance(camera,c.cell(),mx,my)));
                return List.copyOf(ordered);
            }
        }
        if(WorkshopWindmill.bearing(base)&&WorkshopWindmill.hub(brush)&&WorkshopWindmill.axis(base)!=null){
            Cell front=KineticPlacement.offset(anchor,WorkshopWindmill.axis(base),WorkshopWindmill.direction(base));
            if(!cells.containsKey(front))return List.of(choice(cells,level,front,brush,anchor,0,true));
        }
        if(WorkshopWindmill.bearing(brush)){
            BlockState oriented=WorkshopMechanics.with(brush,"facing",WorkshopWindmill.facing(face.axis(),-face.sign()));
            if(WorkshopWindmill.hub(base))return List.of(choice(cells,level,hit.adjacent(),oriented,anchor,0,true));
        }

        if(WorkshopMechanics.belt(base)&&WorkshopMechanics.id(brush).equals("create:shaft")&&WorkshopMechanics.prop(base,"part").equals("middle")&&axis(base)==face.axis()){
            if(WorkshopMechanics.belts(cells).stream().anyMatch(b->b.cells().contains(anchor)))return List.of(new Choice(anchor,WorkshopMechanics.with(base,"part","pulley"),anchor,1,true,true,""));
        }
        List<Choice> out=new ArrayList<>();Part from=basic(base),to=basic(brush);
        // Chain drive side connection, not a shaft port. Preserve shaft orientation by default.
        if(WorkshopTopology.chain(base)&&WorkshopTopology.chain(brush)){
            var c=WorkshopTopology.chainState(base);
            if(c!=null&&io.github.engineeringlogbook.core.TransmissionShape.accepts(c,face.axis())){
                for(Axis a:Axis.values())if(a!=face.axis()){
                    BlockState s=WorkshopMechanics.with(brush,"axis",WorkshopTopology.name(a));
                    s=WorkshopTopology.apply(s,new io.github.engineeringlogbook.core.TransmissionShape.Chain(a,face.axis(),face.sign()>0?"end":"start"));
                    Map<Cell,BlockState> copy=new LinkedHashMap<>(cells);copy.put(hit.adjacent(),s);
                    var normalized=WorkshopTopology.normalize(copy);
                    boolean connected=io.github.engineeringlogbook.core.TransmissionShape.connected(WorkshopTopology.chainState(normalized.get(anchor)),WorkshopTopology.chainState(normalized.get(hit.adjacent())),face.axis(),face.sign());
                    if(connected)out.add(choice(cells,level,hit.adjacent(),s,anchor,0,true));
                }
                out.sort(Comparator.comparing(cn->!WorkshopMechanics.prop(cn.state(),"axis").equals(WorkshopMechanics.prop(base,"axis"))));
            }
        }
        if(WorkshopTopology.gantry(base)&&WorkshopTopology.gantry(brush)&&WorkshopTopology.facingAxis(WorkshopMechanics.prop(base,"facing"))==face.axis())out.add(choice(cells,level,hit.adjacent(),WorkshopMechanics.with(brush,"facing",WorkshopMechanics.prop(base,"facing")),anchor,1,true));
        // A gear's broad face has useful edge sectors: center stacks axially; edge selects meshing.
        Face preferred=face;
        if(from.gear()&&to.gear()&&from.axis()==face.axis()){
            var point=camera.unproject(mx,my,hit.depth());double[] local={point.x()-anchor.x()-.5,point.y()-anchor.y()-.5,point.z()-anchor.z()-.5};
            double best=.22;for(Axis a:Axis.values())if(a!=face.axis()&&Math.abs(local[a.ordinal()])>best){best=Math.abs(local[a.ordinal()]);preferred=new Face(a,local[a.ordinal()]>0?1:-1);}
        }
        if(from.kind()!=Kind.OTHER&&to.kind()!=Kind.OTHER){
            List<Face> faces=new ArrayList<>();faces.add(preferred);if(!preferred.equals(face))faces.add(face);
            // Also expose both shaft ends as alternatives if the side of a thin shaft is pointed at.
            if(from.kind()==Kind.SHAFT&&from.axis()!=null){for(int sign:new int[]{-1,1}){Face f=new Face(from.axis(),sign);if(!faces.contains(f))faces.add(f);}}
            for(Face f:faces){List<Candidate> candidates=new ArrayList<>(KineticPlacement.candidates(anchor,from,f,to.kind()));candidates.sort(Comparator.comparingDouble(c->distance(camera,c.cell(),mx,my)));
                for(Candidate c:candidates){BlockState s=WorkshopMechanics.with(brush,"axis",c.axis().name().toLowerCase(Locale.ROOT));Face axial=KineticPlacement.face(anchor,c.cell());
                    if(axial!=null&&from.axis()==axial.axis()&&c.axis()==axial.axis()&&(!port(level,anchor,base,axial)||!port(level,c.cell(),s,new Face(axial.axis(),-axial.sign()))))continue;
                    Choice next=choice(cells,level,c.cell(),s,anchor,c.ratio(),true);if(!out.contains(next))out.add(next);}}
        }
        // Speed controller geometry is special: its large cog is immediately above, perpendicular to horizontal shaft.
        if(face.axis()==Axis.Y){
            if(WorkshopMechanics.id(base).equals("create:rotation_speed_controller")&&face.sign()>0&&to.kind()==Kind.LARGE){Axis a=parse(WorkshopMechanics.prop(base,"horizontal_axis"));if(a!=null&&a!=Axis.Y){Axis cogAxis=a==Axis.X?Axis.Z:Axis.X;out.add(choice(cells,level,hit.adjacent(),WorkshopMechanics.with(brush,"axis",WorkshopTopology.name(cogAxis)),anchor,0,true));}}
            if(from.kind()==Kind.LARGE&&face.sign()<0&&WorkshopMechanics.id(brush).equals("create:rotation_speed_controller")&&from.axis()!=null&&from.axis()!=Axis.Y){Axis a=from.axis()==Axis.X?Axis.Z:Axis.X;out.add(choice(cells,level,hit.adjacent(),WorkshopMechanics.with(brush,"horizontal_axis",WorkshopTopology.name(a)),anchor,0,true));}
        }
        // Native IRRotate ports for other Create machines (motor, gearbox, fan, etc.).
        if(out.stream().noneMatch(c->c.cell().equals(hit.adjacent())&&c.connected())&&port(level,anchor,base,face))for(BlockState s:orientations(brush,face)){
            if(port(level,hit.adjacent(),s,new Face(face.axis(),-face.sign()))){Choice next=choice(cells,level,hit.adjacent(),s,anchor,0,true);if(!out.contains(next))out.add(next);break;}}
        // For ordinary placement, orient along the pointed face rather than the previous unrelated brush axis.
        BlockState fallback=brush;Axis a=axis(brush);
        if(a!=null&&!WorkshopMechanics.prop(brush,"axis").isEmpty())fallback=WorkshopMechanics.with(brush,"axis",face.axis().name().toLowerCase(Locale.ROOT));
        if(out.isEmpty())out.add(choice(cells,level,hit.adjacent(),fallback,anchor,0,false));
        // Keep a genuinely manual fallback when every suggested connection is invalid.
        else if(out.stream().noneMatch(c->c.valid()))out.add(choice(cells,level,hit.adjacent(),fallback,anchor,0,false));
        // Valid connected placements first. Invalid alternatives remain visible if all are blocked.
        out.sort(Comparator.comparing((Choice c)->!c.valid()));return List.copyOf(out);
    }
    private WorkshopPlacement(){}
}
