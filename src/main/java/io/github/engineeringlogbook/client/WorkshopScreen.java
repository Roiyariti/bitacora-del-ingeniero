package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.engineeringlogbook.core.WorkshopDesign;
import io.github.engineeringlogbook.core.WindmillAssembly;
import io.github.engineeringlogbook.core.WindmillGuide;
import io.github.engineeringlogbook.core.KineticPlacement;
import io.github.engineeringlogbook.core.WorkshopCamera;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.nio.file.*;
import java.util.*;

/** Direct 3D editor with optional orthographic layer view. */
final class WorkshopScreen extends Screen {
    private static final int INK=0xff292e2b, MUTED=0xff53605a, GOLD=0xff795122, PAPER=0xfff4e8cc, EDGE=0xffa38b62;
    private final LogbookScreen parent;
    private final WorkshopDesign<BlockState> design=new WorkshopDesign<>(this::defaultMotor);
    private Integer defaultMotor(BlockState s){if(WorkshopMechanics.controller(s))return 16;var k=WorkshopMechanics.sourceKind(s);return k==io.github.engineeringlogbook.core.PowerSources.Kind.OTHER?null:io.github.engineeringlogbook.core.PowerSources.initial(k,scene.sourceRpm());}
    private int motorAt(Cell c,int fallback){return design.motorSettings().getOrDefault(c,fallback);}
    private final Set<Cell> multi=new LinkedHashSet<>();
    private String projectKey="standalone";private Map<String,Long> required=Map.of();
    private boolean diagnostics,requirements,restored,draftPending;private int draftTicks,reportOffset;private double[] savedCamera;
    boolean bind(String id,Map<String,Long> equipment){if(!projectKey.equals(id)){if(!flushDraft())return false;projectKey=id;baselineMaterials=Map.of();windmillGuide=false;guideBearing=null;restored=false;reportOffset=0;design.replace(Map.of());scene.clear();ghost.clear();multi.clear();selected=null;editSelected=false;beltStart=null;chainStart=null;dirty=false;designName=UiText.t("Mi mecanismo");if(name!=null)name.setValue(designName);}required=Map.copyOf(equipment);return true;}
    private Path draftPath(){return dir().resolve("drafts").resolve(projectKey+".nbt");}
    private net.minecraft.nbt.CompoundTag localData(){return WorkshopFiles.local(design,design.motorSettings(),designName,new double[]{cameraX,cameraY,cameraZ,yaw,pitch,viewZoom});}
    private boolean flushDraft(){if(!draftPending||minecraft==null)return true;try{WorkshopFiles.draft(draftPath(),localData());savedCamera=new double[]{cameraX,cameraY,cameraZ,yaw,pitch,viewZoom};draftPending=false;return true;}catch(Exception e){message=UiText.t("Error de autoguardado: ")+e.getMessage();return false;}}
    private void restoreDraft(){if(restored)return;restored=true;Path path=draftPath();if(!Files.exists(path)&&!Files.exists(path.resolveSibling(path.getFileName()+".bak")))return;try{WorkshopFiles.Saved data;try{data=WorkshopFiles.read(path);}catch(Exception e){if(Files.exists(path))Files.move(path,path.resolveSibling(path.getFileName()+".corrupt-"+UUID.randomUUID()));data=WorkshopFiles.read(path.resolveSibling(path.getFileName()+".bak"));}applySaved(data);dirty=true;message=UiText.t("Borrador recuperado · guarda una copia");}catch(Exception e){message=UiText.t("No se recuperó el borrador; originales conservados: ")+e.getMessage();}}
    private void applySaved(WorkshopFiles.Saved data){guideBearing=null;design.replace(data.cells(),data.links());design.loadMotorSettings(data.motors());scene.motorSpeeds(design.motorSettings());scene.invalidate();multi.clear();selected=null;editSelected=false;layer=design.bounds().map(WorkshopDesign.Bounds::minY).orElse(0);if(!data.name().isBlank())designName=data.name();if(name!=null)name.setValue(designName);fitCamera();double[] a=data.camera();if(a.length==6&&java.util.Arrays.stream(a).allMatch(Double::isFinite)&&Math.abs(a[0])<10000&&Math.abs(a[1])<10000&&Math.abs(a[2])<10000){cameraX=a[0];cameraY=a[1];cameraZ=a[2];yaw=(float)(a[3]%360);pitch=(float)Math.max(-85,Math.min(-8,a[4]));viewZoom=(float)Math.max(.15,Math.min(8,a[5]));}}
    @Override public void tick(){super.tick();if(++draftTicks>=100){draftTicks=0;if(!design.cells().isEmpty()&&!Arrays.equals(savedCamera,new double[]{cameraX,cameraY,cameraZ,yaw,pitch,viewZoom}))draftPending=true;flushDraft();}}

    private final List<Block> catalog=new ArrayList<>(), matches=new ArrayList<>();
    private final WorkshopPreview scene=new WorkshopPreview();
    private final WorkshopPreview ghost=new WorkshopPreview();
    private boolean smartPlacement=true,flatLight=false,wrapCasing=true,shortcutPanel;
    private int shortcutOffset;
    private boolean windmillGuide;
    private Cell guideBearing;
    private int guideOffset;
    private record GuideRow(String label, int color, Runnable action) {}
    private int technicalView;
    private io.github.engineeringlogbook.core.WorkshopView.Layers visibleLayers=io.github.engineeringlogbook.core.WorkshopView.Layers.ALL;
    private boolean visible(Cell p){return visibleLayers.contains(p,layer);}
    private void cycleLayers(){visibleLayers=visibleLayers.next();message=UiText.t("Capas visibles: ")+visibleLayers+UiText.t(" · la cinética conserva toda la red");}
    private int placementIndex;
    private int pointerX,pointerY;
    private WorkshopCamera.Hit lastPlacementHit;
    private Cell lastPlacementPlane;
    private BlockState lastPlacementBrush;
    private List<WorkshopPlacement.Choice> placementChoices=List.of();
    private BlockState brush;
    private Cell selected,lastPaint,beltStart;
    private final BookTransition transition=new BookTransition(true);
    private EditBox search,name;
    private Font bookFont;
    private String hoverTip;
    private boolean beltMode,selectMode,panning,chainMode;
    private Cell chainStart;
    private String searchText="create:", designName=UiText.t("Mi mecanismo"), message=UiText.t("Clic: colocar · Mayús+clic: editar · B: conectar cinta · R: girar.");
    private boolean preview=true,materials,files,dirty,confirmNew,painting,orbiting,dragged,editSelected;
    private double cameraX=8.5,cameraY=.5,cameraZ=8.5,pressX,pressY;
    private float baseZoom=1;
    private int layer,offsetX,offsetZ,span=16,listOffset,propOffset,matOffset,fileOffset;
    private int lx,rx,top,bottom,gridX,gridY,cellSize;
    private float yaw=45,pitch=-30,viewZoom=1;
    private List<Path> saved=List.of();
    private boolean nativeFiles;
    private Path importPath;
    private WorkshopFiles.NativeImport importPreview;
    private int fileListTop(){return top+40;}
    private int filePreviewHeight(){return bottom-top>=155?79:48;}
    private int fileListBottom(){return bottom-(nativeFiles&&importPreview!=null?filePreviewHeight():4);}
    private int fileRows(){return Math.max(0,(fileListBottom()-fileListTop())/17);}
    private Path schematicDir(){return minecraft.gameDirectory.toPath().resolve("schematics");}
    private void renderFiles(GuiGraphics g,int mx,int my,int x,int w){
        text(g,UiText.t("BIBLIOTECA DE ESQUEMAS"),x,top+4,GOLD,w);
        int half=w/2;fill(g,x,top+17,half-1,17,nativeFiles?0xffe6d6b5:0xffadc5b5);fill(g,x+half,top+17,w-half,17,nativeFiles?0xffadc5b5:0xffe6d6b5);
        text(g,UiText.t("Locales"),x+3,top+21,INK,half-5);text(g,"Create",x+half+3,top+21,INK,w-half-5);
        if(saved.isEmpty())text(g,UiText.t("No hay esquemas NBT"),x, fileListTop()+2,MUTED,w);
        for(int i=0;i<fileRows()&&i+fileOffset<saved.size();i++){
            Path p=saved.get(i+fileOffset);int y=fileListTop()+i*17;
            if(p.equals(importPath)||mx>=x&&mx<x+w&&my>=y&&my<y+16)fill(g,x,y,w,16,p.equals(importPath)?0xffadc5b5:0xffe3cfa6);
            text(g,p.getFileName().toString(),x+2,y+3,INK,w-4);
        }
        if(nativeFiles&&importPreview!=null){int y=bottom-filePreviewHeight()+3;var a=importPreview;fill(g,x,y,w,1,EDGE);
            text(g,a.dimensions().toString()+" · "+a.saved().cells().size()+UiText.t(" bloques"),x,y+4,INK,w);
            if(filePreviewHeight()>48){text(g,UiText.t("RPM guardadas: ")+a.saved().motors().size()+" · "+UiText.t("Enlaces: ")+a.saved().links().size(),x,y+16,MUTED,w);
            text(g,UiText.t("NBT / entidades: ")+a.blockData()+" / "+a.entities(),x,y+28,MUTED,w);
            text(g,UiText.t("Solo geometría y ajustes admitidos"),x,y+40,GOLD,w);}
            fill(g,x,bottom-21,w,17,0xffadc5b5);text(g,UiText.t("Importar copia"),x+4,bottom-17,INK,w-8);
        }
    }
    private void chooseFile(Path p){
        if(!nativeFiles){load(p);return;}
        importPath=null;importPreview=null;
        try{importPreview=WorkshopFiles.readNative(p);importPath=p;fileOffset=Math.min(fileOffset,Math.max(0,saved.size()-fileRows()));
            message=UiText.t("Solo geometría y ajustes admitidos")+" · "+UiText.t("Revisa los datos y confirma la importación.");if(importPreview.skippedLinks()>0||importPreview.palettes()>1)message=UiText.t("Algunos enlaces o variantes no se importan.");
        }catch(Exception e){message=UiText.t("No se cargó: ")+UiText.legacy(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
    }
    private void confirmImport(){
        if(importPath==null||importPreview==null)return;
        if(dirty){message=UiText.t("Guarda el diseño actual antes de cargar otro.");return;}
        try{var a=WorkshopFiles.readNative(importPath);applySaved(a.saved());chainStart=null;beltStart=null;layer=design.bounds().map(WorkshopDesign.Bounds::minY).orElse(0);offsetX=offsetZ=0;files=false;importPath=null;importPreview=null;dirty=true;draftPending=true;flushDraft();message=UiText.t("Esquema importado como copia editable · Guarda para conservarlo.");}
        catch(Exception e){message=UiText.t("No se cargó: ")+UiText.legacy(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
    }
    private void browseFiles(boolean create){
        windmillGuide=false;nativeFiles=create;importPreview=null;importPath=null;fileOffset=0;files=true;materials=false;diagnostics=false;requirements=false;
        try{saved=io.github.engineeringlogbook.core.SchematicImport.list(create?schematicDir():dir());message=dirty?UiText.t("Guarda el borrador antes de cargar otro plano."):create?"schematics/ · "+saved.size()+" · "+UiText.t("Selecciona un esquema de Create."):UiText.t("Selecciona un plano local.");}
        catch(Exception e){saved=List.of();message=UiText.t("No se pudo abrir: ")+e.getMessage();}
    }
    WorkshopScreen(LogbookScreen parent){super(Component.literal(UiText.t("Taller de la Bitácora")));this.parent=parent;}
    @Override protected void init(){
        bookFont=BookTypography.create(this.font);
        if(search!=null)searchText=search.getValue();if(name!=null)designName=name.getValue();
        if(catalog.isEmpty()){for(Block b:BuiltInRegistries.BLOCK)if(!b.defaultBlockState().isAir()&&!Set.of("create:powered_shaft","create:water_wheel_structure").contains(id(b)))catalog.add(b);catalog.sort(Comparator.comparing(b->id(b)));brush=defaultBrush(catalog.stream().filter(b->id(b).equals("create:shaft")).findFirst().orElse(catalog.getFirst()));}
        lx=Math.max(74,Math.min(145,width/4));rx=width-Math.max(91,Math.min(176,width/3));top=65;bottom=height-65;
        cellSize=Math.max(1,Math.min((rx-lx-8)/span,(bottom-top-19)/span));gridX=lx+(rx-lx-span*cellSize)/2;gridY=top+17+Math.max(0,(bottom-top-19-span*cellSize)/2);
        search=new EditBox(bookFont,10,31,lx-15,15,Component.literal(UiText.t("Buscar bloques")));search.setBordered(false);search.setTextColor(INK);search.setMaxLength(100);search.setValue(searchText);search.setResponder(v->{searchText=v;listOffset=0;filter();});addRenderableWidget(search);
        name=new EditBox(bookFont,lx+5,31,Math.max(28,rx-lx-10),15,Component.literal(UiText.t("Nombre del diseño")));name.setBordered(false);name.setTextColor(INK);name.setMaxLength(64);name.setValue(designName);name.setResponder(v->{if(!designName.equals(v)){designName=v;dirty=true;draftPending=true;}});addRenderableWidget(name);
        btn(rx+4,29,width-rx-12,17,"Bitácora",this::onClose);
        btn(width-77,10,65,15,"Atajos",this::toggleShortcuts);
        btn(width-146,10,66,15,"Carcasa",this::toggleCasing);
        btn(width-215,10,66,15,"Molino",this::toggleWindmillGuide);
        String[] labels={"Planta / 3D","Y −","Y +","Girar","Deshacer","Rehacer","Capas","Medir"};Runnable[] actions={()->{preview=!preview;message=preview?UiText.t("3D: clic coloca · derecho borra/gira · central copia · F encuadra."):UiText.t("Planta auxiliar: edita la capa Y del mismo diseño.");},()->setLayer(layer-1),()->setLayer(layer+1),()->{if(multi.isEmpty())rotateCurrent();else transformGroup(false);},()->{if(design.undo())changed();},()->{if(design.redo())changed();},this::cycleLayers,this::measure};
        row(12,height-45,width-24,labels,actions);
        row(12,height-27,width-24,new String[]{"Nuevo","Guardar","Abrir","Materiales","Exportar NBT","Encuadrar/escala","Diagnóstico","Proyecto"},new Runnable[]{this::newDesign,this::save,this::openFiles,()->{windmillGuide=false;materials=!materials;files=false;diagnostics=false;requirements=false;matOffset=0;},this::export,()->{if(preview){fitCamera();return;}span=span==16?8:span==8?32:16;offsetX=Math.min(offsetX,32-span);offsetZ=Math.min(offsetZ,32-span);reflow();},()->{windmillGuide=false;diagnostics=!diagnostics;reportOffset=0;requirements=false;materials=false;files=false;},this::comparison});
        row(10,47,width-20,new String[]{"Colocar","Seleccionar","Cinta","Activar","Marcha","RPM","Prueba","Render","Enlace","Cadena"},new Runnable[]{()->setTool(false,false),()->setTool(true,false),this::armBelt,this::toggleInteraction,this::toggleRun,this::cycleRpm,this::toggleBeltTest,this::toggleRenderer,this::toggleSmart,this::armChain});
        filter();restoreDraft();
    }
    private void reflow(){cellSize=Math.max(1,Math.min((rx-lx-8)/span,(bottom-top-19)/span));gridX=lx+(rx-lx-span*cellSize)/2;gridY=top+17+Math.max(0,(bottom-top-19-span*cellSize)/2);}
    private void row(int x,int y,int w,String[] labels,Runnable[] actions){for(int i=0;i<labels.length;i++){var slot=ToolbarLayout.slot(w,0,0,i,labels.length,labels.length/2);btn(x+slot.x(),y,slot.width(),16,labels[i],actions[i]);}}
    private void btn(int x,int y,int w,int h,String text,Runnable action){addRenderableWidget(new WorkshopButton(x,y,Math.max(10,w),h,text,action));}
    private final class WorkshopButton extends Button {
        private final String actionKey;private float hover;private long last=System.nanoTime();
        WorkshopButton(int x,int y,int w,int h,String text,Runnable action){super(x,y,w,h,UiText.component(text),b->action.run(),DEFAULT_NARRATION);this.actionKey=text;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
            String key=actionKey;boolean tab=key.equals("Bitácora");long now=System.nanoTime();hover+=((isHovered||isFocused()?1f:0f)-hover)*Math.min(1,Math.max(0,(now-last)/1_000_000_000f)*15);last=now;
            boolean active=key.equals("Molino")&&windmillGuide||key.equals("Carcasa")&&wrapCasing||key.equals("Cadena")&&chainMode||key.equals("Cinta")&&beltMode||key.equals("Seleccionar")&&selectMode||key.equals("Colocar")&&!selectMode&&!beltMode&&!chainMode||key.equals("Marcha")&&scene.running()||key.equals("Prueba")&&scene.beltTest()||key.equals("Materiales")&&materials||key.equals("Abrir")&&files||key.equals("Enlace")&&smartPlacement;
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            if(tab)BookSkin.bookmark(g,x,y,w,h,0xff496b68,hover,true);else BookSkin.tool(g,x,y,w,h,isHovered||isFocused(),active,false);
            String symbol=tab?"":WorkshopTools.symbol(key),label=UiText.t(tab?key:WorkshopTools.label(key));if(bookFont.width(symbol+" "+label)>w-5)label="";
            String out=symbol.isEmpty()?label:label.isEmpty()?symbol:symbol+" "+label;
            g.drawString(bookFont,out,x+(w-bookFont.width(out))/2,y+(h-bookFont.lineHeight)/2-(tab?Math.round(hover*2):0),tab?0xffffedcf:INK,false);
            if(isHovered)hoverTip=key.equals("Carcasa")?casingHint():UiText.t(WorkshopTools.hint(key));
        }
    }
    private String id(Block b){return BuiltInRegistries.BLOCK.getKey(b).toString();}
    private void filter(){matches.clear();String term=searchText.toLowerCase(Locale.ROOT).strip();for(Block b:catalog)if(term.isEmpty()||id(b).toLowerCase(Locale.ROOT).contains(term)||b.getName().getString().toLowerCase(Locale.ROOT).contains(term))matches.add(b);listOffset=Math.min(listOffset,Math.max(0,matches.size()-listRows()));}
    private int listRows(){return Math.max(1,(bottom-top-16)/19);}
    private int rightRows(){return Math.max(1,(bottom-top-33)/17);}
    private void text(GuiGraphics g,String s,int x,int y,int color,int w){if(w>0)g.drawString(bookFont,bookFont.plainSubstrByWidth(s,w),x,y,color,false);}
    private void fill(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
    private void icon(GuiGraphics g,BlockState state,int x,int y,int size){ItemStack item=new ItemStack(state.getBlock().asItem());if(item.isEmpty()){fill(g,x,y,size,size,0xff897b68);return;}g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(size/16f,size/16f,1);g.renderItem(item,0,0);g.pose().popPose();}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float t){}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void removed(){flushDraft();super.removed();}
    @Override public void onClose(){if(shortcutPanel){toggleShortcuts();return;}design.endStroke();draftPending|=!design.cells().isEmpty();if(!flushDraft())return;lastPaint=null;painting=false;orbiting=false;scene.clear();ghost.clear();beltStart=null;chainStart=null;parent.turnPage();minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        pointerX=mx;pointerY=my;hoverTip=null;if(shortcutPanel){mx=-100;my=-100;}if(!preview){scene.advanceFrame();scene.motorSpeeds(design.motorSettings());scene.sync(minecraft,design.cells(),design.links());}BookSkin.draw(g,width,height,lx,10,false);BookSkin.heading(g,10,10,width-20,15);text(g,UiText.t("TALLER DE INGENIERÍA  /  LABORATORIO CINÉTICO"),14,13,GOLD,Math.max(0,width-232));
        BookSkin.panel(g,8,top,lx-11,bottom-top,0xffe4d9ba);BookSkin.panel(g,lx+2,top,rx-lx-4,bottom-top,PAPER);BookSkin.panel(g,rx+2,top,width-rx-10,bottom-top,0xffe4d9ba);
        text(g,UiText.t("BLOQUES · ")+matches.size(),12,top+4,GOLD,lx-19);
        g.enableScissor(9,top+15,lx-4,bottom-1);
        for(int i=0;i<listRows()&&i+listOffset<matches.size();i++){Block b=matches.get(i+listOffset);int y=top+16+i*19;if(brush.getBlock()==b)fill(g,10,y,lx-15,18,0xffc9ac75);else if(mx>=10&&mx<lx-5&&my>=y&&my<y+18)fill(g,10,y,lx-15,18,0xfff5e3bd);icon(g,b.defaultBlockState(),11,y+1,16);text(g,b.getName().getString(),29,y+5,INK,lx-35);}
        g.disableScissor();
        text(g,(preview?"3D · Y="+layer+" · ":"Y="+layer+" X="+offsetX+" Z="+offsetZ+" · ")+design.cells().size()+UiText.t(" bloques · ")+(scene.running()?"ON":"OFF")+" "+scene.sourceRpm()+" RPM"+(dirty?" *":""),lx+7,top+4,GOLD,rx-lx-12);
        if(preview)render3d(g,mx,my,dt);else renderGrid(g,mx,my);
        renderRight(g,mx,my);BookSkin.panel(g,9,height-46,width-18,36,0xffe9d9b6);BookSkin.panel(g,9,46,width-18,18,0xffe9d9b6);text(g,message,12,bottom+3,MUTED,width-24);
        BookSkin.panel(g,search.getX()-2,search.getY()-1,search.getWidth()+4,search.getHeight()+2,PAPER);BookSkin.panel(g,name.getX()-2,name.getY()-1,name.getWidth()+4,name.getHeight()+2,PAPER);
        super.render(g,mx,my,dt);
        if(mx>=10&&mx<lx-4&&my>=top+16&&my<bottom){int i=listOffset+(my-top-16)/19;if(i>=0&&i<listOffset+listRows()&&i<matches.size()){Block b=matches.get(i);g.renderComponentTooltip(bookFont,List.of(b.getName(),Component.literal(id(b))),mx,my);}}
        else if(preview&&inView(mx,my)&&hit(mx,my)!=null&&hasShiftDown()){Cell p=hit(mx,my).cell();BlockState s=design.get(p);g.renderComponentTooltip(bookFont,List.of(s.getBlock().getName(),Component.literal("X "+p.x()+" · Y "+p.y()+" · Z "+p.z()),Component.literal(id(s.getBlock()))),mx,my);}
        else if(!preview&&cellAt(mx,my)!=null){Cell p=cellAt(mx,my);BlockState s=design.get(p);if(s!=null){List<Component> tip=new ArrayList<>();tip.add(s.getBlock().getName());tip.add(Component.literal("X "+p.x()+" · Y "+p.y()+" · Z "+p.z()));tip.add(Component.literal(id(s.getBlock())));for(Property<?> prop:s.getProperties())tip.add(Component.literal(prop.getName()+": "+value(s,prop)));g.renderComponentTooltip(bookFont,tip,mx,my);}}
        if(hoverTip!=null)g.renderComponentTooltip(bookFont,List.of(Component.literal(hoverTip)),mx,my);
        transition.draw(g,width,height);if(shortcutPanel)renderShortcuts(g);
    }
    private void renderGrid(GuiGraphics g,int mx,int my){
        for(int z=0;z<span;z++)for(int x=0;x<span;x++){int px=gridX+x*cellSize,py=gridY+z*cellSize;Cell p=new Cell(x+offsetX,layer,z+offsetZ);BlockState s=design.get(p);int color=(x+z)%2==0?0xfff7e8c5:0xffefdbb0;fill(g,px,py,cellSize,cellSize,EDGE);fill(g,px+1,py+1,cellSize-1,cellSize-1,color);if(layer>0&&design.get(new Cell(p.x(),layer-1,p.z()))!=null)fill(g,px+1,py+1,cellSize-1,cellSize-1,0xffd7c6a4);if(s!=null){if(cellSize>=4)icon(g,s,px+1,py+1,cellSize-2);else fill(g,px+1,py+1,Math.max(1,cellSize-1),Math.max(1,cellSize-1),0xff80654a);}if(multi.contains(p)||p.equals(selected)||p.equals(cellAt(mx,my))){fill(g,px,py,cellSize,1,0xff367d83);fill(g,px,py+cellSize-1,cellSize,1,0xff367d83);fill(g,px,py,1,cellSize,0xff367d83);fill(g,px+cellSize-1,py,1,cellSize,0xff367d83);}}
    }
    private void setLayer(int next){int old=layer;layer=Math.max(0,Math.min(31,next));cameraY+=layer-old;}
    private double unitZoom(){return Math.max(1,Math.min(rx-lx-12,bottom-top-23)/10.0);}
    private WorkshopCamera camera(){double scale=Math.max(.25,Math.min(40,unitZoom()*baseZoom*viewZoom));return new WorkshopCamera(cameraX,cameraY,cameraZ,(lx+rx)/2.0,(top+bottom+15)/2.0,scale,yaw,pitch);}
    private void fitCamera(){var b=design.bounds().orElse(null);if(b==null){cameraX=8.5;cameraY=layer+.5;cameraZ=8.5;baseZoom=1;}else{cameraX=(b.minX()+b.maxX()+1)/2.0;cameraY=(b.minY()+b.maxY()+1)/2.0;cameraZ=(b.minZ()+b.maxZ()+1)/2.0;baseZoom=(float)(WorkshopCamera.fitScale(b,yaw,pitch,rx-lx-24,bottom-top-38)/unitZoom());}viewZoom=1;}
    private boolean inView(double x,double y){return x>lx+3&&x<rx-3&&y>top+16&&y<bottom-2;}
    private Map<Cell,BlockState> visibleCells(){if(visibleLayers==io.github.engineeringlogbook.core.WorkshopView.Layers.ALL)return design.cells();Map<Cell,BlockState> result=new LinkedHashMap<>();design.cells().forEach((p,s)->{if(visible(p))result.put(p,s);});return result;}
    private WorkshopCamera.Hit hit(double x,double y){
        if(!inView(x,y))return null;
        if(!(selectMode||hasShiftDown()||hasControlDown())||beltMode||chainMode)return camera().pick(x,y,visibleCells());
        Map<Cell,Cell> owners=new LinkedHashMap<>();visibleCells().keySet().forEach(p->owners.put(p,p));
        visibleCells().forEach((p,state)->{if(WorkshopMechanics.sourceKind(state)==io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER){var axis=WorkshopPlacement.axis(state);if(axis!=null)for(Cell q:io.github.engineeringlogbook.core.WheelSpace.footprint(p,axis))if(q.valid())owners.putIfAbsent(q,p);}});
        var hit=camera().pick(x,y,owners);return hit==null?null:new WorkshopCamera.Hit(owners.get(hit.cell()),hit.adjacent(),hit.depth());
    }
    private WorkshopPlacement.Choice placementChoice(double x,double y){
        if(!inView(x,y)||beltMode||chainMode||selectMode||orbiting||panning||hasShiftDown()||WorkshopMechanics.belt(brush)){placementChoices=List.of();lastPlacementHit=null;lastPlacementPlane=null;placementIndex=0;return null;}
        var c=camera();var h=hit(x,y);Cell plane=h==null?c.plane(x,y,layer):null;
        if(windmillGuide&&WorkshopWindmill.sail(brush)&&guideBearing!=null&&WorkshopWindmill.bearing(design.get(guideBearing))){
            placementChoices=List.of();placementIndex=0;
            var rotor=scene.windmill(guideBearing);if(rotor==null||rotor.members().isEmpty()||motorAt(guideBearing,0)!=0)return null;
            Set<Cell> slots=new LinkedHashSet<>(WindmillGuide.frontier(rotor,design.cells().keySet()));slots.removeIf(p->!visible(p));
            Cell slot=WindmillGuide.nearest(slots,c,x,y);if(slot==null)return null;
            BlockState panel=WorkshopMechanics.with(brush,"facing",WorkshopWindmill.facing(rotor.axis(),rotor.direction()));
            String issue=WorkshopPlacement.wheelIssue(design.cells(),slot,panel);
            if(design.cells().size()>=WorkshopDesign.LIMIT)issue=UiText.t("Límite de bloques");
            Cell anchor=WindmillGuide.neighbors(slot,rotor.axis()).stream().filter(rotor.members()::contains).findFirst().orElse(rotor.hub());
            return new WorkshopPlacement.Choice(slot,panel,anchor,0,true,issue.isEmpty(),issue);
        }
        // Depth varies as the mouse moves over a face; compare only anchor/face, not depth.
        boolean sameFace=h==null?lastPlacementHit==null:lastPlacementHit!=null&&h.cell().equals(lastPlacementHit.cell())&&Objects.equals(h.adjacent(),lastPlacementHit.adjacent());
        if(!sameFace||!Objects.equals(plane,lastPlacementPlane)||!Objects.equals(brush,lastPlacementBrush))placementIndex=0;
        var previous=placementChoices.isEmpty()?null:placementChoices.get(Math.floorMod(placementIndex,placementChoices.size()));
        lastPlacementHit=h;lastPlacementPlane=plane;lastPlacementBrush=brush;
        BlockState wrapped=h==null||!wrapCasing?null:WorkshopCasing.wrap(brush,design.get(h.cell()),h.cell(),design.cells(),scene.virtualLevel());
        if(wrapped!=null)placementChoices=List.of(new WorkshopPlacement.Choice(h.cell(),wrapped,h.cell(),1,true,true,"Revestir"));
        else placementChoices=WorkshopPlacement.choices(scene.effectiveStates(),scene.virtualLevel(),brush,c,h,plane,x,y,smartPlacement);
        if(placementChoices.isEmpty())return null;
        if(placementIndex!=0&&sameFace&&previous!=null){int i=placementChoices.indexOf(previous);if(i>=0)placementIndex=i;}
        placementIndex=Math.floorMod(placementIndex,placementChoices.size());return placementChoices.get(placementIndex);
    }
    private void toggleSmart(){smartPlacement=!smartPlacement;placementIndex=0;message=smartPlacement?UiText.t("Enlace inteligente · Tab alterna posiciones · G: manual"):UiText.t("Colocación manual · R gira el pincel · G: inteligente");}
    private void faceOutline(GuiGraphics g,WorkshopCamera c,WorkshopCamera.Hit h,int color){
        if(h==null||h.adjacent()==null)return;Cell p=h.cell();Cell q=h.adjacent();int axis=p.x()!=q.x()?0:p.y()!=q.y()?1:2;
        double[] origin={p.x(),p.y(),p.z()};int[] d={q.x()-p.x(),q.y()-p.y(),q.z()-p.z()};if(d[axis]>0)origin[axis]++;
        int u=(axis+1)%3,v=(axis+2)%3;for(int j=0;j<4;j++){double[] a=origin.clone(),b=origin.clone();a[u]+=j==1||j==2?1:0;a[v]+=j>=2?1:0;int k=(j+1)%4;b[u]+=k==1||k==2?1:0;b[v]+=k>=2?1:0;segment(g,c.project(a[0],a[1],a[2]),c.project(b[0],b[1],b[2]),color);}
    }
    private void connectionGuide(GuiGraphics g,WorkshopCamera c,WorkshopPlacement.Choice choice,int color){
        if(choice.anchor()==null||!choice.connected())return;Cell a=choice.anchor(),b=choice.cell();var start=c.project(a.x()+.5,a.y()+.5,a.z()+.5);var end=c.project(b.x()+.5,b.y()+.5,b.z()+.5);
        for(int i=0;i<8;i+=2){double t=i/8d,u=(i+1)/8d;segment(g,new WorkshopCamera.V(start.x()+(end.x()-start.x())*t,start.y()+(end.y()-start.y())*t,0),new WorkshopCamera.V(start.x()+(end.x()-start.x())*u,start.y()+(end.y()-start.y())*u,0),color);}
    }
    private void segment(GuiGraphics g,WorkshopCamera.V a,WorkshopCamera.V b,int color){double dx=b.x()-a.x(),dy=b.y()-a.y();double length=Math.hypot(dx,dy);if(length<.1)return;g.pose().pushPose();g.pose().translate(a.x(),a.y(),0);g.pose().mulPose(Axis.ZP.rotationDegrees((float)Math.toDegrees(Math.atan2(dy,dx))));g.fill(0,0,(int)Math.ceil(length),1,color);g.pose().popPose();}
    private void outline(GuiGraphics g,WorkshopCamera c,Cell p,int color){if(p==null)return;for(int axis=0;axis<3;axis++)for(int u=0;u<2;u++)for(int v=0;v<2;v++){double[] a={p.x(),p.y(),p.z()};a[(axis+1)%3]+=u;a[(axis+2)%3]+=v;double[] b=a.clone();b[axis]++;segment(g,c.project(a[0],a[1],a[2]),c.project(b[0],b[1],b[2]),color);}}
    private void render3d(GuiGraphics g,int mx,int my,float dt){
        WorkshopCamera c=camera();var shown=visibleCells();scene.advanceFrame();scene.motorSpeeds(design.motorSettings());scene.sync(minecraft,design.cells(),design.links());scene.updateBeltTest();
        // Cull only known compact models; long chain/contraption renderers stay visible.
        if(shown.size()>64){var visible=new LinkedHashMap<Cell,BlockState>();for(var e:shown.entrySet()){var state=e.getValue();boolean compact=WorkshopPlacement.plain(state)||io.github.engineeringlogbook.core.CasingRules.parts(WorkshopMechanics.id(state))!=null||!state.hasBlockEntity()&&WorkshopMechanics.id(state).startsWith("minecraft:");if(scene.rotorMember(e.getKey())||!compact||io.github.engineeringlogbook.core.WorkshopVisibility.intersects(c,e.getKey(),2.0,lx+3,top+16,rx-3,bottom-2))visible.put(e.getKey(),state);}shown=visible;}
        var placement=placementChoice(mx,my);
        if(placement!=null&&placement.valid()&&placement.reason().equals("Revestir")){shown=new LinkedHashMap<>(shown);shown.remove(placement.cell());}
        if(placement!=null&&placement.valid())ghost.syncGhost(minecraft,scene.effectiveStates(),placement.cell(),placement.state());
        g.enableScissor(lx+3,top+16,rx-3,bottom-2);
        try{
            fill(g,lx+3,top+16,rx-lx-6,bottom-top-18,0xffd6e0d9);
            for(int i=0;i<=32;i++){int color=i%4==0?0xff819b91:0xffb3c6bd;segment(g,c.project(i,layer,0),c.project(i,layer,32),color);segment(g,c.project(0,layer,i),c.project(32,layer,i),color);}g.flush();
            g.pose().pushPose();
            try(var clock=scene.animationClock()){RenderSystem.enableDepthTest();RenderSystem.depthMask(true);if(flatLight)Lighting.setupForFlatItems();else Lighting.setupFor3DItems();g.pose().translate(c.screenX(),c.screenY(),350);float scale=(float)c.scale();g.pose().scale(scale,scale,Math.min(scale,5f));g.pose().mulPose(Axis.XP.rotationDegrees(pitch));g.pose().mulPose(Axis.YP.rotationDegrees(yaw));g.pose().mulPose(new org.joml.Matrix4f().scaling(1,-1,1));g.pose().translate(-c.cx(),-c.cy(),-c.cz());
                // Render actual chunk layers instead of routing every block through its item model.
                for(RenderType type:scene.renderLayers()){
                    if(type==RenderType.translucent())continue;
                    for(var e:shown.entrySet()){Cell p=e.getKey();g.pose().pushPose();try{scene.poseCell(g,p);scene.renderLayer(minecraft,g,p,e.getValue(),type);}finally{g.pose().popPose();}}
                    g.flush();
                }
                for(var e:shown.entrySet()){Cell p=e.getKey();g.pose().pushPose();try{scene.poseCell(g,p);scene.render(minecraft,g,p,e.getValue(),scene.animationPartial());}finally{g.pose().popPose();}}
                g.flush();
                var transparent=new ArrayList<>(shown.entrySet());
                transparent.sort(Comparator.comparingDouble((Map.Entry<Cell,BlockState> e)->c.project(e.getKey().x()+.5,e.getKey().y()+.5,e.getKey().z()+.5).z()));
                for(var e:transparent){Cell p=e.getKey();g.pose().pushPose();try{scene.poseCell(g,p);scene.renderLayer(minecraft,g,p,e.getValue(),RenderType.translucent());}finally{g.pose().popPose();}}
                g.flush();
                // Draw the exact oriented candidate as a real model, isolated from the design and its kinetics.
                if(placement!=null&&placement.valid()){
                    ghost.advanceFrame();
                    Cell p=placement.cell();g.pose().pushPose();try{g.pose().translate(p.x(),p.y(),p.z());
                        for(RenderType type:ghost.renderLayers())if(type!=RenderType.translucent()){ghost.renderLayer(minecraft,g,p,placement.state(),type);g.flush();}
                        try(var ghostClock=ghost.animationClock()){ghost.render(minecraft,g,p,placement.state(),ghost.animationPartial());}g.flush();ghost.renderLayer(minecraft,g,p,placement.state(),RenderType.translucent());g.flush();
                    }finally{g.pose().popPose();}
                }
            }finally{g.pose().popPose();Lighting.setupFor3DItems();}
            // Overlay remains readable even if the underlying special model failed.
            g.pose().pushPose();try{g.pose().translate(0,0,800);for(var e:shown.entrySet())if(scene.missing(e.getKey(),e.getValue()))outline(g,c,e.getKey(),0xffb26b32);else if(!e.getValue().getFluidState().isEmpty()&&e.getValue().getRenderShape()==net.minecraft.world.level.block.RenderShape.INVISIBLE)outline(g,c,e.getKey(),0xff438cb5);if(technicalView!=0)renderTechnical(g,c,shown);outline(g,c,beltStart,0xff287f9d);outline(g,c,chainStart,0xff287f9d);if(chainMode&&chainStart!=null){var ch=hit(mx,my);if(ch!=null&&WorkshopMechanics.conveyor(design.get(ch.cell()))){Cell q=ch.cell();int co=chainIssue(chainStart,q).isEmpty()?0xff35a66d:0xffc24d37;segment(g,c.project(chainStart.x()+.5,chainStart.y()+.5,chainStart.z()+.5),c.project(q.x()+.5,q.y()+.5,q.z()+.5),co);}}outline(g,c,selected!=null&&design.get(selected)!=null?selected:null,0xffb89636);for(Cell q:multi)if(visible(q))outline(g,c,q,0xff3e9f87);
                if(selected!=null&&visible(selected)&&design.get(selected)!=null&&editSelected)for(var link:scene.links(selected)){
                    Cell q=link.to();if(!visible(q))continue;int col=Math.abs(scene.speed(selected))>.001?0xff35a66d:0xff567eac;
                    outline(g,c,q,col);segment(g,c.project(selected.x()+.5,selected.y()+.5,selected.z()+.5),c.project(q.x()+.5,q.y()+.5,q.z()+.5),col);
                }if(windmillGuide)drawWindmillGuide(g,c);
                var hit=hit(mx,my);outline(g,c,hit==null?null:hit.cell(),0xff8d4c33);if(placement!=null){int color=!placement.valid()?0xffc24d37:placement.connected()?0xff35a66d:0xff258da5;faceOutline(g,c,hit,color);outline(g,c,placement.cell(),color);if(WorkshopMechanics.sourceKind(placement.state())==io.github.engineeringlogbook.core.PowerSources.Kind.LARGE_WATER){var axis=WorkshopPlacement.axis(placement.state());if(axis!=null)for(Cell q:io.github.engineeringlogbook.core.WheelSpace.footprint(placement.cell(),axis))if(q.valid())outline(g,c,q,color);}connectionGuide(g,c,placement,color);}g.flush();}finally{g.pose().popPose();}
        }finally{g.disableScissor();}
        if(placement!=null){String status=!placement.valid()?UiText.legacy(placement.reason()):placement.reason().equals("Revestir")?UiText.t("Revestir · U coloca caja"):placement.connected()?UiText.t("Conexión prevista")+(placement.ratio()==0?"":UiText.t(" · relación ")+String.format(Locale.ROOT,"%+.2f",placement.ratio())):UiText.t("Colocación libre");
            String line=status+" · "+placement.state().getBlock().getName().getString()+" · "+WorkshopMechanics.orientation(placement.state())+(placementChoices.size()>1?" · Tab "+(placementIndex+1)+"/"+placementChoices.size():"");
            fill(g,lx+5,top+18,rx-lx-10,13,0xfff4e8cc);text(g,line,lx+8,top+20,placement.valid()?INK:0xffa43f2e,rx-lx-16);}
        text(g,(scene.worldModels()?UiText.t("MUNDO"):"COMPAT")+" · "+scene.connections()+UiText.t(" enlaces · ")+scene.active()+UiText.t(" activos · cintas ")+scene.activeBelts()+"/"+scene.beltCount()+" · "+scene.conflicts()+UiText.t(" conflictos")+(flatLight?UiText.t(" · luz plana"):"")+(scene.incomplete()?UiText.t(" · revisar log"):"")+ (scene.overloaded()>0?" · "+scene.overloaded()+UiText.t(" sobrecargas"):"")+(scene.kineticAvailable()?"":UiText.t(" · cinética no disponible")),lx+7,bottom-11,MUTED,rx-lx-14);
    }
    private List<Map.Entry<Block,Integer>> bill(){Map<Block,Integer> counts=new HashMap<>();design.cells().values().forEach(v->WorkshopCasing.count(v,counts));var list=new ArrayList<>(counts.entrySet());list.sort(Comparator.comparing(e->id(e.getKey())));return list;}
    private void renderTechnical(GuiGraphics g,WorkshopCamera camera,Map<Cell,BlockState> shown){
        boolean labels=camera.scale()>=22;int count=0;for(Cell p:shown.keySet()){var net=scene.network(p);if(net==null)continue;double rpm=scene.speed(p);int color=0xff527e94;String label="";
            if(technicalView==1){color=Math.abs(rpm)>.001?0xff38976e:0xff8a8c8b;label=String.format(Locale.ROOT,"%.0f",rpm);}
            else if(technicalView==2){color=net.unknown()?0xff8a8c8b:net.overloaded()?0xffb74437:0xff38976e;label=net.unknown()?"?":net.capacity()>0?String.format(Locale.ROOT,"%.0f%%",100*net.impact()/net.capacity()):"0 SU";}
            else {if(!net.conflict()&&!net.overloaded())continue;color=0xffbc4d3b;label=net.conflict()?"RPM!":"SU!";}
            outline(g,camera,p,color);if(labels&&count++<256){var v=camera.project(p.x()+.5,p.y()+.75,p.z()+.5);int x=(int)v.x()-bookFont.width(label)/2,y=(int)v.y();fill(g,x-2,y-2,bookFont.width(label)+4,bookFont.lineHeight+3,0xeef4e8cc);g.drawString(bookFont,label,x,y,color,false);}}
    }
    private BlockState inspected(){BlockState state=editSelected&&selected!=null?design.get(selected):null;return state==null?brush:state;}
    private List<Property<?>> props(){var out=new ArrayList<Property<?>>(inspected().getProperties());out.sort(Comparator.comparing(Property::getName));return out;}
    private int propertyTop(){return top+((bottom-top)>=155?101:51);}
    private void renderRight(GuiGraphics g,int mx,int my){int x=rx+6,w=width-rx-16;g.enableScissor(rx+3,top+1,width-9,bottom-1);
        if(windmillGuide){renderWindmillPanel(g,mx,my,x,w);}
        else if(diagnostics){text(g,UiText.t("DIAGNÓSTICO"),x,top+4,GOLD,w);int y=top+20;var lines=scene.diagnostics().split("\n");for(int i=reportOffset;i<lines.length&&y+13<bottom;i++){text(g,lines[i],x,y,INK,w);y+=13;}text(g,UiText.t("Ctrl+D: copiar informe"),x,y+3,MUTED,w);}
        else if(requirements){text(g,UiText.t("PROYECTO VINCULADO"),x,top+4,GOLD,w);Map<String,Integer> actual=new HashMap<>();for(var entry:bill())actual.put(id(entry.getKey()),entry.getValue());int y=top+20;for(var e:new TreeMap<>(required).entrySet().stream().skip(reportOffset).toList()){if(y+24>=bottom)break;long count=actual.getOrDefault(e.getKey(),0);if(e.getKey().equals("minecraft:water_bucket"))count=actual.getOrDefault("minecraft:water",0);text(g,e.getKey().replace("create:","").replace("minecraft:",""),x,y,INK,w);text(g,count+" / "+e.getValue(),x,y+11,count>=e.getValue()?0xff376849:GOLD,w);y+=25;}}
        else if(files){renderFiles(g,mx,my,x,w);}
        else if(materials){text(g,UiText.t("MATERIALES · ")+design.cells().size(),x,top+4,GOLD,w);text(g,UiText.t("Ctrl+C: copiar lista"),x,top+17,MUTED,w);var bill=bill();for(int i=0;i<rightRows()&&i+matOffset<bill.size();i++){var e=bill.get(i+matOffset);int y=top+30+i*17;icon(g,e.getKey().defaultBlockState(),x,y,15);text(g,e.getValue()+" × "+e.getKey().getName().getString(),x+17,y+4,INK,w-17);}}
        else{BlockState inspected=inspected();boolean editing=editSelected&&selected!=null&&design.get(selected)!=null;text(g,editing?UiText.t("EDITAR BLOQUE"):UiText.t("PINCEL"),x,top+4,GOLD,w);icon(g,inspected,x,top+17,20);text(g,inspected.getBlock().getName().getString(),x+23,top+19,INK,w-23);text(g,editing?(String.format(Locale.ROOT,"%.1f RPM",scene.speed(selected))+" · "+scene.links(selected).size()+UiText.t(" enlaces")):WorkshopCasing.casing(brush)?(wrapCasing?UiText.t("U: Revestir activo"):UiText.t("U: Caja libre")):UiText.t("Clic: cambiar pincel"),x,top+39,MUTED,w);
            if((WorkshopWindmill.bearing(inspected)||WorkshopWindmill.hub(inspected)||WorkshopWindmill.sail(inspected))&&propertyTop()>top+51&&!editing){text(g,UiText.t("Bearing → bloque de unión → velas · Ctrl+E ensambla"),x,top+51,MUTED,w);}
            var rotor=editing?scene.windmill(selected):null;var net=editing?scene.network(selected):null;if(net!=null&&rotor==null&&propertyTop()>top+51){text(g,UiText.t("Red #")+net.id()+" · "+net.size()+UiText.t(" piezas"),x,top+51,INK,w);text(g,net.unknown()?UiText.t("Estrés no disponible"):String.format(Locale.ROOT,"SU %.0f / %.0f",net.impact(),net.capacity()),x,top+63,net.overloaded()?0xffa43f2e:MUTED,w);text(g,net.conflict()?UiText.t("Conflicto RPM"):net.overloaded()?scene.stressEnabled()?UiText.t("Sobrecarga: parada"):UiText.t("Sobrecarga estimada"):net.sources().size()+UiText.t(" fuentes"),x,top+75,MUTED,w);}
            if(rotor!=null&&propertyTop()>top+51){text(g,UiText.t("Velas: ")+rotor.sails()+" / "+WorkshopWindmill.minimum(),x,top+51,INK,w);text(g,rotor.valid()?UiText.t("RPM por velas: ")+Math.abs(rotor.rpm(1,WorkshopWindmill.perRpm())):UiText.legacy(rotor.issue()),x,top+63,rotor.valid()?MUTED:0xffa43f2e,w);if(net!=null)text(g,net.unknown()?UiText.t("Estrés no disponible"):String.format(Locale.ROOT,"SU %.0f / %.0f",net.impact(),net.capacity()),x,top+75,MUTED,w);}
            if(editing&&propertyTop()>top+51&&WorkshopMechanics.configurable(inspected))text(g,WorkshopWindmill.bearing(inspected)?UiText.t("Ctrl+E: activar · O: invertir"):WorkshopMechanics.controller(inspected)?UiText.t("Objetivo: ")+motorAt(selected,16)+" RPM · K":WorkshopSteam.engine(inspected)&&net==null?UiText.t("Eje perpendicular a 2 bloques"):UiText.t("K: ajuste exacto · O: ciclo"),x,top+87,GOLD,w);
            List<Property<?>> props=props();for(int i=0;i<Math.max(0,(bottom-propertyTop()-8)/17)&&i+propOffset<props.size();i++){Property<?> p=props.get(i+propOffset);int y=propertyTop()+i*17;fill(g,x,y,w,15,0xffdfc38d);text(g,p.getName()+": "+value(editing?scene.state(selected,inspected):inspected,p),x+2,y+4,INK,w-4);}}
        g.disableScissor();
    }
    private static <T extends Comparable<T>> String value(BlockState s,Property<T> p){return p.getName(s.getValue(p));}
    private static <T extends Comparable<T>> BlockState cycle(BlockState s,Property<T> p){return s.cycle(p);}
    private Cell cellAt(double mx,double my){if(preview||mx<gridX||my<gridY||mx>=gridX+span*cellSize||my>=gridY+span*cellSize)return null;return new Cell(offsetX+(int)(mx-gridX)/cellSize,layer,offsetZ+(int)(my-gridY)/cellSize);}
    private void changed(){multi.retainAll(design.cells().keySet());scene.motorSpeeds(design.motorSettings());draftPending=true;if(beltStart!=null&&design.get(beltStart)==null)beltStart=null;if(chainStart!=null&&design.get(chainStart)==null)chainStart=null;if(selected==null||design.get(selected)==null)editSelected=false;scene.invalidate();dirty=true;confirmNew=false;message=UiText.t("Diseño modificado · Guarda antes de salir de la Bitácora.");}
    @Override public boolean mouseClicked(double mx,double my,int button){if(shortcutPanel){if(button==0&&(mx<shortcutX()||mx>=shortcutX()+shortcutW()||my<shortcutY()||my>=shortcutY()+shortcutH()||mx>=shortcutX()+shortcutW()-26&&my<shortcutY()+22))toggleShortcuts();return true;}design.endStroke();lastPaint=null;painting=false;orbiting=false;if(super.mouseClicked(mx,my,button))return true;if(preview&&inView(mx,my)){setFocused(null);search.setFocused(false);name.setFocused(false);var h=hit(mx,my);if(button==1&&chainMode){chainStart=null;message=UiText.t("Cadena: selección cancelada");return true;}if(button==1&&beltMode){beltStart=null;message=UiText.t("Conexión cancelada · selecciona el primer eje");return true;}if(button==1){orbiting=true;dragged=false;pressX=mx;pressY=my;return true;}if(button==2){if(h!=null)selectCell(h.cell());else panning=true;return true;}if(button==0){if(windmillGuide&&h!=null&&!hasControlDown()&&!hasShiftDown()&&WorkshopWindmill.bearing(design.get(h.cell()))&&(!WorkshopWindmill.sail(brush)||guideBearing==null)){guideBearing=h.cell();guideOffset=0;message=UiText.t("Molino seleccionado · usa el panel de montaje");return true;}if(hasControlDown()&&h!=null&&!chainMode&&!beltMode){toggleMulti(h.cell());return true;}if(chainMode){if(h!=null)chainClick(h.cell());else message=UiText.t("Selecciona un transportador de cadena");return true;}if(beltMode){if(h!=null)beltClick(h.cell());else message=UiText.t("Selecciona un eje existente");return true;}if(h!=null&&(selectMode||hasShiftDown())){if(hasShiftDown()&&WorkshopMechanics.interactable(design.get(h.cell()))){focusForInteraction(h.cell());toggleInteraction();return true;}selectCell(h.cell());return true;}if(selectMode)return true;if(WorkshopMechanics.belt(brush)){setTool(false,true);if(h!=null)beltClick(h.cell());return true;}scene.sync(minecraft,design.cells(),design.links());var candidate=placementChoice(mx,my);if(candidate!=null){if(!candidate.valid()){message=candidate.reason();return true;}Cell p=candidate.cell();if(windmillGuide&&WorkshopWindmill.sail(brush)&&guideBearing!=null){var rotor=guideRotor();if(guideEditable(rotor))commitRotorEdits(rotor,Map.of(p,candidate.state()),UiText.t("Vela añadida"));return true;}selected=p;editSelected=false;if(putNormalized(p,candidate.state())){if(windmillGuide&&WorkshopWindmill.bearing(candidate.state()))guideBearing=p;changed();message=candidate.reason().equals("Revestir")?UiText.t("Revestimiento aplicado · conserva conexiones · Ctrl+Z deshace"):WorkshopMechanics.belt(candidate.state())&&candidate.cell().equals(candidate.anchor())?UiText.t("Polea insertada en cinta"):candidate.connected()?UiText.t("Pieza conectada · ")+WorkshopMechanics.orientation(candidate.state()):UiText.t("Pieza colocada");}else message=UiText.t("No se pudo colocar");placementIndex=0;}else if(windmillGuide&&WorkshopWindmill.sail(brush)){message=UiText.t("Apunta a una casilla azul del rotor; coloca primero el bloque de unión");}return true;}}
        if(mx>=10&&mx<lx-4&&my>=top+16&&my<bottom){int i=listOffset+(int)(my-top-16)/19;if(i<listOffset+listRows()&&i<matches.size()){brush=defaultBrush(matches.get(i));placementIndex=0;setTool(false,WorkshopMechanics.belt(brush));editSelected=false;propOffset=0;materials=false;files=false;if(!beltMode)message=WorkshopCasing.casing(brush)?casingHint():UiText.t("Pincel: ")+brush.getBlock().getName().getString();return true;}}
        if(mx>=rx+3&&mx<width-9&&my>=top&&my<bottom){if(windmillGuide){if(button==0){if(my>=bottom-23&&my<bottom-5&&mx>=rx+6&&mx<width-10){guideToggle();return true;}int i=guideOffset+(int)(my-top-23)/18;var rows=windmillRows();if(my>=top+23&&my<top+23+guideRowsVisible()*18&&(my-top-23)%18<16&&i>=0&&i<rows.size()&&rows.get(i).action()!=null)rows.get(i).action().run();}return true;}if(files){if(button!=0)return true;if(my>=top+17&&my<top+34){browseFiles(mx>=rx+6+(width-rx-16)/2);return true;}if(nativeFiles&&importPreview!=null&&my>=bottom-21&&my<bottom-4){confirmImport();return true;}if(my>=fileListTop()&&my<fileListBottom()){int i=fileOffset+(int)(my-fileListTop())/17;if(i<fileOffset+fileRows()&&i<saved.size())chooseFile(saved.get(i));}return true;}if(!files&&!materials&&!diagnostics&&!requirements&&button==0&&my>=top+84&&my<propertyTop()&&editSelected&&WorkshopMechanics.configurable(inspected())){configureSpeed();return true;}if(!files&&!materials&&!diagnostics&&!requirements&&my>=propertyTop()){int i=propOffset+(int)(my-propertyTop())/17;var props=props();if(i<props.size()){if((WorkshopMechanics.belt(inspected())&&Set.of("part","slope","facing").contains(props.get(i).getName()))||((WorkshopTopology.chain(inspected())||WorkshopTopology.gantry(inspected()))&&props.get(i).getName().equals("part"))){message=UiText.t("Reconstruye la cinta para cambiar su trayectoria");return true;}BlockState next=cycle(inspected(),props.get(i));if(editSelected&&selected!=null&&design.get(selected)!=null){if(applyOrientation(selected,next))changed();}else {brush=next;smartPlacement=false;placementIndex=0;}}return true;}}
        Cell p=cellAt(mx,my);if(p!=null){if(button==0&&hasControlDown()&&design.get(p)!=null&&!chainMode&&!beltMode){toggleMulti(p);return true;}if(button==0&&chainMode){chainClick(p);return true;}if(button==0&&(beltMode||WorkshopMechanics.belt(brush)&&!selectMode)){if(!beltMode)setTool(false,true);beltClick(p);return true;}if(button==0&&hasShiftDown()&&WorkshopMechanics.interactable(design.get(p))){focusForInteraction(p);toggleInteraction();return true;}if(button==0&&selectMode){if(design.get(p)!=null)selectCell(p);return true;}if(button==1&&WorkshopMechanics.belt(design.get(p))){removeCell(p);return true;}selected=p;if(button==2){BlockState s=design.get(p);if(s!=null){brush=s;editSelected=true;propOffset=0;materials=false;files=false;}return true;}if(button==0&&design.get(p)!=null){BlockState wrapped=wrapCasing?WorkshopCasing.wrap(brush,design.get(p),p,design.cells(),scene.virtualLevel()):null;if(wrapped!=null){if(putNormalized(p,wrapped)){changed();message=UiText.t("Revestimiento aplicado · Ctrl+Z deshace");}return true;}selectCell(p);return true;}if(button==0||button==1){editSelected=false;painting=true;lastPaint=p;design.beginStroke();if(button==0&&!WorkshopPlacement.wheelIssue(design.cells(),p,brush).isEmpty()){message=WorkshopPlacement.wheelIssue(design.cells(),p,brush);design.endStroke();painting=false;return true;}if(design.put(p,button==0?brush:null))changed();else if(button==0&&design.get(p)==null)message=UiText.t("Límite de ")+WorkshopDesign.LIMIT+UiText.t(" bloques");return true;}}return false;
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){if(shortcutPanel)return true;if(preview&&panning&&button==2){var c=camera();var a=c.unproject(c.screenX(),c.screenY(),0);var b=c.unproject(c.screenX()-dx,c.screenY()-dy,0);cameraX+=b.x()-a.x();cameraY+=b.y()-a.y();cameraZ+=b.z()-a.z();return true;}if(preview&&orbiting&&button==1){if(!dragged&&Math.hypot(mx-pressX,my-pressY)<3)return true;dragged=true;yaw=(yaw+(float)dx)%360;pitch=Math.max(-85,Math.min(-8,pitch+(float)dy));return true;}if(!preview&&painting&&(button==0||button==1)){Cell p=cellAt(mx,my);if(p!=null){if(button==1&&WorkshopMechanics.belt(design.get(p))){design.endStroke();removeCell(p);painting=false;return true;}selected=p;if(button==0){if(design.paintLineChecked(lastPaint==null||lastPaint.y()!=p.y()?p:lastPaint,p,brush,q->WorkshopPlacement.wheelIssue(design.cells(),q,brush).isEmpty()))changed();}else if(design.paintLineEmpty(lastPaint==null||lastPaint.y()!=p.y()?p:lastPaint,p,null))changed();lastPaint=p;return true;}lastPaint=null;}return super.mouseDragged(mx,my,button,dx,dy);}
    @Override public boolean mouseReleased(double mx,double my,int button){if(shortcutPanel)return true;if(button==2)panning=false;if(preview&&orbiting&&button==1){orbiting=false;if(!dragged&&inView(mx,my)){var h=hit(mx,my);if(h!=null)removeCell(h.cell());}return true;}if(painting)normalizeDesign();design.endStroke();lastPaint=null;painting=false;orbiting=false;return super.mouseReleased(mx,my,button);}
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){if(shortcutPanel){scrollShortcuts(-(int)Math.signum(sy)*3);return true;}int step=(int)Math.signum(sy);if(my>=top&&my<bottom){if(mx<lx){listOffset=Math.max(0,Math.min(Math.max(0,matches.size()-listRows()),listOffset-step*3));return true;}if(mx>rx){if(windmillGuide){guideOffset=Math.max(0,Math.min(Math.max(0,windmillRows().size()-guideRowsVisible()),guideOffset-step));return true;}if(diagnostics||requirements){int size=diagnostics?scene.diagnostics().split("\n").length:required.size();reportOffset=Math.max(0,Math.min(Math.max(0,size-1),reportOffset-step));}else if(files)fileOffset=Math.max(0,Math.min(Math.max(0,saved.size()-fileRows()),fileOffset-step));else if(materials)matOffset=Math.max(0,Math.min(Math.max(0,bill().size()-rightRows()),matOffset-step));else propOffset=Math.max(0,Math.min(Math.max(0,props().size()-Math.max(1,(bottom-propertyTop()-8)/17)),propOffset-step));return true;}if(preview){var old=camera().unproject(mx,my,0);viewZoom=Math.max(.15f,Math.min(8f,viewZoom*(float)Math.pow(1.15,sy)));var next=camera().unproject(mx,my,0);cameraX+=old.x()-next.x();cameraY+=old.y()-next.y();cameraZ+=old.z()-next.z();}else{design.endStroke();painting=false;lastPaint=null;setLayer(layer+step);}return true;}return super.mouseScrolled(mx,my,sx,sy);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==290){toggleShortcuts();return true;}if(key==76&&(mods&3)==3){comparison();return true;}if(shortcutPanel){if(key==256)toggleShortcuts();else if(key==264||key==265||key==266||key==267)scrollShortcuts(key==264?1:key==265?-1:key==266?-shortcutRows():shortcutRows());return true;}if(key==87&&(mods&2)!=0){toggleWindmillGuide();return true;}if(key==69&&(mods&2)!=0&&inView(pointerX,pointerY)){search.setFocused(false);name.setFocused(false);setFocused(null);interactAtPointer();return true;}if(search.isFocused()||name.isFocused())return super.keyPressed(key,scan,mods);if(key==256&&windmillGuide){windmillGuide=false;return true;}if((mods&2)!=0&&(key==90||key==89)){if(key==90?design.undo():design.redo())changed();return true;}if((mods&2)!=0&&key==83){save();return true;}if((mods&2)!=0&&key==68){minecraft.keyboardHandler.setClipboard(scene.diagnostics());windmillGuide=false;diagnostics=true;reportOffset=0;files=false;materials=false;requirements=false;message=UiText.t("Diagnóstico copiado");return true;}if((mods&2)!=0&&key==74){transformGroup(true);return true;}if((mods&2)!=0&&key==65){multi.clear();multi.addAll(visibleCells().keySet());if(!multi.isEmpty()){selected=multi.iterator().next();editSelected=true;}message=UiText.t("Selección visible: ")+multi.size()+UiText.t(" bloques");return true;}if((mods&2)!=0&&key==77){transformGroup((mods&1)!=0?io.github.engineeringlogbook.core.GroupEdit.Operation.MIRROR_Z:io.github.engineeringlogbook.core.GroupEdit.Operation.MIRROR_X);return true;}if((mods&2)!=0&&key>=262&&key<=265&&!multi.isEmpty()){transformGroup(switch(key){case 262->io.github.engineeringlogbook.core.GroupEdit.Operation.MOVE_X_POS;case 263->io.github.engineeringlogbook.core.GroupEdit.Operation.MOVE_X_NEG;case 264->io.github.engineeringlogbook.core.GroupEdit.Operation.MOVE_Z_NEG;default->io.github.engineeringlogbook.core.GroupEdit.Operation.MOVE_Z_POS;});return true;}if((mods&2)!=0&&(key==266||key==267)&&!multi.isEmpty()){transformGroup(key==266?io.github.engineeringlogbook.core.GroupEdit.Operation.MOVE_UP:io.github.engineeringlogbook.core.GroupEdit.Operation.MOVE_DOWN);return true;}if((mods&2)!=0&&key==66){selectRegion();return true;}if((mods&2)!=0&&key==78){selectNetwork();return true;}if(key==75){configureSpeed();return true;}if(key==74&&(mods&2)==0){technicalView=(technicalView+1)%4;message=UiText.t("Vista técnica: ")+new String[]{"Normal","RPM",UiText.t("Estrés"),"Conflictos"}[technicalView];return true;}if(key==85){toggleCasing();return true;}if(key==72){cycleLayers();return true;}if(key==77){measure();return true;}if(key==82&&!multi.isEmpty()){transformGroup(false);return true;}if(key==256&&!multi.isEmpty()){multi.clear();return true;}if(key==67&&(mods&2)!=0&&materials){StringBuilder out=new StringBuilder(designName).append("\n");for(var e:bill())out.append(e.getValue()).append(" × ").append(e.getKey().getName().getString()).append(" [").append(id(e.getKey())).append("]\n");minecraft.keyboardHandler.setClipboard(out.toString());message=UiText.t("Materiales copiados");return true;}if(key==76){flatLight=!flatLight;message=flatLight?UiText.t("Iluminación plana de inspección"):UiText.t("Iluminación 3D");return true;}if(key==71){toggleSmart();return true;}if(key==258&&preview&&!beltMode&&!selectMode&&!placementChoices.isEmpty()){placementIndex=Math.floorMod(placementIndex+1,placementChoices.size());return true;}if(key==67){armChain();return true;}if(key==66){armBelt();return true;}if(key==69){if((mods&2)!=0)interactAtPointer();else toggleInteraction();return true;}if(key==73){scene.toggleStress();message=scene.stressEnabled()?UiText.t("Estrés aplicado: redes sobrecargadas se detienen"):UiText.t("Estrés informativo: prueba sin límites de energía");return true;}if(key==80){toggleRun();return true;}if(key==79){cycleRpm();return true;}if(key==84){toggleBeltTest();return true;}if(key==86){toggleRenderer();return true;}if(key==70&&preview){fitCamera();return true;}if(key==82){rotateCurrent();return true;}if(key==88){setTool(!selectMode,false);return true;}if(key==256&&(beltMode||chainMode)){setTool(false,false);return true;}if(key==261&&!multi.isEmpty()){removeMulti();return true;}if(key==261&&selected!=null){removeCell(selected);return true;}if(preview&&key>=262&&key<=265){var c=camera();var a=c.unproject(c.screenX(),c.screenY(),0);var b=c.unproject(c.screenX()+(key==262?24:key==263?-24:0),c.screenY()+(key==264?24:key==265?-24:0),0);cameraX+=b.x()-a.x();cameraY+=b.y()-a.y();cameraZ+=b.z()-a.z();return true;}if(key==262)offsetX=Math.min(32-span,offsetX+Math.max(1,span/2));else if(key==263)offsetX=Math.max(0,offsetX-Math.max(1,span/2));else if(key==264)offsetZ=Math.min(32-span,offsetZ+Math.max(1,span/2));else if(key==265)offsetZ=Math.max(0,offsetZ-Math.max(1,span/2));else return super.keyPressed(key,scan,mods);return true;}
    @Override public boolean charTyped(char c,int mods){return shortcutPanel||super.charTyped(c,mods);}
    private void toggleCasing(){wrapCasing=!wrapCasing;placementIndex=0;message=casingHint();}
    private String casingHint(){return wrapCasing?UiText.t("Carcasa: revestir engranaje/eje · U coloca caja libre"):UiText.t("Carcasa: colocar caja libre · U reviste");}
    private void toggleShortcuts(){shortcutPanel=!shortcutPanel;setFocused(null);search.setFocused(false);name.setFocused(false);painting=false;orbiting=false;panning=false;design.endStroke();if(shortcutPanel)shortcutOffset=0;}
    private int shortcutW(){return Math.min(330,width-24);}
    private int shortcutH(){return Math.min(310,height-24);}
    private int shortcutX(){return width-12-shortcutW();}
    private int shortcutY(){return Math.min(27,(height-shortcutH())/2);}
    private int shortcutRows(){return Math.max(1,(shortcutH()-43)/15);}
    private void scrollShortcuts(int n){shortcutOffset=Math.max(0,Math.min(Math.max(0,WorkshopShortcuts.ENTRIES.size()-shortcutRows()),shortcutOffset+n));}
    private void renderShortcuts(GuiGraphics g){
        int x=shortcutX(),y=shortcutY(),w=shortcutW(),h=shortcutH();g.flush();g.pose().pushPose();try{g.pose().translate(0,0,1000);
        fill(g,0,0,width,height,0x55000000);fill(g,x+3,y+4,w,h,0x70473526);BookSkin.panel(g,x,y,w,h,0xfff4e8cc);BookSkin.heading(g,x+4,y+4,w-8,17);
        text(g,UiText.t("ATAJOS DEL TALLER"),x+10,y+9,GOLD,w-40);BookSkin.tool(g,x+w-23,y+5,17,14,false,false,false);text(g,"X",x+w-18,y+8,INK,12);
        int keyWidth=Math.min(112,w/2);int rows=shortcutRows();g.enableScissor(x+5,y+23,x+w-5,y+h-17);try{for(int i=0;i<rows&&i+shortcutOffset<WorkshopShortcuts.ENTRIES.size();i++){var e=WorkshopShortcuts.ENTRIES.get(i+shortcutOffset);int yy=y+24+i*15;if(e.key().isEmpty()){BookSkin.heading(g,x+7,yy,w-17,13);text(g,UiText.t(e.action()),x+11,yy+3,GOLD,w-24);}else{fill(g,x+9,yy+1,keyWidth-3,12,0xffe0cba1);text(g,UiText.t(e.key()),x+12,yy+3,INK,keyWidth-9);text(g,UiText.t(e.action()),x+keyWidth+12,yy+3,INK,w-keyWidth-22);}}}finally{g.disableScissor();}
        int total=WorkshopShortcuts.ENTRIES.size();if(total>rows){int track=h-43,thumb=Math.max(8,track*rows/total);fill(g,x+w-8,y+24,2,track,0xffd5bc90);fill(g,x+w-8,y+24+(track-thumb)*shortcutOffset/(total-rows),2,thumb,0xff997747);}
        BookSkin.rule(g,x+5,y+h-16,x+w-5);text(g,UiText.t("F1 / Esc: cerrar · Rueda: navegar"),x+10,y+h-12,MUTED,w-20);
        }finally{g.pose().popPose();}}
    void enter(){transition.restart();}
    private void toggleBeltTest(){scene.toggleBeltTest();message=scene.beltTest()?UiText.t("Prueba visual: lingote virtual en cada cinta · no fabrica objetos"):UiText.t("Prueba visual desactivada");}
    private void toggleRun(){scene.toggleRun();message=scene.running()?UiText.t("Banco de pruebas en marcha"):UiText.t("Banco de pruebas detenido");}
    private void cycleRpm(){BlockState state=selected==null?null:design.get(selected);if(WorkshopWindmill.bearing(state)){int current=motorAt(selected,0);if(current==0){message=UiText.t("Ctrl+E para ensamblar el molino");return;}design.setMotor(selected,-Integer.signum(current));changed();message=UiText.t("Sentido del molino invertido");return;}if(WorkshopMechanics.controller(state)){configureSpeed();return;}if(WorkshopMechanics.source(state)){var kind=WorkshopMechanics.sourceKind(state);int current=motorAt(selected,io.github.engineeringlogbook.core.PowerSources.initial(kind,scene.sourceRpm()));int v=(kind==io.github.engineeringlogbook.core.PowerSources.Kind.MOTOR||kind==io.github.engineeringlogbook.core.PowerSources.Kind.CUSTOM)?io.github.engineeringlogbook.core.MotorSettings.cycle(current):io.github.engineeringlogbook.core.PowerSources.reverse(kind,current,WorkshopMechanics.crankRpm(state));if(kind==io.github.engineeringlogbook.core.PowerSources.Kind.WINDMILL)v=io.github.engineeringlogbook.core.PowerSources.cycleWindmill(current);design.setMotor(selected,v);changed();message=UiText.t("Fuente seleccionada: ")+v+" RPM";}else{scene.cycleRpm();message=UiText.t("RPM por defecto: ")+scene.sourceRpm()+UiText.t(" · selecciona fuente para ajustar");}}
    private void transformGroup(boolean copy){transformGroup(copy?io.github.engineeringlogbook.core.GroupEdit.Operation.COPY:io.github.engineeringlogbook.core.GroupEdit.Operation.ROTATE);}
    private void transformGroup(io.github.engineeringlogbook.core.GroupEdit.Operation op){
        boolean copy=op==io.github.engineeringlogbook.core.GroupEdit.Operation.COPY;
        if(multi.isEmpty()){message=UiText.t("Ctrl+clic: selecciona un grupo");return;}
        try{
            for(var b:WorkshopMechanics.belts(design.cells()))if(b.cells().stream().anyMatch(multi::contains)&&!multi.containsAll(b.cells()))throw new IllegalArgumentException(UiText.t("Selecciona la cinta completa"));
            var plan=io.github.engineeringlogbook.core.GroupEdit.plan(design.cells().keySet(),design.links(),multi,op);
            Map<Cell,BlockState> next=new LinkedHashMap<>(design.cells());Map<Cell,BlockState> transformed=new LinkedHashMap<>();Map<Cell,Integer> settings=new HashMap<>();
            for(var e:plan.mapping().entrySet()){BlockState state=design.get(e.getKey());BlockState target=switch(op){case ROTATE->state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);case MIRROR_X->state.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK);case MIRROR_Z->state.mirror(net.minecraft.world.level.block.Mirror.LEFT_RIGHT);default->state;};transformed.put(e.getValue(),target);if(WorkshopMechanics.configurable(state))settings.put(e.getValue(),motorAt(e.getKey(),defaultMotor(state)));}
            if(!copy)multi.forEach(next::remove);next.putAll(transformed);
            var expectedBelts=WorkshopMechanics.belts(design.cells()).stream().filter(b->multi.containsAll(b.cells())).map(b->b.cells().stream().map(plan.mapping()::get).collect(java.util.stream.Collectors.toSet())).toList();
            var actualBelts=WorkshopMechanics.belts(next).stream().map(b->Set.copyOf(b.cells())).toList();if(!actualBelts.containsAll(expectedBelts))throw new IllegalArgumentException(UiText.t("La transformación rompería una cinta"));
            for(var e:WorkshopSteam.links(design.cells()).entrySet())if(!copy&&multi.contains(e.getKey())!=multi.contains(e.getValue()))throw new IllegalArgumentException(UiText.t("Selecciona el motor de vapor y su eje juntos"));
            for(var e:transformed.entrySet()){String issue=WorkshopPlacement.wheelIssue(next,e.getKey(),e.getValue());if(!issue.isEmpty())throw new IllegalArgumentException(issue);}
            design.beginStroke();try{if(!copy)for(Cell p:multi)design.put(p,null);for(var e:transformed.entrySet())design.put(e.getKey(),e.getValue());for(var link:plan.internalLinks())design.link(link,true);normalizeDesign();settings.forEach(design::setMotor);}finally{design.endStroke();}
            multi.clear();multi.addAll(transformed.keySet());selected=multi.iterator().next();editSelected=true;changed();message=UiText.t("Grupo: ")+op+UiText.t(" · Ctrl+Z restaura geometría y RPM");
        }catch(RuntimeException e){message=UiText.t("Grupo: ")+e.getMessage();}
    }
    private void selectRegion(){if(multi.size()<2){message=UiText.t("Ctrl+clic en dos esquinas · Ctrl+B selecciona volumen");return;}var selection=io.github.engineeringlogbook.core.WorkshopSelection.box(visibleCells().keySet(),multi);multi.clear();multi.addAll(selection);message=UiText.t("Volumen seleccionado: ")+multi.size()+UiText.t(" bloques visibles");}
    private void selectNetwork(){if(selected==null||design.get(selected)==null){message=UiText.t("Selecciona un mecanismo");return;}scene.motorSpeeds(design.motorSettings());scene.sync(minecraft,design.cells(),design.links());var selection=io.github.engineeringlogbook.core.WorkshopSelection.network(selected,p->scene.links(p).stream().map(e->e.to()).toList(),design.cells().keySet());multi.clear();multi.addAll(selection);message=UiText.t("Red seleccionada: ")+multi.size()+UiText.t(" bloques · incluye capas ocultas");}
    private void configureSpeed(){Cell p=selected;BlockState state=p==null?null:design.get(p);if(WorkshopWindmill.bearing(state)){message=UiText.t("Molino: RPM calculadas por velas · Ctrl+E activa · O invierte");return;}if(!WorkshopMechanics.configurable(state)){message=UiText.t("Selecciona un motor o controlador para ajustar RPM");return;}int initial=motorAt(p,defaultMotor(state));var kind=WorkshopMechanics.sourceKind(state);int bound=kind==io.github.engineeringlogbook.core.PowerSources.Kind.WINDMILL?16:256;
        minecraft.setScreen(new WorkshopSpeedScreen(this,state.getBlock().getName().getString(),initial,bound,value->{if(!Objects.equals(design.get(p),state))return;int v=WorkshopMechanics.controller(state)?value:io.github.engineeringlogbook.core.PowerSources.normalize(kind,value,WorkshopMechanics.crankRpm(state));if(design.setMotor(p,v))changed();message=UiText.t("Configuración: ")+v+" RPM";}));}
    private void measure(){var size=io.github.engineeringlogbook.core.WorkshopView.extent(multi.isEmpty()?design.cells().keySet():multi);message=UiText.t("Medición X×Y×Z: ")+size.x()+" × "+size.y()+" × "+size.z()+" · "+size.blocks()+UiText.t(" bloques");}
    private void toggleMulti(Cell p){diagnostics=false;requirements=false;materials=false;files=false;if(!multi.add(p))multi.remove(p);selected=p;editSelected=true;message=UiText.t("Selección múltiple: ")+multi.size()+UiText.t(" bloques · R gira · Ctrl+J duplica · Supr elimina");}
    private void removeMulti(){Set<Cell> remove=new HashSet<>(multi);for(var belt:WorkshopMechanics.belts(design.cells()))if(belt.cells().stream().anyMatch(remove::contains))remove.addAll(belt.cells());design.beginStroke();try{for(Cell c:remove)design.put(c,null);normalizeDesign();}finally{design.endStroke();}multi.clear();selected=null;editSelected=false;changed();}
    private void toggleRenderer(){scene.toggleRenderer();message=scene.worldModels()?UiText.t("Render de mundo: capas originales"):UiText.t("Render compatible: modelos individuales");}
    private void toggleWindmillGuide(){
        windmillGuide=!windmillGuide;guideOffset=0;
        if(!windmillGuide)return;
        diagnostics=false;requirements=false;files=false;materials=false;preview=true;setTool(false,false);smartPlacement=true;
        if(selected!=null){Cell b=WorkshopWindmill.bearingForMember(design.cells(),selected);if(b!=null)guideBearing=b;}
        if(!WorkshopWindmill.bearing(design.get(guideBearing))){guideBearing=null;var found=design.cells().entrySet().stream().filter(e->WorkshopWindmill.bearing(e.getValue())).limit(2).toList();if(found.size()==1)guideBearing=found.getFirst().getKey();}
        if(guideBearing==null)guideBrush("create","windmill_bearing");
        message=UiText.t("Asistente de molino · selecciona o coloca un soporte · Ctrl+W cierra");
    }
    private void guideBrush(String ns,String path){
        BlockState next=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ns,path)).defaultBlockState();if(next.isAir()){message=UiText.t("Bloque no disponible");return;}
        setTool(false,false);brush=next;smartPlacement=true;placementIndex=0;
        message=UiText.t("Pincel: ")+brush.getBlock().getName().getString();
    }
    private WindmillAssembly.Rotor guideRotor(){return WorkshopWindmill.bearing(design.get(guideBearing))?WorkshopWindmill.scan(design.cells()).get(guideBearing):null;}
    private Set<Cell> guidePanels(){Set<Cell> out=new LinkedHashSet<>();design.cells().forEach((p,s)->{if(WorkshopWindmill.sail(s))out.add(p);});return out;}
    private int guideRowsVisible(){return Math.max(1,(bottom-top-51)/18);}
    private List<GuideRow> windmillRows(){
        List<GuideRow> rows=new ArrayList<>();var rotor=guideBearing==null?null:scene.windmill(guideBearing);int min=WorkshopWindmill.minimum();boolean active=rotor!=null&&motorAt(rotor.bearing(),0)!=0;
        int green=0xff39734f,red=0xffa43f2e;
        rows.add(new GuideRow(rotor==null?UiText.t("1 · Falta soporte"):UiText.t("1 · Soporte fijado"),rotor==null?GOLD:green,null));
        rows.add(new GuideRow(UiText.t("Colocar soporte"),INK,()->{guideBearing=null;guideBrush("create","windmill_bearing");}));
        if(rotor==null){rows.add(new GuideRow(UiText.t("O haz clic en un molino"),MUTED,null));return rows;}
        rows.add(new GuideRow(UiText.t("Orientación: ")+WorkshopMechanics.prop(design.get(guideBearing),"facing"),INK,this::guideTurn));
        boolean hub=!rotor.members().isEmpty();rows.add(new GuideRow(hub?UiText.t("2 · Unión encontrada"):UiText.t("2 · Falta bloque de unión"),hub?green:GOLD,null));
        if(!hub)rows.add(new GuideRow(UiText.t("Añadir unión de andesita"),INK,this::guideAddHub));
        rows.add(new GuideRow(UiText.t("3 · Velas: ")+rotor.sails()+" / "+min,rotor.sails()>=min?green:GOLD,null));
        if(hub){rows.add(new GuideRow(UiText.t("Pincel de velas"),INK,()->guideBrush("create","white_sail")));rows.add(new GuideRow(UiText.t("Plantilla simétrica"),INK,this::guideTemplate));rows.add(new GuideRow(UiText.t("Alinear velas existentes"),INK,this::guideAlign));}
        rows.add(new GuideRow(rotor.valid()?UiText.t("4 · Rotor válido"):UiText.t("4 · Rotor incompleto"),rotor.valid()?green:red,null));
        if(!rotor.valid())rows.add(new GuideRow(UiText.legacy(rotor.issue()),red,null));
        
        if(active&&!scene.running())rows.add(new GuideRow(UiText.t("Simulación pausada · P"),GOLD,null));
        if(rotor.valid())rows.add(new GuideRow(UiText.t("Potencial: ")+Math.abs(rotor.rpm(1,WorkshopWindmill.perRpm()))+" RPM",MUTED,null));
        if(active)rows.add(new GuideRow(UiText.t("Giro efectivo: ")+String.format(Locale.ROOT,"%.1f RPM",scene.speed(guideBearing)),MUTED,null));
        rows.add(new GuideRow(UiText.t("Ctrl+E · Interactuar"),MUTED,null));return rows;
    }
    private void renderWindmillPanel(GuiGraphics g,int mx,int my,int x,int w){
        text(g,UiText.t("ASISTENTE · MOLINO"),x,top+5,GOLD,w);fill(g,x,top+17,w,1,EDGE);
        var rows=windmillRows();guideOffset=Math.max(0,Math.min(guideOffset,Math.max(0,rows.size()-guideRowsVisible())));
        for(int i=guideOffset;i<rows.size()&&i-guideOffset<guideRowsVisible();i++){
            var row=rows.get(i);int y=top+23+(i-guideOffset)*18;
            if(row.action()!=null){boolean hover=mx>=x&&mx<x+w&&my>=y&&my<y+16;BookSkin.tool(g,x,y,w,16,hover,false,false);text(g,row.label(),x+3,y+4,row.color(),w-6);}else text(g,row.label(),x+2,y+4,row.color(),w-4);
        }
        if(rows.size()>guideRowsVisible())text(g,UiText.t("Rueda · más opciones"),x,bottom-34,MUTED,w);
        var r=guideBearing==null?null:scene.windmill(guideBearing);boolean active=r!=null&&motorAt(guideBearing,0)!=0;
        boolean enabled=r!=null&&(active||r.valid());boolean hover=mx>=x&&mx<x+w&&my>=bottom-23&&my<bottom-5;
        BookSkin.tool(g,x,bottom-23,w,18,hover&&enabled,enabled,false);
        String action=active?UiText.t("Desensamblar"):r==null?UiText.t("Falta soporte"):UiText.t("Ensamblar molino");
        text(g,UiText.t(action),x+3,bottom-18,enabled?INK:MUTED,w-6);
    }
    private void drawWindmillGuide(GuiGraphics g,WorkshopCamera c){
        if(guideBearing==null)return;var rotor=scene.windmill(guideBearing);if(rotor==null)return;
        if(visible(rotor.bearing()))outline(g,c,rotor.bearing(),0xffc39a43);
        if(rotor.hub().valid()&&visible(rotor.hub())&&motorAt(rotor.bearing(),0)==0){
            outline(g,c,rotor.hub(),rotor.members().isEmpty()?0xff438aa9:0xffc39a43);
            for(Cell p:rotor.members())if(!p.equals(rotor.hub())&&visible(p))outline(g,c,p,0xff43986b);
            if(WorkshopWindmill.sail(brush))for(Cell p:WindmillGuide.frontier(rotor,design.cells().keySet()))if(visible(p)&&WorkshopPlacement.wheelIssue(design.cells(),p,brush).isEmpty())outline(g,c,p,0x99438aa9);
        }
    }
    private boolean guideEditable(WindmillAssembly.Rotor rotor){if(rotor==null){message=UiText.t("Selecciona un soporte de molino");return false;}if(motorAt(rotor.bearing(),0)!=0){message=UiText.t("Desensambla el molino antes de editarlo");return false;}return true;}
    private void guideTurn(){var rotor=guideRotor();if(!guideEditable(rotor))return;BlockState state=design.get(guideBearing);String[] order={"north","east","south","west","up","down"};int i=Arrays.asList(order).indexOf(WorkshopMechanics.prop(state,"facing"));BlockState next=WorkshopMechanics.with(state,"facing",order[(i+1)%order.length]);if(putNormalized(guideBearing,next)){changed();message=UiText.t("Soporte orientado: ")+WorkshopMechanics.prop(next,"facing");}}
    private void guideAddHub(){var rotor=guideRotor();if(!guideEditable(rotor)||!rotor.members().isEmpty())return;BlockState state=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create","andesite_casing")).defaultBlockState();Cell p=rotor.hub();if(!WorkshopWindmill.hub(state)||!p.valid()||design.get(p)!=null||!WorkshopPlacement.wheelIssue(design.cells(),p,state).isEmpty()){message=UiText.t("Unión bloqueada: libera la celda delante del soporte");return;}Map<Cell,BlockState> candidate=new LinkedHashMap<>(design.cells());candidate.put(p,state);if(WindmillGuide.shared(rotor.bearing(),Set.of(p),WorkshopWindmill.scan(candidate))){message=UiText.t("Otro molino usa esta unión");return;}if(putNormalized(p,state)){changed();message=UiText.t("Bloque de unión añadido");}else message=UiText.t("Límite de bloques");}
    private void guideTemplate(){var rotor=guideRotor();if(!guideEditable(rotor)||rotor.members().isEmpty()){message=UiText.t("Coloca primero la unión y detén el molino");return;}
        try{BlockState panel=WorkshopWindmill.sail(brush)?brush:BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create","white_sail")).defaultBlockState();if(!WorkshopWindmill.sail(panel))throw new IllegalArgumentException(UiText.t("Vela no disponible"));panel=WorkshopMechanics.with(panel,"facing",WorkshopWindmill.facing(rotor.axis(),rotor.direction()));Map<Cell,BlockState> edits=new LinkedHashMap<>();
            for(Cell p:WindmillGuide.cross(rotor.hub(),rotor.axis(),Math.max(1,WorkshopWindmill.minimum()))){BlockState old=design.get(p);if(old!=null&&!WorkshopWindmill.sail(old))throw new IllegalArgumentException(UiText.t("Plantilla bloqueada en ")+p);if(old==null&&!WorkshopPlacement.wheelIssue(design.cells(),p,panel).isEmpty())throw new IllegalArgumentException(UiText.t("Espacio reservado en ")+p);edits.put(p,old==null?panel:WorkshopMechanics.with(old,"facing",WorkshopWindmill.facing(rotor.axis(),rotor.direction())));}
            commitRotorEdits(rotor,edits,UiText.t("Plantilla de molino preparada"));
        }catch(IllegalArgumentException e){message=UiText.legacy(e.getMessage());}}
    private void guideAlign(){var rotor=guideRotor();if(!guideEditable(rotor)||rotor.members().isEmpty())return;Map<Cell,BlockState> edits=new LinkedHashMap<>();for(Cell p:WindmillGuide.reachable(rotor.hub(),rotor.axis(),guidePanels()))edits.put(p,WorkshopMechanics.with(design.get(p),"facing",WorkshopWindmill.facing(rotor.axis(),rotor.direction())));commitRotorEdits(rotor,edits,UiText.t("Velas alineadas"));}
    private void commitRotorEdits(WindmillAssembly.Rotor rotor,Map<Cell,BlockState> edits,String label){
        if(design.cells().size()+edits.keySet().stream().filter(p->design.get(p)==null).count()>WorkshopDesign.LIMIT){message=UiText.t("Límite de bloques");return;}
        var existing=WorkshopWindmill.scan(design.cells());if(WindmillGuide.shared(rotor.bearing(),edits.keySet(),existing)){message=UiText.t("El montaje invade otro molino");return;}
        Map<Cell,BlockState> next=new LinkedHashMap<>(design.cells());next.putAll(edits);var after=WorkshopWindmill.scan(next);var result=after.get(rotor.bearing());
        if(result==null||WindmillGuide.shared(rotor.bearing(),result.members(),after)){message=UiText.t("El montaje compartiría un rotor");return;}
        boolean modified=false;design.beginStroke();try{for(var e:edits.entrySet())modified|=design.put(e.getKey(),e.getValue());}finally{design.endStroke();}if(modified)changed();message=label+" · "+result.sails()+UiText.t(" velas conectadas · Ctrl+Z deshace");
    }
    private void guideToggle(){if(!WorkshopWindmill.bearing(design.get(guideBearing))){message=UiText.t("Selecciona un soporte");return;}focusForInteraction(guideBearing);toggleInteraction();if(motorAt(guideBearing,0)!=0&&!scene.running())message=UiText.t("Molino ensamblado · pulsa P para reanudar el banco");}
    private void interactAtPointer(){
        if(inView(pointerX,pointerY)){
            scene.motorSpeeds(design.motorSettings());scene.sync(minecraft,design.cells(),design.links());Cell target=preview?scene.interactionTarget(camera(),pointerX,pointerY,visibleCells()):cellAt(pointerX,pointerY);
            if(target!=null){
                Cell bearing=WorkshopWindmill.bearingForMember(design.cells(),target);
                if(bearing!=null)target=bearing;
                if(WorkshopMechanics.interactable(design.get(target))||WorkshopWindmill.bearing(design.get(target))){if(windmillGuide&&WorkshopWindmill.bearing(design.get(target)))guideBearing=target;focusForInteraction(target);toggleInteraction();return;}
            }
            message=UiText.t("Apunta al soporte del molino o a un mecanismo interactivo");return;
        }
        toggleInteraction();
    }
    private void toggleInteraction(){
        BlockState state=selected==null?null:design.get(selected);
        if(selected!=null&&!WorkshopMechanics.interactable(state)&&!WorkshopWindmill.bearing(state)){
            Cell bearing=WorkshopWindmill.bearingForMember(design.cells(),selected);
            if(bearing!=null){focusForInteraction(bearing);state=design.get(bearing);}
        }
        if(WorkshopWindmill.bearing(state)){var rotor=WorkshopWindmill.scan(design.cells()).get(selected);int current=motorAt(selected,0);if(current!=0){design.setMotor(selected,0);changed();message=UiText.t("Molino detenido · rotor en posición de montaje");return;}if(rotor==null||!rotor.valid()){message=rotor==null?UiText.t(WorkshopWindmill.assemblyGuide()):UiText.legacy(rotor.issue())+" · "+UiText.t(WorkshopWindmill.assemblyGuide());return;}design.setMotor(selected,1);changed();message=UiText.t("Molino ensamblado · ")+rotor.sails()+UiText.t(" velas · ")+Math.abs(rotor.rpm(1,WorkshopWindmill.perRpm()))+" RPM"+(scene.running()?"":UiText.t(" · P reanuda la simulación"));return;}
        if(!WorkshopMechanics.interactable(state)){message=UiText.t("Selecciona palanca, manivela, fuente o molino · Ctrl+E / Mayús+clic");return;}
        if(WorkshopMechanics.source(state)){var kind=WorkshopMechanics.sourceKind(state);int current=motorAt(selected,io.github.engineeringlogbook.core.PowerSources.initial(kind,scene.sourceRpm()));int next=current!=0?0:kind==io.github.engineeringlogbook.core.PowerSources.Kind.MOTOR?scene.sourceRpm():io.github.engineeringlogbook.core.PowerSources.toggle(kind,current,WorkshopMechanics.crankRpm(state));design.setMotor(selected,next);changed();message=next==0?UiText.t("Fuente detenida"):UiText.t("Fuente activa · ")+next+UiText.t(" RPM virtuales");return;}
        boolean on=!WorkshopMechanics.prop(state,"powered").equals("true");
        if(design.put(selected,WorkshopMechanics.with(state,"powered",Boolean.toString(on))))changed();
        message=on?UiText.t("Palanca activada · redstone local"):UiText.t("Palanca desactivada · redstone local");
    }
    private BlockState defaultBrush(Block b){BlockState s=b.defaultBlockState();return WorkshopMechanics.id(s).equals("create:shaft")?WorkshopMechanics.with(s,"axis","x"):s;}
    private void setTool(boolean select,boolean belt){selectMode=select;beltMode=belt;beltStart=null;chainMode=false;chainStart=null;if(!select)editSelected=false;if(!belt&&WorkshopMechanics.belt(brush))brush=defaultBrush(BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create","shaft")));message=belt?UiText.t("Cinta: clic en dos ejes paralelos · Esc cancela"):select?UiText.t("Seleccionar: clic sobre un bloque · R gira · Supr borra"):UiText.t("Colocar: clic · Mayús+clic edita · R gira");}
    private void selectCell(Cell p){multi.clear();diagnostics=false;requirements=false;selected=p;editSelected=true;brush=design.get(p);propOffset=0;materials=false;files=false;message=UiText.t("Bloque seleccionado · R gira · Supr borra");}
    private void focusForInteraction(Cell p){multi.clear();diagnostics=false;requirements=false;materials=false;files=false;selected=p;editSelected=true;propOffset=0;message=UiText.t("Interacción preparada · Ctrl+E / E");}
    private boolean applyOrientation(Cell p,BlockState next){scene.sync(minecraft,design.cells(),design.links());String issue=WorkshopPlacement.rotationIssue(design.cells(),scene.virtualLevel(),p,next);if(!issue.isEmpty()){message=UiText.legacy(issue);return false;}return putNormalized(p,next);}
    private void rotateCurrent(){BlockState state=inspected();if(WorkshopMechanics.belt(state)){message=UiText.t("La cinta se gira reconstruyendo sus dos extremos");return;}try{BlockState next=WorkshopMechanics.rotate(state);if(next.equals(state)){message=UiText.t("Sin orientación modificable");return;}if(editSelected&&selected!=null&&design.get(selected)!=null){if(!applyOrientation(selected,next))return;changed();}brush=next;placementIndex=0;if(!editSelected)smartPlacement=false;message=UiText.t("Orientación: ")+WorkshopMechanics.orientation(next)+(!editSelected?UiText.t(" · Manual (G activa enlace)"):"");}catch(RuntimeException e){message=UiText.t("No admite giro automático");}}
    private void normalizeDesign(){var normalized=WorkshopTopology.normalize(design.cells());normalized.forEach((p,s)->{if(!s.equals(design.get(p)))design.put(p,s);});}
    private boolean putNormalized(Cell p,BlockState s){design.beginStroke();try{boolean changed=design.put(p,s);if(changed)normalizeDesign();return changed;}finally{design.endStroke();}}
    private void removeCell(Cell p){if(design.get(p)==null)return;design.beginStroke();try{for(var belt:WorkshopMechanics.belts(design.cells()))if(belt.cells().contains(p)){for(Cell q:belt.cells())design.put(q,null);break;}design.put(p,null);normalizeDesign();}finally{design.endStroke();}selected=null;editSelected=false;changed();}
    private int chainConfig(String name,int fallback){try{Object server=Class.forName("com.simibubi.create.infrastructure.config.AllConfigs").getMethod("server").invoke(null);Object k=server.getClass().getField("kinetics").get(server);Object v=k.getClass().getField(name).get(k);return ((Number)v.getClass().getMethod("get").invoke(v)).intValue();}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return fallback;}}
    private String chainIssue(Cell a,Cell b){if(!WorkshopMechanics.conveyor(design.get(a))||!WorkshopMechanics.conveyor(design.get(b)))return UiText.t("Selecciona transportadores de cadena");
        String geometry=io.github.engineeringlogbook.core.TransmissionShape.conveyorIssue(a,b,chainConfig("maxChainConveyorLength",32));if(!geometry.isEmpty())return geometry;
        var link=new WorkshopDesign.Link(a,b);if(design.links().contains(link))return "";int cap=chainConfig("maxChainConveyorConnections",4);if(design.links().stream().filter(l->l.touches(a)).count()>=cap||design.links().stream().filter(l->l.touches(b)).count()>=cap)return UiText.t("Límite de enlaces del transportador");return "";}
    private void armChain(){if(chainMode){setTool(false,false);return;}setTool(false,false);chainMode=true;if(WorkshopMechanics.conveyor(design.get(selected)))chainStart=selected;message=UiText.t("Cadena: selecciona dos transportadores · Clic repetido elimina enlace");}
    private void chainClick(Cell p){if(!WorkshopMechanics.conveyor(design.get(p))){message=UiText.t("Selecciona un transportador de cadena de Create");return;}if(chainStart==null){chainStart=p;message=UiText.t("Primer transportador fijado");return;}String issue=chainIssue(chainStart,p);if(!issue.isEmpty()){message=UiText.legacy(issue);return;}var link=new WorkshopDesign.Link(chainStart,p);boolean add=!design.links().contains(link);if(design.link(link,add)){chainStart=null;changed();message=add?UiText.t("Cadena conectada · Ctrl+Z deshace"):UiText.t("Cadena retirada");}}
    private void armBelt(){if(beltMode){setTool(false,false);return;}setTool(false,true);if(selected!=null&&design.get(selected)!=null&&WorkshopMechanics.id(design.get(selected)).equals("create:shaft")){beltStart=selected;message=UiText.t("Cinta: selecciona el segundo eje paralelo");}}
    private void beltClick(Cell p){BlockState s=design.get(p);if(s==null||!WorkshopMechanics.id(s).equals("create:shaft")){message=UiText.t("La cinta requiere dos ejes de Create");return;}if(beltStart==null){beltStart=p;message=UiText.t("Primer eje fijado · selecciona el segundo");return;}connectBelt(p);}
    private void connectBelt(Cell end){
        Cell start=beltStart;BlockState a=design.get(start),b=design.get(end);
        if(a==null||b==null){beltStart=null;return;}
        try{
            var path=io.github.engineeringlogbook.core.BeltPath.plan(start,end,WorkshopMechanics.prop(a,"axis"),WorkshopMechanics.prop(b,"axis"),20);
            for(Cell p:path.cells().subList(1,path.cells().size()-1))if(design.get(p)!=null){message=UiText.t("Hay un bloque en el recorrido");return;}
            if(design.cells().size()+path.cells().size()-2>WorkshopDesign.LIMIT){message=UiText.t("Límite de bloques");return;}
            BlockState belt=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create","belt")).defaultBlockState();
            if(!WorkshopMechanics.belt(belt)){message=UiText.t("Create no proporciona cinta");return;}
            belt=WorkshopMechanics.with(WorkshopMechanics.with(belt,"facing",path.facing()),"slope",path.slope());
            for(Cell p:path.cells())if(!WorkshopPlacement.wheelIssue(design.cells(),p,belt).isEmpty()){message=UiText.t("La cinta atraviesa una rueda hidráulica");return;}
            design.beginStroke();try{for(int i=0;i<path.cells().size();i++)design.put(path.cells().get(i),WorkshopMechanics.with(belt,"part",i==0?"start":i==path.cells().size()-1?"end":"middle"));}finally{design.endStroke();}
            beltStart=null;selected=end;changed();message=UiText.t("Cinta conectada · ")+path.cells().size()+UiText.t(" segmentos · Ctrl+Z deshace");
        }catch(IllegalArgumentException ex){message=UiText.legacy(ex.getMessage());}
    }
    private Path dir(){return minecraft.gameDirectory.toPath().resolve("engineering-logbook").resolve("workshop");}
    private void save(){try{Path p=WorkshopFiles.write(dir(),designName,localData());dirty=false;draftPending=true;flushDraft();message=UiText.t("Guardado local: ")+p.getFileName();}catch(Exception e){message=UiText.t("No se guardó: ")+e.getMessage();}}
    private void export(){try{Path p=WorkshopFiles.write(schematicDir(),designName,WorkshopFiles.schematic(design,design.motorSettings()));message=UiText.t("Exportado: ")+p.getFileName()+UiText.t(" · configura máquinas y cintas al montar.");}catch(Exception e){message=UiText.t("No se exportó: ")+e.getMessage();}}
    private void openFiles(){minecraft.setScreen(new SchematicLibraryScreen(this,dir(),schematicDir()));}
    String libraryMessage(){return message;}
    boolean libraryOpen(Path path,boolean nativeFile){if(dirty){message=UiText.t("Guarda el diseño actual antes de cargar otro.");return false;}try{WorkshopFiles.Saved a=nativeFile?WorkshopFiles.readNative(path).saved():WorkshopFiles.read(path);applySaved(a);if(a.name().isBlank()){designName=path.getFileName().toString().replaceFirst("\\.nbt$","");name.setValue(designName);}chainStart=null;beltStart=null;offsetX=offsetZ=0;files=false;dirty=nativeFile;draftPending=true;baselineMaterials=materialSnapshot();flushDraft();message=UiText.t(nativeFile?"Esquema importado como copia editable · Guarda para conservarlo.":"Plano cargado: ")+designName;return true;}catch(Exception e){message=UiText.t("No se cargó: ")+e.getMessage();return false;}}
    private Map<String,Long> baselineMaterials=Map.of();
    private Map<String,Long> materialSnapshot(){Map<String,Long> out=new TreeMap<>();for(var e:bill())out.put(id(e.getKey()),e.getValue().longValue());return out;}
    private void comparison(){minecraft.setScreen(new WorkshopComparisonScreen(this,baselineMaterials,materialSnapshot(),required));}
    private void load(Path p){if(dirty){message=UiText.t("Guarda el diseño actual antes de cargar otro.");return;}try{var data=WorkshopFiles.read(p);applySaved(data);chainStart=null;beltStart=null;designName=data.name().isBlank()?p.getFileName().toString().replaceFirst("\\.nbt$",""):data.name();name.setValue(designName);selected=null;editSelected=false;dirty=false;files=false;layer=design.bounds().map(WorkshopDesign.Bounds::minY).orElse(0);offsetX=0;offsetZ=0;scene.invalidate();draftPending=true;flushDraft();message=UiText.t("Plano cargado: ")+designName;}catch(Exception e){message=UiText.t("No se cargó: ")+e.getMessage();}}
    private void newDesign(){if(dirty&&!confirmNew){confirmNew=true;message=UiText.t("Pulsa Nuevo otra vez para descartar el borrador sin guardar.");return;}if(dirty){try{WorkshopFiles.write(dir(),designName+"_recuperacion",localData());}catch(Exception e){message=UiText.t("No se pudo archivar el diseño anterior: ")+e.getMessage();return;}}design.replace(Map.of());baselineMaterials=Map.of();guideBearing=null;multi.clear();beltStart=null;chainStart=null;dirty=false;confirmNew=false;selected=null;editSelected=false;layer=offsetX=offsetZ=0;name.setValue(UiText.t("Mi mecanismo"));scene.invalidate();fitCamera();draftPending=true;flushDraft();dirty=false;message=UiText.t("Nuevo diseño vacío.");}
}
