package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import com.mojang.logging.LogUtils;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.RandomSource;
import io.github.engineeringlogbook.core.KineticPreviewGraph;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import java.util.*;

/** Isolated, unticked Ponder level. No block or entity is added to the live world. */
final class WorkshopPreview {
    private static final org.slf4j.Logger LOG=LogUtils.getLogger();
    private Level virtual, owner;
    private Map<Cell,BlockState> snapshot=Map.of();
    private Set<io.github.engineeringlogbook.core.WorkshopDesign.Link> chainLinks=Set.of();
    private final Set<Cell> fallbackErrors=new HashSet<>();
    private final Set<Cell> staticErrors=new HashSet<>(),entityErrors=new HashSet<>(),dataErrors=new HashSet<>();
    private final Map<Cell,BlockEntity> entities=new HashMap<>();
    private final Set<String> logged=new HashSet<>();
    private boolean invalid=true, ponderUnavailable, running=true, worldModels=true, stressEnabled=true;
    private int rpm=32;
    private Map<Cell,Integer> motorSpeeds=Map.of();
    private Map<Cell,Double> phaseSpeeds=Map.of();
    private Map<Cell,io.github.engineeringlogbook.core.WindmillAssembly.Rotor> windmills=Map.of(),rotorMembers=Map.of();
    io.github.engineeringlogbook.core.WindmillAssembly.Rotor windmill(Cell p){return windmills.get(p);}
    Cell rotorBearing(Cell p){var r=rotorMembers.get(p);return r==null?null:r.bearing();}
    boolean rotorMember(Cell p){return rotorMembers.containsKey(p);}
    Cell interactionTarget(io.github.engineeringlogbook.core.WorkshopCamera camera,double x,double y,Map<Cell,BlockState> shown){
        Map<Cell,BlockState> fixed=new LinkedHashMap<>(shown);
        for(var r:windmills.values())if(r.valid()&&motorSpeeds.getOrDefault(r.bearing(),0)!=0)r.members().forEach(fixed::remove);
        Map<Cell,Cell> owners=new LinkedHashMap<>();fixed.keySet().forEach(p->owners.put(p,p));
        fixed.forEach((p,s)->{if(WorkshopMechanics.sourceKind(s)==io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER){var axis=WorkshopPlacement.axis(s);if(axis!=null)for(Cell q:io.github.engineeringlogbook.core.WheelSpace.footprint(p,axis))if(q.valid())owners.putIfAbsent(q,p);}});
        var hit=camera.pick(x,y,owners);Cell target=hit==null?null:owners.get(hit.cell());double depth=hit==null?Double.NEGATIVE_INFINITY:hit.depth();
        for(var r:windmills.values())if(r.valid()&&motorSpeeds.getOrDefault(r.bearing(),0)!=0){
            var cells=r.members().stream().filter(shown::containsKey).toList();
            var rotorHit=io.github.engineeringlogbook.core.WindmillGuide.pickRotated(camera,x,y,r.bearing(),r.axis(),phase.degrees(r.bearing()),cells);
            if(rotorHit!=null&&rotorHit.depth()>depth){target=r.bearing();depth=rotorHit.depth();}
        }
        return target;
    }
    void poseCell(GuiGraphics g,Cell p){var r=rotorMembers.get(p);if(r!=null&&r.valid()&&motorSpeeds.getOrDefault(r.bearing(),0)!=0){Cell b=r.bearing();double x=b.x()+.5,y=b.y()+.5,z=b.z()+.5;g.pose().translate(x,y,z);var axis=switch(r.axis()){case X->com.mojang.math.Axis.XP;case Y->com.mojang.math.Axis.YP;case Z->com.mojang.math.Axis.ZP;};g.pose().mulPose(axis.rotationDegrees((float)phase.degrees(b)));g.pose().translate(-x,-y,-z);}g.pose().translate(p.x(),p.y(),p.z());}

    private final io.github.engineeringlogbook.core.KineticPhase phase=new io.github.engineeringlogbook.core.KineticPhase();
    private long syncNanos;private int rebuilds,incremental,changedCells;
    void motorSpeeds(Map<Cell,Integer> next){if(!motorSpeeds.equals(next)){motorSpeeds=Map.copyOf(next);invalid=true;}}
    io.github.engineeringlogbook.core.KineticNetworks.Network network(Cell p){return mechanics.network(mechanics.output(p));}
    boolean stressEnabled(){return stressEnabled;}
    void toggleStress(){stressEnabled=!stressEnabled;mechanics.enforceStress(stressEnabled);invalid=true;}
    int overloaded(){return mechanics.overloadedCount();}
    String diagnostics(){return UiText.t("Estrés: ")+(stressEnabled?UiText.t("aplicado"):UiText.t("solo informativo"))+UiText.t("\nRedes sobrecargadas: ")+overloaded()+UiText.t("\nReguladores: ")+mechanics.regulatorDiagnostics()+UiText.t("\nMolinos ensamblables: ")+windmills.values().stream().filter(r->r.valid()).count()+" / "+windmills.size()+UiText.t("\nFuentes: agua/viento/vapor virtuales\nMotores de vapor enlazados: ")+mechanics.steamCount()+UiText.t("\nGeneradores de expansión (perfil manual): ")+mechanics.customCount()+UiText.t("\nGeneradores sin adaptador: ")+mechanics.generatorDiagnostics()+"\n"+ UiText.t("Bloques: ")+effective.size()+UiText.t("\nEntidades: ")+entities.size()+UiText.t("\nRedes: ")+mechanics.networkCount()+UiText.t("\nEnlaces: ")+connections()+UiText.t("\nConflictos: ")+conflicts()+UiText.t("\nCintas activas: ")+activeBelts()+"/"+beltCount()+UiText.t("\nEscenas completas: ")+rebuilds+UiText.t("\nActualizaciones incrementales: ")+incremental+UiText.t("\nÚltimo cambio: ")+changedCells+UiText.t(" bloques\nSincronización: ")+String.format(Locale.ROOT,"%.2f ms",syncNanos/1e6)+UiText.t("\nErrores gráficos: ")+(staticErrors.size()+entityErrors.size()+dataErrors.size()+fallbackErrors.size())+"\nPonder: "+(virtual!=null?UiText.t("disponible"):UiText.t("no disponible"))+UiText.t("\nCinética: ")+kineticAvailable();}

    private boolean beltTest;
    private final Map<Cell,Double> beltPositions=new HashMap<>();
    private List<WorkshopMechanics.Belt> testBelts=List.of();
    private double lastBeltTime;
    boolean beltTest(){return beltTest;}
    void toggleBeltTest(){beltTest=!beltTest;beltPositions.clear();if(!beltTest)for(var belt:testBelts){BlockEntity be=entities.get(belt.cells().getFirst());if(be!=null)try{Object inv=be.getClass().getMethod("getInventory").invoke(be);if(inv!=null)((List<?>)inv.getClass().getMethod("getTransportedItems").invoke(inv)).clear();}catch(ReflectiveOperationException|RuntimeException|LinkageError e){warn("clear belt test",be.getBlockState(),e);}}invalid=true;lastBeltTime=animation.time();}
    /** Visual test only: native transported stack renderer, no server machine or inventory ticks. */
    void updateBeltTest(){
        double now=animation.time();double ticks=Math.max(0,Math.min(5,now-lastBeltTime));lastBeltTime=now;
        if(!beltTest||virtual==null)return;
        for(var belt:testBelts){Cell start=belt.cells().getFirst();BlockEntity be=entities.get(start);if(be==null)continue;
            try(var scope=animationClock()){
                float speed=((Number)be.getClass().getMethod("getDirectionAwareBeltMovementSpeed").invoke(be)).floatValue();
                Object inv=be.getClass().getMethod("getInventory").invoke(be);if(inv==null)continue;
                @SuppressWarnings("unchecked") List<Object> list=(List<Object>)inv.getClass().getMethod("getTransportedItems").invoke(inv);
                double at=beltPositions.getOrDefault(start,speed<0?belt.cells().size()-.501:.5);
                at=io.github.engineeringlogbook.core.BeltMotion.advance(at,speed,ticks,belt.cells().size());beltPositions.put(start,at);
                if(list.isEmpty()){Class<?> type=Class.forName("com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack");list.add(type.getConstructor(ItemStack.class).newInstance(new ItemStack(Items.IRON_INGOT)));}
                Object item=list.getFirst();item.getClass().getField("beltPosition").setFloat(item,(float)at);item.getClass().getField("prevBeltPosition").setFloat(item,(float)at);
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn("belt test",effective.get(start),ex);}
        }
    }
    private final io.github.engineeringlogbook.core.WorkshopClock animation=new io.github.engineeringlogbook.core.WorkshopClock(System.nanoTime());
    private long retryAt;
    WorkshopRenderTime.Scope animationClock(){return WorkshopRenderTime.enter(virtual,animation,phase,phaseSpeeds);}
    float animationPartial(){return animation.partial();}
    void advanceFrame(){
        long now=System.nanoTime();double before=animation.time();animation.update(now);phase.advance(phaseSpeeds,animation.time()-before);
        // Render failures may be transient (shader/resource reload). Retry only on a
        // bounded interval, not every frame; permanent failures keep a diagnostic outline.
        if(now>=retryAt){retryAt=now+4_000_000_000L;
            if(ponderUnavailable||!dataErrors.isEmpty()||!entityErrors.isEmpty())invalid=true;
            if(!entityErrors.isEmpty()||!staticErrors.isEmpty()||!fallbackErrors.isEmpty()){
                staticErrors.clear();fallbackErrors.clear();
            }
        }
    }
    double transportSpeed(Cell p){if(!running)return 0;BlockState state=effective.get(p);if(state==null)return 0;String f=WorkshopMechanics.prop(state,"facing");return speed(p)/480d*(f.equals("east")||f.equals("north")?-1:1);}
    private java.lang.reflect.Field deployerHeld;private java.lang.reflect.Method deployerOffset;private boolean deployerVisualUnavailable;
    void deployerVisual(Cell p,ItemStack stack,float offset){BlockEntity be=entities.get(p);if(be==null||virtual==null||be.getLevel()!=virtual||deployerVisualUnavailable)return;try{if(deployerHeld==null){Class<?> type=Class.forName("com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity");deployerHeld=type.getDeclaredField("heldItem");deployerHeld.setAccessible(true);deployerOffset=type.getMethod("setAnimatedOffset",float.class);}if(!deployerHeld.getDeclaringClass().isInstance(be))return;deployerHeld.set(be,stack);deployerOffset.invoke(be,offset);}catch(ReflectiveOperationException|RuntimeException|LinkageError e){deployerVisualUnavailable=true;warn("virtual deployer visual",be.getBlockState(),e);}}
    int beltCount(){return testBelts.size();}
    int activeBelts(){return (int)testBelts.stream().filter(b->Math.abs(speed(b.cells().getFirst()))>.001).count();}
    private final WorkshopMechanics mechanics=new WorkshopMechanics();
    private KineticPreviewGraph.Result kinetic=new KineticPreviewGraph.Result(Map.of(),Set.of());
    private Map<Cell,BlockState> effective=Map.of();
    private final Map<Cell,ModelData> modelData=new HashMap<>();
    private final Map<Cell,Set<RenderType>> layers=new HashMap<>();
    private Set<RenderType> cachedLayers;
    void toggleRun(){running=!running;invalid=true;}
    boolean running(){return running;}
    void cycleRpm(){rpm=rpm==16?32:rpm==32?64:rpm==64?128:16;invalid=true;}
    int sourceRpm(){return rpm;}
    double speed(Cell p){return kinetic.rpm().getOrDefault(mechanics.output(p),0d);}
    int connections(){return mechanics.connectionCount();}
    List<KineticPreviewGraph.Edge> links(Cell p){return mechanics.links(mechanics.output(p));}
    int conflicts(){return kinetic.conflicts().size();}
    Level virtualLevel(){return virtual;}
    Map<Cell,BlockState> effectiveStates(){return effective;}
    boolean kineticAvailable(){return virtual!=null&&mechanics.available();}
    void toggleRenderer(){worldModels=!worldModels;invalid=true;modelData.clear();layers.clear();virtual=null;}
    boolean worldModels(){return worldModels;}
    BlockState state(Cell p,BlockState fallback){return effective.getOrDefault(p,fallback);}
    int active(){return (int)kinetic.rpm().values().stream().filter(v->Math.abs(v)>0.001).count();}
    void invalidate(){invalid=true;cachedLayers=null;}
    void clear(){phase.clear();phaseSpeeds=Map.of();windmills=Map.of();rotorMembers=Map.of();mechanics.clearConnections();virtual=null;owner=null;testBelts=List.of();beltPositions.clear();snapshot=Map.of();chainLinks=Set.of();effective=Map.of();modelData.clear();layers.clear();kinetic=new KineticPreviewGraph.Result(Map.of(),Set.of());entities.clear();staticErrors.clear();fallbackErrors.clear();entityErrors.clear();dataErrors.clear();logged.clear();invalid=true;}
    boolean incomplete(){return ponderUnavailable||!staticErrors.isEmpty()||!entityErrors.isEmpty()||!dataErrors.isEmpty();}
    private static BlockPos pos(Cell c){return new BlockPos(c.x(),c.y(),c.z());}
    void syncGhost(Minecraft mc,Map<Cell,BlockState> cells,Cell p,BlockState state){
        Map<Cell,BlockState> local=new LinkedHashMap<>();for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){Cell n=WorkshopMechanics.offset(p,x,y,z);BlockState s=cells.get(n);if(s!=null)local.put(n,s);}local.put(p,state);sync(mc,local,Set.of());
    }
    private io.github.engineeringlogbook.core.WorkshopDesign<BlockState> lastDesign;
    private long lastDesignRevision=-1;
    void syncDesign(Minecraft mc,io.github.engineeringlogbook.core.WorkshopDesign<BlockState> design){
        if(!invalid&&owner==mc.level&&lastDesign==design&&lastDesignRevision==design.revision())return;
        motorSpeeds(design.motorSettings());sync(mc,design.cells(),design.links());lastDesign=design;lastDesignRevision=design.revision();
    }
    boolean hasRenderLayer(Cell p,RenderType type){return worldModels&&virtual!=null&&!staticErrors.contains(p)&&layers.getOrDefault(p,Set.of()).contains(type);}
    boolean needsSpecialRender(Cell p,BlockState fallback){BlockState s=state(p,fallback);return entities.containsKey(p)||s.getRenderShape()==RenderShape.ENTITYBLOCK_ANIMATED||s.getRenderShape()==RenderShape.MODEL&&(!worldModels||virtual==null||!layers.containsKey(p)||staticErrors.contains(p));}
    void sync(Minecraft mc,Map<Cell,BlockState> cells){sync(mc,cells,Set.of());}
    void sync(Minecraft mc,Map<Cell,BlockState> cells,Set<io.github.engineeringlogbook.core.WorkshopDesign.Link> links){
        lastDesign=null;lastDesignRevision=-1;
        if(!invalid&&owner==mc.level&&snapshot.equals(cells)&&chainLinks.equals(links))return;
        cachedLayers=null;long started=System.nanoTime();boolean linksChanged=!chainLinks.equals(links);
        boolean reuse=virtual!=null&&owner==mc.level&&!ponderUnavailable;
        Map<Cell,BlockState> old=effective;chainLinks=Set.copyOf(links);
        invalid=false;mechanics.clearConnections();owner=mc.level;snapshot=new LinkedHashMap<>(cells);effective=WorkshopMechanics.states(snapshot);
        windmills=WorkshopWindmill.scan(effective);Map<Cell,io.github.engineeringlogbook.core.WindmillAssembly.Rotor> members=new HashMap<>();for(var r:windmills.values()){if(motorSpeeds.getOrDefault(r.bearing(),0)==0)phase.remove(r.bearing());for(Cell p:r.members())members.putIfAbsent(p,r);}rotorMembers=Map.copyOf(members);
        Set<Cell> delta=io.github.engineeringlogbook.core.SceneDelta.changed(old,effective);changedCells=delta.size();for(Cell c:delta)if(!effective.containsKey(c)||old.get(c)!=null&&old.get(c).getBlock()!=effective.get(c).getBlock()&&!WorkshopCasing.sameMechanism(old.get(c),effective.get(c)))phase.remove(c);
        Set<Cell> refresh=io.github.engineeringlogbook.core.SceneDelta.neighbours(delta);
        if(!reuse||linksChanged)refresh.addAll(effective.keySet());
        refresh.addAll(dataErrors);refresh.addAll(entityErrors);
        if(!delta.isEmpty()){for(var belt:WorkshopMechanics.belts(effective))if(belt.cells().stream().anyMatch(refresh::contains))refresh.addAll(belt.cells());}
        testBelts=WorkshopMechanics.belts(effective);beltPositions.keySet().retainAll(testBelts.stream().map(b->b.cells().getFirst()).toList());
        if(!reuse){modelData.clear();layers.clear();entities.clear();staticErrors.clear();fallbackErrors.clear();entityErrors.clear();dataErrors.clear();virtual=null;rebuilds++;}else{incremental++;for(Cell c:refresh){modelData.remove(c);layers.remove(c);staticErrors.remove(c);fallbackErrors.remove(c);entityErrors.remove(c);dataErrors.remove(c);}}
        ponderUnavailable=false;
        if(owner==null){ponderUnavailable=true;return;}
        try{
            // Ponder is supplied by Create. Reflection avoids bundling a second copy.
            Level candidate=reuse?virtual:(Level)Class.forName("net.createmod.ponder.api.level.PonderLevel").getConstructor(BlockPos.class,Level.class).newInstance(BlockPos.ZERO,owner);
            if(reuse){for(Cell c:delta){entities.remove(c);candidate.setBlock(pos(c),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),0);BlockState next=effective.get(c);if(next!=null)candidate.setBlock(pos(c),next,0);}}
            else for(var e:effective.entrySet())candidate.setBlock(pos(e.getKey()),e.getValue(),0);
            // Verify the isolated level populated the same states before using it.
            for(var e:effective.entrySet())if(!candidate.getBlockState(pos(e.getKey())).equals(e.getValue()))throw new IllegalStateException("Ponder state mismatch at "+e.getKey());
            candidate.getClass().getField("renderMode").setBoolean(candidate,true);
            if(!reuse)candidate.getClass().getMethod("pushFakeLight",int.class).invoke(candidate,15);
            virtual=candidate;
            // Ponder variants differ in when they mark newly created entities virtual.
            Class<?> virtualType=Class.forName("net.createmod.ponder.api.VirtualBlockEntity");
            var mark=virtualType.getMethod("markVirtual");
            for(var e:effective.entrySet())if(e.getValue().hasBlockEntity()&&(!reuse||delta.contains(e.getKey())||!entities.containsKey(e.getKey()))){
                try{
                    BlockEntity be=candidate.getBlockEntity(pos(e.getKey()));
                    if(be==null)throw new IllegalStateException("Missing block entity");
                    if(virtualType.isInstance(be))mark.invoke(be);
                    if(be.getLevel()!=candidate)be.setLevel(candidate);entities.put(e.getKey(),be);
                }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){entityErrors.add(e.getKey());warn("entity setup",e.getValue(),ex);}
            }
            mechanics.configureBelts(effective,entities);
            mechanics.configureChains(chainLinks,entities);
            try(var scope=animationClock()){
                kinetic=mechanics.solve(effective,entities,running,rpm,motorSpeeds);phaseSpeeds=mechanics.renderSpeeds(kinetic,entities);phase.synchronize(phaseSpeeds,mechanics.axialPhaseLinks(effective,entities));
                mechanics.refreshChains(entities);
            }
            for(var e:effective.entrySet()){
                Cell cell=e.getKey();BlockState state=e.getValue();
                if(reuse&&!refresh.contains(cell))continue;
                if(state.getRenderShape()!=RenderShape.MODEL)continue;
                try{
                    var model=mc.getBlockRenderer().getBlockModel(state);
                    BlockEntity be=entities.get(cell);
                    ModelData data=model.getModelData(candidate,pos(cell),state,be==null?ModelData.EMPTY:be.getModelData());
                    modelData.put(cell,data);
                    Set<RenderType> set=new LinkedHashSet<>();
                    for(RenderType type:model.getRenderTypes(state,RandomSource.create(state.getSeed(pos(cell))),data))set.add(type);
                    if(!set.isEmpty())layers.put(cell,set);else dataErrors.add(cell);
                }catch(RuntimeException|LinkageError ex){dataErrors.add(cell);warn("model layers",state,ex);}
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){virtual=null;entities.clear();modelData.clear();layers.clear();kinetic=new KineticPreviewGraph.Result(Map.of(),Set.of());phaseSpeeds=Map.of();ponderUnavailable=true;if(reuse)invalid=true;if(logged.add("ponder"))LOG.warn("Workshop: isolated Ponder preview unavailable",ex);}finally{syncNanos=System.nanoTime()-started;}
    }
    private void warn(String stage,BlockState state,Throwable error){
        if(logged.add(stage+":"+state))LOG.warn("Workshop: {} failed for {}",stage,state,error);
    }
    Set<RenderType> renderLayers(){if(cachedLayers==null){Set<RenderType> out=new LinkedHashSet<>(RenderType.chunkBufferLayers());layers.values().forEach(out::addAll);cachedLayers=Collections.unmodifiableSet(out);}return cachedLayers;}
    void renderLayer(Minecraft mc,GuiGraphics g,Cell cell,BlockState state,RenderType layer){
        state=state(cell,state);
        if(!worldModels||virtual==null||staticErrors.contains(cell)||!layers.getOrDefault(cell,Set.of()).contains(layer))return;
        try{
            mc.getBlockRenderer().renderBatched(state,pos(cell),virtual,g.pose(),g.bufferSource().getBuffer(layer),
                true,RandomSource.create(state.getSeed(pos(cell))),modelData.getOrDefault(cell,ModelData.EMPTY),layer);
        }catch(RuntimeException|LinkageError ex){staticErrors.add(cell);warn("world render layer",state,ex);}
    }
    void render(Minecraft mc,GuiGraphics g,Cell cell,BlockState state,float dt){
        state=state(cell,state);
        BlockEntity be=entities.get(cell);
        // Compatibility route for nonstandard models or a failed world renderer.
        if(state.getRenderShape()==RenderShape.MODEL&&!fallbackErrors.contains(cell)&&(!worldModels||virtual==null||!layers.containsKey(cell)||staticErrors.contains(cell))){
            g.pose().pushPose();try{
                mc.getBlockRenderer().renderSingleBlock(state,g.pose(),g.bufferSource(),LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,modelData.getOrDefault(cell,ModelData.EMPTY),null);
            }catch(RuntimeException|LinkageError ex){fallbackErrors.add(cell);staticErrors.add(cell);warn("fallback model",state,ex);}finally{g.pose().popPose();}
        }
        if(be!=null&&!entityErrors.contains(cell)){
            g.pose().pushPose();try{
                BlockEntityRenderer<BlockEntity> renderer=mc.getBlockEntityRenderDispatcher().getRenderer(be);
                if(WorkshopMechanics.sourceKind(state)==io.github.engineeringlogbook.core.PowerSources.Kind.CRANK){try{be.getClass().getField("independentAngle").setFloat(be,(float)phase.degrees(cell));be.getClass().getField("chasingAngularVelocity").setFloat(be,0f);}catch(ReflectiveOperationException|RuntimeException ex){warn("crank angle",state,ex);}}
                if(renderer!=null)renderer.render(be,dt,g.pose(),g.bufferSource(),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
                else if(state.getRenderShape()!=RenderShape.MODEL)entityErrors.add(cell);
            }catch(RuntimeException|LinkageError ex){entityErrors.add(cell);warn("special renderer",state,ex);}finally{g.pose().popPose();}
        }
        if(state.getRenderShape()==RenderShape.ENTITYBLOCK_ANIMATED&&be==null)entityErrors.add(cell);
    }
    boolean missing(Cell cell,BlockState state){return staticErrors.contains(cell)||dataErrors.contains(cell)||entityErrors.contains(cell)||ponderUnavailable&&state.hasBlockEntity();}
}
