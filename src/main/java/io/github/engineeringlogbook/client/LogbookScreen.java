package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.GuideFlow;
import io.github.engineeringlogbook.BookData;
import io.github.engineeringlogbook.BookNetwork;
import io.github.engineeringlogbook.EngineeringLogbook;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import io.github.engineeringlogbook.core.Planner.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Blueprint-inspired planning surface. All mutations affect plans only, never machines or inventory. */
final class LogbookScreen extends Screen {
    private static final int LINE=BookPalette.EDGE,INK=BookPalette.INK,MUTED=BookPalette.MUTED,GOLD=BookPalette.GOLD,GREEN=0xff376849;
    private int inset;
    private net.minecraft.client.gui.Font bookFont;
    private WorkshopScreen workshop;
    private int inventorySlot=-1;
    private int lastCatalogRevision;
    private final BookTransition transition=new BookTransition(false);
    void turnPage(){transition.page();}
    boolean inventoryAware(){return !project.inventory.isEmpty();}
    void applyInventory(Map<String,Long> inventory){project.inventory=project.inventory.isEmpty()?Map.copyOf(inventory):Map.of();rebuild(false);message=UiText.t(project.inventory.isEmpty()?"Optimización por inventario desactivada":"Optimización por inventario activa en esta sesión");}
    private void resourceLab(){if(readOnly||pendingAction!=-1)return;readFields();rebuild(false);minecraft.setScreen(new ResourceLabScreen(this,recipes,result,project.target,project.amount,project.minutes));}
    private void openWorkshop(){if(pendingAction!=-1){message=UiText.t("Espera a que termine la operación del libro");return;}readFields();rebuild(false);if(workshop==null)workshop=new WorkshopScreen(this);if(!project.target.isBlank()&&project.projectId.isBlank())project.projectId=(saved>=0?UUID.nameUUIDFromBytes((baseline.isBlank()?project.name+"|"+project.target:baseline).getBytes(java.nio.charset.StandardCharsets.UTF_8)):UUID.randomUUID()).toString();if(!workshop.bind(project.target.isBlank()?"standalone":project.projectId,project.target.isBlank()?Map.of():planSummary.equipment())){message=UiText.t("No se pudo guardar el borrador del taller anterior");return;}workshop.enter();minecraft.setScreen(workshop);}
    private void selectedAssembly(){
        Node n=result.nodes().get(selected);if(n==null)n=result.nodes().get(project.target);
        if(n==null||n.method==null){message=UiText.t("Selecciona un proceso admitido para ensamblar");return;}
        openAssembly(n.method);
    }
    void openAssembly(Method method){if(readOnly||pendingAction!=-1)return;var assembly=recipes.assemblies.get(method.id());if(assembly==null){message=UiText.t("Montaje automático aún no admitido para esta receta");minecraft.setScreen(this);return;}minecraft.setScreen(new AutoAssemblyScreen(this,recipes,assembly));}
    void buildAssembly(io.github.engineeringlogbook.core.AssemblyPlan assembly){openWorkshop();if(minecraft.screen==workshop&&workshop!=null){Node n=result.nodes().get(assembly.rewards().getFirst().item());List<String> choices=n!=null&&n.method!=null&&n.method.id().equals(assembly.id())?List.copyOf(n.chosenInputs):List.of();workshop.installAssembly(assembly,n!=null?n.rpm>0?n.rpm:project.rpm:project.rpm,choices);}}
    private boolean indexOpen=true,detailsOpen=true,toolsOpen=true;
    private boolean relayout;
    private int requestedPanel=-1;
    private String searchMemory="";
    private record IconHit(int x,int y,int w,int h,String key,String context,boolean direct,String node) {boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
    private final List<IconHit> iconHits=new ArrayList<>();
    private int iconClipX,iconClipY,iconClipRight,iconClipBottom;
    private int iconOriginX,iconOriginY;private double iconScale=1;
    private String iconContext="";private boolean iconDirect=true;
    private void iconRegion(int x,int y,int r,int b,boolean direct){iconClipX=x;iconClipY=y;iconClipRight=r;iconClipBottom=b;iconOriginX=0;iconOriginY=0;iconScale=1;iconContext="";iconNode="";iconDirect=direct;}
    private void togglePanel(int which){
        if(!readOnly){readFields();searchMemory=search.getValue();}
        double oldX=(left+right)/2.0-left-5,oldY=(top+bottom)/2.0-graphTop()-3;
        if(which==0)indexOpen=!indexOpen;else if(which==1)detailsOpen=!detailsOpen;else toolsOpen=!toolsOpen;
        relayout=true;clearWidgets();setFocused(null);init();relayout=false;
        panX+=(left+right)/2.0-left-5-oldX;panY+=(top+bottom)/2.0-graphTop()-3-oldY;
        hits.clear();iconHits.clear();panning=false;dragging="";
    }
    private BookHeaderLayout headerLayout(){return BookHeaderLayout.of(width,inset,readOnly,progressiveSheet());}
    private void panelTabs(){for(var tab:headerLayout().tabs()){
        Runnable action=switch(tab.key()){case "Ruta de fabricación"->this::openRoute;case "Nodos"->()->{};case "Índice"->()->requestedPanel=0;case "Detalle"->()->requestedPanel=1;case "Útiles"->()->requestedPanel=2;case "Taller"->this::openWorkshop;case "Recursos"->this::resourceLab;default->()->{};};
        button(tab.x(),4,tab.width(),17,tab.key(),action);
    }}
    private void showEmi(String key){if(pendingAction!=-1){message=UiText.t("Termina la operación del libro antes de consultar EMI");return;}if(!readOnly)readFields();if(!recipes.emi(key))message=UiText.t("EMI no disponible para ")+recipes.name(key);}
    private IconHit iconAt(double mx,double my){for(int i=iconHits.size()-1;i>=0;i--){IconHit h=iconHits.get(i);if(h.contains(mx,my))return h;}return null;}
    private void renderHover(GuiGraphics g,int mx,int my){if(graph(mx,my)&&emiPreview.renderHover(g,bookFont,mx,my))return;IconHit h=iconAt(mx,my);if(h!=null){List<Component> lines=new ArrayList<>();ItemStack stack=recipes.icon(h.key());if(h.key().startsWith("fluid/")){lines.add(Component.literal(recipes.name(h.key())));lines.add(Component.literal(UiText.t("Fluido · cantidades en mB")));if(stack.isEmpty())lines.add(Component.literal(UiText.t("Sin cubeta registrada")));}else if(!stack.isEmpty())lines.addAll(getTooltipFromItem(minecraft,stack));else lines.add(Component.literal(recipes.name(h.key())));lines.add(Component.literal(UiText.t("Origen: ")+origin(h.key())+" · "+(h.key().startsWith("fluid/")?UiText.t("Fluido"):UiText.t("Objeto / bloque"))));Node recipeNode=result.nodes().get(h.node());if(recipeNode!=null&&recipeNode.method!=null&&h.key().equals(recipeNode.material)&&h.context().startsWith(UiText.t("Resultado / material: ")))for(var output:recipes.yields(recipeNode.method))if(output.key().equals(h.key()))lines.addAll(RecipeTooltip.chance(output.chance(),output.amount()));if(!h.context().isBlank())for(String part:wrap(h.context(),Math.max(100,Math.min(260,width-32))))lines.add(Component.literal(part));lines.add(Component.literal(h.direct()?UiText.t("Clic / Ctrl + clic: recetas en EMI"):UiText.t("Ctrl + clic: recetas en EMI")));if(!h.node().isBlank())lines.add(Component.literal(UiText.t("Clic derecho: guía del proceso")));g.renderComponentTooltip(bookFont,lines,mx,my);}else if(graph(mx,my)&&(zoom<.33||hasShiftDown())&&nodeAt(visibleNodes(),mx,my)!=null){Node n=nodeAt(visibleNodes(),mx,my);List<Component> tip=new ArrayList<>();tip.add(Component.literal(recipes.name(n.material)+" · "+n.demand+recipes.unit(n.material)));if(n.method==null){tip.add(Component.literal(UiText.legacy(n.reason)));}else{tip.add(Component.literal(equipmentContext(n)));tip.add(Component.literal(UiText.t("Entradas: ")+n.method.inputs().size()+" · "+n.operations+UiText.t(" operaciones")));tip.add(Component.literal(UiText.t("Salida: ")+(n.method.probabilistic()?"~"+fmt(n.method.expectedYield()):Long.toString(n.method.yield()))+recipes.unit(n.material)+UiText.t(" por operación")));for(String line:wrap(UiText.t(ProcessGuide.steps(n.method.machine()).getFirst()),Math.max(100,Math.min(250,width-30))))tip.add(Component.literal(line));}tip.add(Component.literal(UiText.t("Clic derecho: guía detallada del proceso")));g.renderComponentTooltip(bookFont,tip,mx,my);}else if(!hoverTip.isEmpty())g.renderTooltip(bookFont,Component.literal(hoverTip),mx,my);else if(graph(mx,my)){EdgeHit e=edgeHits.stream().filter(v->v.contains(mx,my)).findFirst().orElseGet(()->wireHits.stream().filter(v->v.contains(mx,my)).findFirst().orElse(null));if(e!=null){List<Component> info=new ArrayList<>();info.add(Component.literal(recipes.name(e.material())));for(String part:e.description().split(" \\| "))info.add(Component.literal(part));g.renderComponentTooltip(bookFont,info,mx,my);}}}

    private boolean compact(){return height<260&&!readOnly;}
    private int footer(int row){return height-25-row*17;}
    private int fieldY(){return compact()?30:34;}
    private int fieldH(){return compact()?14:17;}
    private int tabY(){return compact()?46:54;}
    private int tabH(){return compact()?14:16;}
    private void footerButton(int row,int col,String label,Runnable action){
        var slot=ToolbarLayout.slot(width,inset,row,col,readOnly?5:8,readOnly?5:row==0?5:4);
        BookButton b=new BookButton(slot.x(),footer(row),slot.width(),15,label,action);b.toolbar=true;addRenderableWidget(b);
    }
    private void toolbar(GuiGraphics g){
        if(!toolsOpen)return;
        int y=footer(readOnly?0:1)-2;
        BookSkin.panel(g,inset,y,width-2*inset,footer(0)+17-y,0xffe5d3ae);
        if(!readOnly){int yy=footer(0)-1;box(g,inset+3,yy,width-2*inset-6,1,0xffb9a27d);}
    }
    private final Screen previous;
    private RecipeCatalog recipes; private final InteractionHand hand; private final net.minecraft.core.BlockPos lectern;
    private List<Project> plans=new ArrayList<>(); private int revision,paper,pendingTicks; private boolean readOnly,editMode;
    private int pendingAction=-1,pendingIndex=-1,pendingRequest;
    private static final java.util.concurrent.atomic.AtomicInteger REQUESTS=new java.util.concurrent.atomic.AtomicInteger();
    private Project pendingProject; private String pendingJson="";
    private boolean needsSync;
    private int viewMode=0,recipeRefreshTicks=0;
    private final Map<String,Integer> nodeModes=new HashMap<>();
    private final EmiRecipePreview emiPreview=new EmiRecipePreview();
    private float renderDelta;
    private int nodeMode(Node n){return n.method==null?0:nodeModes.getOrDefault(n.key,viewMode);}
    private int alternativeCount(Node n){return n.key.startsWith("external|")?0:(recipes.catalog.forItem(n.material).size()+(recipes.indexing()?0:recipes.catalog.references(n.material).size()));}
    private boolean alternativeButton(Node n){return !readOnly&&alternativeCount(n)>0;}
    private int cardHeight(Node n){return (switch(nodeMode(n)){case 0->88;case 2->317;default->274;})+(alternativeButton(n)?20:0);}
    private void openAlternatives(Node n){if(!alternativeButton(n)||pendingAction!=-1)return;if(recipes.indexing()){message=UiText.t("Indexando alternativas de EMI…");return;}readFields();selected=n.key;detailOffset=0;
        minecraft.setScreen(new AlternativeRecipesScreen(this,recipes,project,n.material,()->{rebuild(false);fit();}));}
    private String alternativesLabel(Node n){return UiText.t("Alternativas")+" ("+alternativeCount(n)+")";}
    private void toggleProcess(Node n){
        int[] before=layout.get(n.key);if(before==null)return;
        double sx=gx(before[0]),sy=gy(before[1]);
        nodeModes.put(n.key,nodeMode(n)==0?1:0);selected=n.key;autoLayout=true;viewOffsets.clear();
        relayoutGraph();int[] after=layout.get(n.key);if(after!=null){panX+=sx-gx(after[0]);panY+=sy-gy(after[1]);}
    }
    private void openExact(Node n){if(pendingAction!=-1)return;if(!readOnly)readFields();String status=recipes.emiMethod(n);if(!status.isBlank())message=status;}
    private void processHit(int x,int y,int w,int h,Runnable action){int a=Math.max(left+4,x),b=Math.max(graphTop(),y),c=Math.min(right-3,x+w),d=Math.min(bottom-1,y+h);if(c>a&&d>b)hits.add(new Hit(a,b,c-a,d-b,action));}

    private PlanSummary planSummary; private int equipmentOffset,materialsOffset;
    private void setView(int mode){
        String focus=layout.containsKey(selected)?selected:project.target;int[] before=layout.get(focus);
        double sx=before==null?0:gx(before[0]),sy=before==null?0:gy(before[1]);
        viewMode=mode;nodeModes.clear();autoLayout=true;viewOffsets.clear();relayoutGraph();
        int[] after=layout.get(focus);if(before!=null&&after!=null){panX+=sx-gx(after[0]);panY+=sy-gy(after[1]);}else fit();
    }
    private void summaryScreen(int section){if(pendingAction!=-1){message=UiText.t("Espera a que termine la operación del libro");return;}if(!readOnly){readFields();rebuild(false);}minecraft.setScreen(new PlanSummaryScreen(this,recipes,planSummary,section));}
    private boolean initialSyncSent;
    private final Set<String> collapsed=new HashSet<>();
    private static final int CARD_W=218;
    private boolean vertical,compactLayout,autoLayout,followBranch=true,legend;
    private final Map<String,int[]> viewOffsets=new HashMap<>();
    private boolean cardFaded;
    private String iconNode="";
    private record EdgeHit(int x,int y,int w,int h,String material,String description) {boolean contains(int mx,int my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
    private final List<EdgeHit> edgeHits=new ArrayList<>();
    private final List<EdgeHit> wireHits=new ArrayList<>();
    private int legendHeight(){return GraphVisual.legendHeight(top,bottom,legend);}
    private int graphTop(){return top+36+legendHeight();}
    private void centerSelected(){int[] p=layout.get(selected);if(p==null)return;zoom=Math.max(zoom,Math.min(1.15,(right-left-12.0)/CARD_W));panX=(right-left-10)/2.0-(p[0]+CARD_W/2.0)*zoom;panY=(bottom-graphTop()-6)/2.0-(p[1]+cardHeight(result.nodes().get(selected))/2.0)*zoom;}
    private void arrange(boolean vert,boolean compact){vertical=vert;compactLayout=compact;autoLayout=true;viewOffsets.clear();relayoutGraph();fit();}
    private void toggleLegend(){int old=graphTop();legend=!legend;panY-=graphTop()-old;}
    private Component styled(String s,boolean technical,boolean bold){return Component.literal(s).withStyle(st->st.withBold(bold));}
    private int measure(String s,boolean technical,boolean bold){return bookFont.width(styled(s,technical,bold));}
    private String shorten(String s,int max,boolean technical,boolean bold){if(max<=0)return "";if(measure(s,technical,bold)<=max)return s;String ell="…";if(measure(ell,technical,bold)>max)return "";int lo=0,hi=s.codePointCount(0,s.length());while(lo<hi){int mid=(lo+hi+1)/2;if(measure(s.substring(0,s.offsetByCodePoints(0,mid))+ell,technical,bold)<=max)lo=mid;else hi=mid-1;}return s.substring(0,s.offsetByCodePoints(0,lo))+ell;}
    private void styledText(GuiGraphics g,String s,int x,int y,int color,int max,boolean technical,boolean bold){if(max>0)g.drawString(bookFont,styled(shorten(s,max,technical,bold),technical,bold),x,y,color,false);}
    private void titleText(GuiGraphics g,String s,int x,int y,int color,int max){styledText(g,s,x,y,color,max,false,true);}
    private void tech(GuiGraphics g,String s,int x,int y,int color,int max){styledText(g,s,x,y,color,max,true,false);}
    // Maintain the card text proportions at detailed zoom; compact cards use screen-space text.
    private void cardText(GuiGraphics g,String s,int x,int y,int color,int max,boolean technical,boolean bold){double scale=GraphZoom.textScale(zoom);int available=(int)(max*zoom/scale);if(available<6)return;g.pose().pushPose();g.pose().translate(Math.round(x*zoom)/zoom,Math.round(y*zoom)/zoom,0);g.pose().scale((float)(scale/zoom),(float)(scale/zoom),1);styledText(g,s,0,0,cardFaded?GraphVisual.mix(color,0xfff4e8cc,20):color,available,technical,bold);g.pose().popPose();}
    private String equipmentContext(Node n){return UiText.machine(n.method.machine())+" · "+n.machines+UiText.t(" estaciones · ")+(n.method.kinetic()?n.rpm+" RPM":UiText.t("sin RPM"))+UiText.t(" · ocupación ")+fmt(n.utilization*100)+"%";}
    private String origin(String key){String k=key.startsWith("fluid/")?key.substring(6):key;int colon=k.indexOf(':');return colon<0?UiText.t("desconocido"):k.substring(0,colon);}

    private static final int FLUID=0xff246d92, ITEM=0xff426a42;
    private String hoverTip="";private int pointerX,pointerY;
    private static final int[] COLORS={0xff9ab7a8,0xffd8a75b,0xff7cb6e8,0xffd69094,0xffa5c778,0xffb59bd5};
    private Project project=new Project();private Result result;
    private EditBox search,name,amount,minutes,rpm;
    private String selected="",message="";private int saved=-1,targetOffset,detailOffset;
    private List<String> matches=List.of();private final List<Hit> hits=new ArrayList<>();
    private final Map<String,int[]> layout=new HashMap<>();
    private final Map<GraphVisual.Edge,List<int[]>> wireCache=new HashMap<>();private long wireGeometry=Long.MIN_VALUE;
    private int left,right,top,bottom,detailWidth;private double panX=12,panY=12,zoom=.85;private boolean panning;private String dragging="";
    private boolean initialized;
    // Products, saved projects, and physical sheets are separate navigation views.
    private int sidebar=0;
    private int sidebarOffset=0;
    private String baseline="";
    private boolean confirmDiscard; private int confirmDestination=Integer.MIN_VALUE;
    private boolean confirmImportAll;
    private boolean saveAsNew;
    private record SheetEntry(int slot,Project plan,String raw) {}
    private List<SheetEntry> sheets(){List<SheetEntry> out=new ArrayList<>();if(minecraft.player==null)return out;var inv=minecraft.player.getInventory();for(int i=0;i<inv.getContainerSize();i++){ItemStack stack=inv.getItem(i);if(!stack.is(EngineeringLogbook.SHEET.get()))continue;var contents=BookData.plans(stack);if(contents.size()==1)out.add(new SheetEntry(i,contents.getFirst(),BookData.tag(stack).getString("plan0")));}return out;}
    private String fingerprint(){try{return BookData.encode(project);}catch(RuntimeException e){return "#invalid";}}
    private boolean dirty(){readFields();return !project.target.isBlank()&&!fingerprint().equals(baseline);}
    private void markBaseline(){baseline=fingerprint();confirmDiscard=false;}
    private boolean canNavigate(int destination){if(pendingAction!=-1){message=UiText.t("Espera el resultado de la operación actual");return false;}if(dirty()&&(!confirmDiscard||confirmDestination!=destination)){confirmDiscard=true;confirmDestination=destination;message=UiText.t("Cambios sin guardar. Guarda o repite la selección para descartarlos.");return false;}confirmDiscard=false;return true;}
    private void tab(int tab){boolean changed=sidebar!=tab;sidebar=tab;sidebarOffset=0;confirmImportAll=false;confirmDiscard=false;if(changed&&search!=null)search.setValue("");}
    private void openPlan(int index){if(index<0||index>=plans.size()||!canNavigate(index))return;saved=index;project=BookData.decode(BookData.encode(plans.get(index)));collapsed.clear();resetFields();selected=project.target;detailOffset=0;confirmDelete=false;rebuild(true);fit();markBaseline();message=UiText.t("Abierto: ")+project.name;}
    private void newPlan(){if(!canNavigate(-1))return;project=new Project();project.name=UiText.t("Nuevo plano");collapsed.clear();saved=-1;confirmDelete=false;selected="";resetFields();rebuild(true);markBaseline();tab(0);message=UiText.t("Borrador nuevo: selecciona un producto y ponle nombre");}
    private void importSheet(SheetEntry e){try{send(BookNetwork.IMPORT_ONE,e.slot(),e.raw());}catch(RuntimeException ex){message=UiText.legacy(ex.getMessage());}}
    private void importAll(){if(sheets().isEmpty()){message=UiText.t("No llevas hojas con planos");return;}if(!confirmImportAll){confirmImportAll=true;message=UiText.t("Importar todas consume las hojas. Pulsa otra vez para confirmar.");return;}confirmImportAll=false;send(BookNetwork.IMPORT,-1,"");}

    private record Hit(int x,int y,int w,int h,Runnable action){boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
    LogbookScreen(Screen previous,InteractionHand hand){super(Component.literal(UiText.t("Bitácora del ingeniero")));this.previous=previous;this.hand=hand;this.lectern=null;}
    LogbookScreen(Screen previous,int slot){this(previous,InteractionHand.MAIN_HAND);inventorySlot=slot;}
    LogbookScreen(Screen previous,net.minecraft.core.BlockPos lectern){super(Component.literal(UiText.t("Bitácora del ingeniero · Atril")));this.previous=previous;this.hand=InteractionHand.MAIN_HAND;this.lectern=lectern;}
    private ItemStack held(){if(minecraft.player==null)return ItemStack.EMPTY;if(lectern!=null){if(minecraft.level==null||minecraft.player.distanceToSqr(lectern.getX()+.5,lectern.getY()+.5,lectern.getZ()+.5)>36)return ItemStack.EMPTY;return minecraft.level.getBlockEntity(lectern) instanceof net.minecraft.world.level.block.entity.LecternBlockEntity be?be.getBook():ItemStack.EMPTY;}return io.github.engineeringlogbook.CuriosBridge.encoded(inventorySlot)?io.github.engineeringlogbook.CuriosBridge.stack(minecraft.player,inventorySlot):inventorySlot>=0?minecraft.player.getInventory().getItem(inventorySlot):minecraft.player.getItemInHand(hand);}
    private void sync(){ItemStack item=held();revision=BookData.revision(item);paper=BookData.paper(item);plans=BookData.plans(item);}
    private void send(int action,int index,String json){
        if(readOnly&&action!=BookNetwork.GUIDE_PROGRESS){message=UiText.t("Sólo lectura");return;}
        if(pendingAction!=-1){message=UiText.t("Operación en curso; puedes seguir consultando el plano");return;}
        if(needsSync&&action==BookNetwork.GUIDE_PROGRESS){message=UiText.t("La hoja cambió; vuelve a abrirla");return;}
        if(needsSync&&action!=BookNetwork.SNAPSHOT){message=UiText.t("Sincronizando libro; repite la acción después");send(BookNetwork.SNAPSHOT,-1,"");return;}
        pendingAction=action;pendingIndex=index;pendingTicks=0;pendingProject=project;pendingJson=json;pendingRequest=REQUESTS.incrementAndGet();
        try{PacketDistributor.sendToServer(new BookNetwork.Command(pendingRequest,hand==InteractionHand.OFF_HAND,revision,action,index,json,lectern,minecraft.level.dimension().location().toString(),inventorySlot));message=UiText.t("Procesando…");}
        catch(RuntimeException e){pendingAction=-1;needsSync=true;message=UiText.t("No se pudo enviar la operación. Usa Actualizar.");}
    }
    void receive(BookNetwork.Reply reply){
        if(pendingAction==-1||reply.request()!=pendingRequest)return;
        int action=pendingAction,index=pendingIndex;Project submitted=pendingProject;pendingAction=-1;pendingProject=null;
        if(action==BookNetwork.GUIDE_PROGRESS){
            if(reply.ok()&&reply.validBook()&&reply.plans().size()==1){try{Project updated=BookData.decode(reply.plans().getFirst());if(updated.projectId.equals(project.projectId)){project.done.clear();project.done.addAll(updated.done);refreshGuideGraph();revision=reply.revision();needsSync=false;}else needsSync=true;}catch(RuntimeException e){needsSync=true;}}else needsSync=true;message=UiText.legacy(reply.message());return;
        }
        if(!reply.validBook()){needsSync=true;message=UiText.legacy(reply.message());return;}
        try{String oldSaved=saved>=0&&saved<plans.size()?BookData.encode(plans.get(saved)):null;List<Project> updated=new ArrayList<>();for(String json:reply.plans())updated.add(BookData.decode(json));plans=updated;revision=reply.revision();paper=reply.paper();needsSync=false;
            if(reply.ok()){
                if(action==BookNetwork.SAVE&&project==submitted){saved=reply.index();baseline=pendingJson;confirmDiscard=false;tab(1);}
                if(action==BookNetwork.DELETE){if(saved==index){saved=-1;baseline="";}else if(saved>index)saved--;}
                if((action==BookNetwork.IMPORT||action==BookNetwork.IMPORT_ONE||action==BookNetwork.SNAPSHOT)&&project==submitted&&project.target.isBlank()&&!plans.isEmpty()&&(action==BookNetwork.SNAPSHOT||reply.index()>=0&&reply.index()<plans.size())){saved=action==BookNetwork.SNAPSHOT?0:reply.index();project=BookData.decode(BookData.encode(plans.get(saved)));collapsed.clear();resetFields();selected=project.target;rebuild(true);fit();markBaseline();}
            }
            if(saved>=plans.size()){saved=-1;baseline="";}
            if(reply.ok()&&(action==BookNetwork.IMPORT||action==BookNetwork.IMPORT_ONE)){tab(1);}
            if((!reply.ok()||action==BookNetwork.SNAPSHOT)&&saved>=0&&oldSaved!=null&&!oldSaved.equals(BookData.encode(plans.get(saved)))){saved=-1;baseline="";}
            message=UiText.legacy(reply.message());
        }catch(RuntimeException e){needsSync=true;message=UiText.t("Respuesta no válida. Usa Actualizar.");}
    }
    @Override public void tick(){super.tick();if(!initialized)return;
        if(recipes.indexing()||++recipeRefreshTicks>=20){recipeRefreshTicks=0;if(recipes.refreshEmiReferences()){if(!readOnly)filter();if(!readOnly&&lastCatalogRevision!=recipes.revision){lastCatalogRevision=recipes.revision;rebuild(false);}else if(!progressiveSheet())relayoutGraph();}}
        if(requestedPanel>=0){int p=requestedPanel;requestedPanel=-1;togglePanel(p);}
        if(!held().is(readOnly?EngineeringLogbook.SHEET.get():EngineeringLogbook.BOOK.get())){minecraft.setScreen(previous);return;}
        if(progressiveSheet()&&!guideOpened){guideOpened=true;openRoute();return;}
        if(!readOnly&&!initialSyncSent){initialSyncSent=true;send(BookNetwork.SNAPSHOT,-1,"");}
        if(pendingAction!=-1&&++pendingTicks>200){int action=pendingAction;pendingAction=-1;needsSync=true;message=UiText.t("Sin respuesta. Actualiza antes de repetir; no se reenvía automáticamente.");if(!readOnly&&action!=BookNetwork.SNAPSHOT)send(BookNetwork.SNAPSHOT,-1,"");}
    }
    private boolean guideOpened,guideGraphDirty;
    private GuidedPlanScreen sheetRoute;
    private List<Node> guideSteps=List.of();
    private Set<String> guideRevealed=Set.of();
    private boolean guideValid;
    boolean progressiveSheet(){return readOnly&&project.guided;}
    private void refreshGuideGraph(){guideSteps=GuideFlow.order(result,project);guideValid=project.guideSignature.equals(GuideFlow.signature(result));guideRevealed=guideValid?GuideFlow.revealed(guideSteps,project.done):Set.of();guideGraphDirty=true;}
    void showGuideGraph(){if(!progressiveSheet()||guidePending())return;guideOpened=true;transition.page();minecraft.setScreen(this);}
    void showGuideDetails(){detailsOpen=true;showGuideGraph();}
    void showGuideTools(){toolsOpen=true;showGuideGraph();}
    void closeGuideSheet(){if(!guidePending())minecraft.setScreen(previous);}
    private void prepareExport(){if(readOnly||guidePending())return;readFields();rebuild(false);if(project.target.isBlank()||result.nodes().isEmpty()){message=UiText.t("Elige un producto");return;}exportProcess();}
    boolean guidePending(){return pendingAction!=-1;}
    String guideMessage(){return message;}
    boolean guideEditable(){return readOnly&&project.guided&&!needsSync;}
    void guideTick(){if(!held().is(readOnly?EngineeringLogbook.SHEET.get():EngineeringLogbook.BOOK.get())){minecraft.setScreen(previous);return;}if(pendingAction!=-1&&++pendingTicks>200){pendingAction=-1;needsSync=true;message=UiText.t("La hoja cambió; vuelve a abrirla");}}
    private void openRoute(){if(pendingAction!=-1)return;if(!readOnly){readFields();rebuild(false);}if(project.target.isBlank()||result.nodes().isEmpty()){message=UiText.t("Elige un producto");return;}if(progressiveSheet()){if(sheetRoute==null)sheetRoute=new GuidedPlanScreen(this,recipes,project,result,true);minecraft.setScreen(sheetRoute);}else minecraft.setScreen(new GuidedPlanScreen(this,recipes,project,result,readOnly));}
    void exportProcess(){if(readOnly||pendingAction!=-1)return;if(!Planner.guideable(result)){message=UiText.t("Resuelve los ciclos o métodos pendientes antes de exportar");return;}try{Project copy=BookData.decode(BookData.encode(project));io.github.engineeringlogbook.core.GuideFlow.freeze(copy,result);if(!io.github.engineeringlogbook.core.GuideFlow.signature(Planner.calculate(recipes.catalog,copy)).equals(copy.guideSignature)){message=UiText.t("No se pudo fijar la ruta exacta");return;}copy.done.addAll(result.nodes().keySet());BookData.decode(BookData.encode(copy));copy.done.clear();send(BookNetwork.EXPORT_GUIDE,-1,BookData.encode(copy));}catch(RuntimeException e){message=UiText.legacy(e.getMessage());}}
    void updateGuide(Set<String> done){if(!guideEditable()||pendingAction!=-1)return;try{Project copy=BookData.decode(BookData.encode(project));copy.done.clear();copy.done.addAll(done);send(BookNetwork.GUIDE_PROGRESS,-1,BookData.encode(copy));}catch(RuntimeException e){message=UiText.legacy(e.getMessage());}}
    private void share(){readFields();rebuild(false);if(project.target.isBlank()){message=UiText.t("Elige un producto");return;}try{send(BookNetwork.SHARE_DRAFT,-1,BookData.encode(project));}catch(RuntimeException ex){message=UiText.legacy(ex.getMessage());}}
    private void exportText(){readFields();rebuild(false);if(project.target.isBlank()){message=UiText.t("Elige un producto");return;}
        StringBuilder out=new StringBuilder(project.name).append(UiText.t("\nObjetivo: ")).append(project.amount).append(recipes.unit(project.target)).append(" ").append(recipes.name(project.target)).append(" / ").append(project.minutes).append(" min\n");
        if(Planner.hasProbabilistic(result))out.append("\n").append(UiText.t("Plan probabilístico: rendimiento esperado, no garantizado"));
        for(Node n:result.nodes().values()){out.append("\n").append(recipes.name(n.material)).append(": ").append(n.demand).append(recipes.unit(n.material));if(n.method!=null)out.append(" | ").append(UiText.machine(n.method.machine())).append(" | ").append(n.operations).append(UiText.t(" operaciones | ")).append(n.machines).append(UiText.t(" estaciones | ")).append(n.rpm).append(" RPM | ").append(fmt(n.stress)).append(UiText.t(" SU estimadas"));else out.append(" | ").append(UiText.legacy(n.reason));}
        out.append(UiText.t("\n\nMateriales externos:\n"));result.bases().forEach((k,v)->out.append(v).append(recipes.unit(k)).append(" ").append(recipes.name(k)).append("\n"));out.append(UiText.t("\nEstimaciones; no simulación física.\n"));minecraft.keyboardHandler.setClipboard(out.toString());message=UiText.t("Guía copiada al portapapeles");
    }
    @Override protected void init(){
        bookFont=BookTypography.create(this.font);
        boolean wasInitialized=initialized;
        if(initialized&&!readOnly&&amount!=null){readFields();searchMemory=search.getValue();}
        if(!initialized){if(project.name.equals("Nuevo plano"))project.name=UiText.t("Nuevo plano");recipes=RecipeCatalog.shared(minecraft);readOnly=held().is(EngineeringLogbook.SHEET.get());sync();if(!plans.isEmpty()){saved=0;project=BookData.decode(BookData.encode(plans.getFirst()));}initialized=true;if(progressiveSheet()){indexOpen=false;detailsOpen=false;followBranch=false;}viewMode=0;markBaseline();if(!readOnly&&!plans.isEmpty())sidebar=1;selected=project.target;}
        BookLayout geometry=BookLayout.of(width,height,readOnly,indexOpen,detailsOpen,toolsOpen);
        inset=geometry.inset();left=geometry.left();right=geometry.right();detailWidth=geometry.detailWidth();top=geometry.top();bottom=PlanSummary.bottom(height,geometry.bottom(),readOnly,toolsOpen);
        panelTabs();
        if(readOnly){initSheet(wasInitialized);return;}
        search=edit(inset,fieldY(),Math.max(20,left-inset-6),fieldH(),searchMemory,80);search.visible=indexOpen;search.active=indexOpen;search.setResponder(s->{targetOffset=0;sidebarOffset=0;filter();});
        int nameWidth=detailsOpen?detailWidth:Math.min(115,(right-left)/3);
        int nameX=detailsOpen?right+5:right-nameWidth;
        int x=left+5,w=Math.max(16,((detailsOpen?right:nameX)-x-10)/3);
        amount=edit(x,fieldY(),w,fieldH(),Long.toString(project.amount),10);minutes=edit(x+w+3,fieldY(),w,fieldH(),Integer.toString(project.minutes),4);rpm=edit(x+2*(w+3),fieldY(),w,fieldH(),Integer.toString(project.rpm),3);
        amount.setFilter(v->v.matches("[0-9]*"));minutes.setFilter(v->v.matches("[0-9]*"));rpm.setFilter(v->v.matches("[0-9]*"));
        name=edit(nameX,fieldY(),nameWidth-10,fieldH(),project.name,64);
        int tabWidth=Math.max(20,(left-inset-9)/2);
        if(indexOpen){button(inset,tabY(),tabWidth,tabH(),"Productos",()->tab(0));
        button(inset+tabWidth+3,tabY(),tabWidth,tabH(),"Planos",()->tab(1));}
        int bw=Math.max(20,((detailsOpen?right:nameX)-left-14)/3);
        button(left+5,tabY(),bw,tabH(),"Calcular",()->{readFields();rebuild(false);});
        button(left+7+bw,tabY(),bw,tabH(),"Modo",this::planningOptions);
        button(left+9+2*bw,tabY(),bw,tabH(),"Encajar",this::fit);
        int sw=Math.max(20,(nameWidth-12)/2);
        button(nameX,tabY(),sw,tabH(),"Guardar",this::save);
        button(nameX+2+sw,tabY(),sw,tabH(),"Guardar copia",()->{saveAsNew=true;save();});
        if(toolsOpen){
        // Upper row: project and paper; lower row: navigation and diagram controls.
        footerButton(1,0,"Nuevo",this::newPlan);footerButton(1,1,"Actualizar",()->send(BookNetwork.SNAPSHOT,-1,""));footerButton(1,2,"Copiar guía",this::exportText);
        footerButton(1,3,"Cargar papel",()->send(BookNetwork.LOAD_PAPER,-1,""));footerButton(1,4,"Compartir plano",this::share);
        footerButton(1,5,"Añadir hojas",()->{if(!indexOpen)requestedPanel=0;tab(2);message=UiText.t("Selecciona una hoja del inventario o importa todas");});footerButton(1,6,"Exportar proceso",this::prepareExport);footerButton(1,7,"Borrar",this::delete);
        footerButton(0,0,"Anterior",()->load(-1));footerButton(0,1,"Siguiente",()->load(1));footerButton(0,2,"Vista",()->setView((viewMode+1)%3));footerButton(0,3,"Técnica",()->setView(2));footerButton(0,4,"Edición",()->{editMode=!editMode;message=editMode?UiText.t("Modo edición"):UiText.t("Modo lectura del diagrama");});
        footerButton(0,5,"Rama +/-",()->{if(!selected.isEmpty()){if(!collapsed.add(selected))collapsed.remove(selected);relayoutGraph();}});footerButton(0,6,"Ver todo",()->{collapsed.clear();relayoutGraph();fit();});footerButton(0,7,"Cerrar",this::onClose);
        }else button(width-inset-52,footer(0),52,15,"Cerrar",this::onClose);
        filter();if(!relayout&&!wasInitialized){rebuild(false);if(!project.target.isBlank())fit();transition.restart();}
    }
    private void initSheet(boolean wasInitialized){
        // Dedicated reader layout: no editable project fields, inventory actions, or book navigation.
        sidebar=0;
        if(toolsOpen){footerButton(0,0,"Encajar",this::fit);
        footerButton(0,1,"Vista",()->{setView((viewMode+1)%3);});
        footerButton(0,2,progressiveSheet()?"Ruta":"Rama +/-",()->{if(progressiveSheet()){openRoute();return;}if(!selected.isEmpty()){if(!collapsed.add(selected))collapsed.remove(selected);relayoutGraph();}});
        footerButton(0,3,"Copiar guía",this::exportText);footerButton(0,4,"Cerrar",this::onClose);
        }else button(width-inset-52,footer(0),52,15,"Cerrar",this::onClose);
        if(!relayout&&!wasInitialized){selected=project.target;rebuild(true);fit();}
        if(progressiveSheet()&&guideGraphDirty){collapsed.clear();autoLayout=true;viewOffsets.clear();selected=guideSteps.stream().filter(n->guideRevealed.contains(n.key)).reduce((a,b)->b).map(n->n.key).orElse("");relayoutGraph();fit();guideGraphDirty=false;}
    }
    private EditBox edit(int x,int y,int w,int h,String value,int limit){EditBox e=new EditBox(bookFont,x+4,y+Math.max(2,(h-9)/2),Math.max(12,w-8),h-Math.max(2,(h-9)/2),Component.literal(UiText.t("Campo")));e.setMaxLength(limit);e.setValue(value);e.setEditable(!readOnly);e.setBordered(false);e.setTextColor(INK);e.setTextColorUneditable(MUTED);addRenderableWidget(e);return e;}
    private void fieldLabel(GuiGraphics g,EditBox e,String title){text(g,title,e.getX()-3,fieldY()-9,INK,e.getWidth()+6);}
    private void fieldFrame(GuiGraphics g,EditBox e){int x=e.getX()-4,y=fieldY(),w=e.getWidth()+8,h=fieldH();box(g,x,y,w,h,e.isFocused()?GOLD:LINE);box(g,x+1,y+1,w-2,h-2,BookPalette.CARD);box(g,x+2,y+1,w-4,1,BookPalette.RULE);}
    /** Standard button input, narration and keyboard focus, with the book's own skin. */
    private final class BookButton extends Button {
        private final String actionKey;private boolean toolbar;private float hoverProgress;private long hoverTime=System.nanoTime();
        BookButton(int x,int y,int w,int h,String label,Runnable action){super(x,y,w,h,UiText.component(label),b->action.run(),DEFAULT_NARRATION);this.actionKey=label;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();boolean focus=active&&(isHovered||isFocused());
            String key=actionKey;
            boolean bookmark=key.equals("Ruta de fabricación")||key.equals("Nodos")||key.equals("Taller")||key.equals("Recursos")||key.equals("Índice")||key.equals("Detalle")||key.equals("Útiles");
            boolean selectedTab=key.equals("Nodos")||key.startsWith("Índice")&&indexOpen||key.startsWith("Detalle")&&detailsOpen||key.startsWith("Útiles")&&toolsOpen||key.equals("Productos")&&sidebar==0||key.equals("Planos")&&sidebar==1||key.equals("Añadir hojas")&&sidebar==2;
            boolean toggled=selectedTab||key.equals("Productos")&&sidebar==0||key.equals("Planos")&&sidebar==1||key.equals("Edición")&&editMode||key.equals("Técnica")&&viewMode==2;
            int paper=!active?0xffd4c29f:focus?0xfff3e7c5:0xffdfd1ae;
            int shade=0xff85613b;
            long now=System.nanoTime();float delta=Math.min(.1f,Math.max(0,(now-hoverTime)/1_000_000_000f));hoverTime=now;
            hoverProgress+=( (focus?1f:0f)-hoverProgress)*Math.min(1,delta*15);
            if(bookmark){paper=BookSkin.bookmarkColor(key);shade=0xff48392e;}
            if(toggled&&!bookmark)paper=0xffbbcead;
            if(bookmark)BookSkin.bookmark(g,x,y,w,h,paper,hoverProgress,selectedTab);else if(toolbar)BookSkin.tool(g,x,y,w,h,focus,toggled||key.equals("Exportar proceso"),key.equals("Borrar"));else BookSkin.control(g,x,y,w,h,paper,shade,focus||toggled,false);
            String raw=UiText.t(toolbar?ToolbarLayout.shortLabel(key,w):key.equals("Ruta de fabricación")?"Ruta":key);boolean priority=toolbar&&Set.of("Exportar proceso","Compartir plano").contains(key);String label=toolbar&&!priority&&measure(raw,false,false)>w-17?"":shorten(raw,Math.max(0,w-(toolbar&&!priority?17:6)),false,bookmark&&measure(raw,false,true)<=w-6);if(isHovered)hoverTip=switch(actionKey){
                case "Índice" -> UiText.t("Mostrar u ocultar el índice de productos, planos y hojas");
                case "Detalle" -> UiText.t("Mostrar u ocultar las anotaciones del proceso");
                case "Útiles" -> UiText.t("Mostrar u ocultar la barra de herramientas");
                case "Guardar" -> saved>=0?UiText.t("Actualizar el plano seleccionado dentro del libro"):UiText.t("Guardar este borrador dentro del libro (máximo 20)");
                case "Guardar copia" -> UiText.t("Crear un plano adicional sin sobrescribir el anterior");
                case "Cargar papel" -> UiText.t("Transferir papel normal del inventario a la bitácora (máximo 64)");
                case "Exportar proceso" -> UiText.t("Exportar la ruta progresiva a una hoja de bitácora en blanco");
                case "Ruta de fabricación", "Ruta" -> UiText.t("Volver a la lista de etapas");
                case "Nodos" -> UiText.t("Gráfico de etapas completadas");
                case "Compartir plano" -> UiText.t("Crear una hoja física con el plano actual; consume un papel");
                case "Añadir hojas" -> UiText.t("Elegir hojas de bitácora del inventario para importar (se consumen)");
                case "Copiar guía" -> UiText.t("Copiar el informe de producción al portapapeles, sin gastar papel");
                case "Vista" -> UiText.t("Alternar vista compacta, expandida y técnica");
                case "Técnica" -> UiText.t("Mostrar datos técnicos en los nodos");
                case "Edición" -> UiText.t("Activar o desactivar el desplazamiento de fichas");
                case "Rama +/-" -> UiText.t("Plegar o desplegar dependencias del nodo seleccionado");
                case "Ver todo" -> UiText.t("Desplegar todas las ramas y encajar el gráfico");
                default -> !label.equals(getMessage().getString())?getMessage().getString():hoverTip;
            };
            if(toolbar){String glyph=priority&&!label.isEmpty()?"":ToolbarLayout.symbol(key);int tw=measure(label,false,false),gw=measure(glyph,false,true),at=x+Math.max(2,(w-gw-(label.isEmpty()?0:(glyph.isEmpty()?0:3)+tw))/2);g.drawString(bookFont,styled(glyph,false,true),at,y+3,key.equals("Borrar")?0xff934c3d:GOLD,false);if(!label.isEmpty())g.drawString(bookFont,styled(label,false,false),at+gw+(glyph.isEmpty()?0:3),y+3,INK,false);}
            else {boolean boldTab=bookmark&&measure(raw,false,true)<=w-6;g.drawString(bookFont,styled(label,false,boldTab),x+(w-measure(label,false,boldTab))/2,y+(h-bookFont.lineHeight)/2-(bookmark?Math.round(hoverProgress*2)+1:0),active?(bookmark?0xffffedcf:INK):MUTED,false);}
        }
    }
    private void button(int x,int y,int w,int h,String text,Runnable action){Button b=new BookButton(x,y,Math.max(20,w),h,text,action);b.active=!readOnly||text.equals("Índice")||text.equals("Detalle")||text.equals("Útiles")||Set.of("Ruta de fabricación","Nodos","Cerrar","Encajar","Vista","Edición","Anterior","Siguiente","Copiar guía","Rama +/-","Ver todo","Técnica").contains(text);addRenderableWidget(b);}
    private void resetFields(){if(readOnly||amount==null)return;amount.setValue(Long.toString(project.amount));minutes.setValue(Integer.toString(project.minutes));rpm.setValue(Integer.toString(project.rpm));name.setValue(project.name);}
    private static long number(String s,long old,long max){try{return Math.max(1,Math.min(max,Long.parseLong(s)));}catch(NumberFormatException e){return old;}}
    private void readFields(){if(readOnly)return;project.amount=number(amount.getValue(),project.amount,1_000_000_000);project.minutes=(int)number(minutes.getValue(),project.minutes,1440);project.rpm=(int)number(rpm.getValue(),project.rpm,256);project.name=name.getValue().isBlank()?UiText.t("Plano"):name.getValue();resetFields();}
    private void filter(){matches=recipes.search(search.getValue());}
    private void choose(String key){if(readOnly)return;readFields();project.target=key;collapsed.clear();selected=key;detailOffset=0;rebuild(true);}
    private void planningOptions(){
        if(readOnly||pendingAction!=-1)return;readFields();
        String material=selected.isBlank()||!recipes.catalog.methods.containsKey(selected)?project.target:selected;
        minecraft.setScreen(new PlanningOptionsScreen(this,recipes,project,material,()->{rebuild(false);fit();}));
    }
    private void rebuild(boolean center){if(center){nodeModes.clear();emiPreview.clear();autoLayout=false;viewOffsets.clear();vertical=false;compactLayout=false;}result=Planner.calculate(recipes.catalog,project);planSummary=PlanSummary.of(result,recipes.assemblies);equipmentOffset=materialsOffset=0;stepNumbers.clear();int ordinal=1;for(Node step:io.github.engineeringlogbook.core.GuideFlow.order(result,project))stepNumbers.put(step.key,ordinal++);if(progressiveSheet())refreshGuideGraph();relayoutGraph();if(center){panX=12;panY=12;zoom=.85;}}
    private final Map<String,Integer> stepNumbers=new HashMap<>();
    private List<Node> visibleCache=List.of();
    private String traceFocus=null;private GraphVisual.Trace cachedTrace;
    private void relayoutGraph(){wireCache.clear();wireGeometry=Long.MIN_VALUE;visibleCache=computeVisibleNodes();traceFocus=null;cachedTrace=null;layout.clear();Map<String,int[]> fresh=GraphVisual.arrange(visibleNodes(),CARD_W,this::cardHeight,vertical,compactLayout);
        fresh.forEach((k,p)->layout.put(k,autoLayout?viewOffsets.getOrDefault(k,p):project.positions.getOrDefault(k,p)));
        if(!layout.containsKey(selected))selected=progressiveSheet()?(visibleNodes().isEmpty()?"":visibleNodes().getLast().key):project.target;
    }
    private void fit(){if(layout.isEmpty())return;int minX=999999,minY=999999,maxX=-999999,maxY=-999999;for(var e:layout.entrySet()){int[] p=e.getValue();minX=Math.min(minX,p[0]);minY=Math.min(minY,p[1]);maxX=Math.max(maxX,p[0]+CARD_W);maxY=Math.max(maxY,p[1]+cardHeight(result.nodes().get(e.getKey())));}zoom=Math.max(GraphZoom.MIN,Math.min(1.35,Math.min((right-left-18.0)/Math.max(1,maxX-minX),(bottom-graphTop()-12.0)/Math.max(1,maxY-minY))));panX=(right-left-10-(maxX-minX)*zoom)/2-minX*zoom;panY=(bottom-graphTop()-6-(maxY-minY)*zoom)/2-minY*zoom;}
    private void save(){int index=saveAsNew?-1:saved;saveAsNew=false;if(readOnly)return;readFields();if(project.target.isBlank()){message=UiText.t("Elige un producto");return;}if(index<0&&plans.size()>=BookData.MAX){message=UiText.t("Límite: 20 planos");return;}try{if(project.projectId.isBlank()||(index<0&&saved>=0))project.projectId=UUID.randomUUID().toString();send(BookNetwork.SAVE,index,BookData.encode(project));}catch(RuntimeException e){message=UiText.legacy(e.getMessage());}rebuild(false);}
    private void load(int direction){if(plans.isEmpty()){message=UiText.t("No hay planos guardados");return;}openPlan(saved<0?0:Math.floorMod(saved+direction,plans.size()));}
    private boolean confirmDelete;
    private void delete(){if(readOnly)return;if(saved<0){message=UiText.t("Selecciona un plano guardado");return;}if(!confirmDelete){confirmDelete=true;message=UiText.t("Pulsa Borrar otra vez para confirmar");return;}confirmDelete=false;send(BookNetwork.DELETE,saved,"");}
    private List<Node> visibleNodes(){return visibleCache;}
    private List<Node> computeVisibleNodes(){if(progressiveSheet())return guideSteps.stream().filter(n->guideRevealed.contains(n.key)).toList();Set<String> seen=new HashSet<>();ArrayDeque<String> queue=new ArrayDeque<>();if(result.nodes().containsKey(project.target))queue.add(project.target);while(!queue.isEmpty()){String k=queue.remove();if(!seen.add(k)||collapsed.contains(k))continue;Node n=result.nodes().get(k);if(n!=null)queue.addAll(n.children.keySet());}return result.nodes().values().stream().filter(n->seen.contains(n.key)).toList();}
    private String modeName(){return switch(viewMode){case 0->UiText.t("COMPACTA");case 2->UiText.t("INGENIERÍA");default->UiText.t("EXPANDIDA");};}
    private void drawIcon(GuiGraphics g,String key,int x,int y){ItemStack item=recipes.icon(key);if(!item.isEmpty())g.renderItem(item,x,y);else if(key.startsWith("fluid/")){g.renderItem(new ItemStack(net.minecraft.world.item.Items.BUCKET),x,y);box(g,x+5,y+5,6,3,FLUID);text(g,"?",x+10,y+8,INK,6);}else{box(g,x+2,y+2,12,12,LINE);text(g,"?",x+5,y+4,INK,8);}
        int sx=iconOriginX+(int)Math.floor(x*iconScale),sy=iconOriginY+(int)Math.floor(y*iconScale);int ex=iconOriginX+(int)Math.ceil((x+16)*iconScale),ey=iconOriginY+(int)Math.ceil((y+16)*iconScale);int a=Math.max(sx,iconClipX),b=Math.max(sy,iconClipY),c=Math.min(ex,iconClipRight),d=Math.min(ey,iconClipBottom);if(c>a&&d>b)iconHits.add(new IconHit(a,b,c-a,d-b,key,iconContext,iconDirect,iconNode));
    }
    private void resultIcon(GuiGraphics g,String key,int x,int y){
        int ox=iconOriginX,oy=iconOriginY;double scale=iconScale;
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(1.5f,1.5f,1);
        iconOriginX=ox+(int)Math.floor(x*scale);iconOriginY=oy+(int)Math.floor(y*scale);iconScale=scale*1.5;
        drawIcon(g,key,0,0);iconOriginX=ox;iconOriginY=oy;iconScale=scale;g.pose().popPose();
    }
    private void bar(GuiGraphics g,int x,int y,int w,double fraction,int color){if(w<3)return;box(g,x,y,w,6,BookPalette.EDGE);box(g,x+1,y+1,w-2,4,0xffe2d1b5);int n=(int)Math.round((w-2)*(Double.isFinite(fraction)?Math.max(0,Math.min(1,fraction)):0));if(n>0)box(g,x+1,y+1,n,4,color);}
    private String inputChoice(Node n,int i){return n.chosenInputs.get(i);}

    // This screen paints its own opaque background. Screen.render invokes
    // renderBackground before its widgets; the vanilla implementation blurs
    // the framebuffer, including our already-painted graph and panels.
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float dt) {
        // Deliberately empty: no vanilla blur or translucent background here.
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==76&&(mods&3)==3&&!readOnly){resourceLab();return true;}if(key==66&&(mods&3)==3){try{var target=minecraft.gameDirectory.toPath().resolve("engineering-logbook").resolve("backups").resolve("book-"+UUID.randomUUID()+".snbt");io.github.engineeringlogbook.core.AtomicDraft.write(target,p->java.nio.file.Files.writeString(p,BookData.tag(held()).toString()));message=UiText.t("Copia íntegra del libro: ")+target.getFileName();}catch(Exception e){message=UiText.t("No se guardó la copia: ")+e.getMessage();}return true;}return super.keyPressed(key,scan,mods);}
    @Override public void onClose(){if(progressiveSheet()&&guidePending())return;if(!readOnly&&initialized&&amount!=null&&!canNavigate(-2))return;minecraft.setScreen(previous);}
    private void text(GuiGraphics g,String s,int x,int y,int color,int max){styledText(g,s,x,y,color,max,false,false);}
    private void box(GuiGraphics g,int x,int y,int w,int h,int color){if(w>0&&h>0)g.fill(x,y,x+w,y+h,color);}
    private void action(GuiGraphics g,String s,int x,int y,int w,Runnable r){if(y<top||y+15>bottom)return;BookSkin.tool(g,x,y,w,14,pointerX>=x&&pointerX<x+w&&pointerY>=y&&pointerY<y+14,false,false);text(g,UiText.t(s),x+3,y+3,INK,w-6);if(pointerX>=x&&pointerX<x+w&&pointerY>=y&&pointerY<y+14)hoverTip=UiText.t(s);if(!readOnly||s.equals("Ver recetas en EMI")||s.equals("Guía del proceso"))hits.add(new Hit(x,y,w,14,r));}
    private static String fmt(double d){return String.format(Locale.ROOT,"%.1f",d);}
    private int originX(){return left+5+GraphZoom.pixel(panX);}private int originY(){return graphTop()+3+GraphZoom.pixel(panY);}private int gx(int x){return GraphZoom.coordinate(left+5,panX,x,zoom);}private int gy(int y){return GraphZoom.coordinate(graphTop()+3,panY,y,zoom);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        hits.clear();iconHits.clear();edgeHits.clear();wireHits.clear();emiPreview.beginFrame();hoverTip="";pointerX=mx;pointerY=my;renderDelta=dt;if(readOnly){renderSheet(g,mx,my,dt);return;}
        BookSkin.draw(g,width,height,left,inset,false);
        BookSkin.heading(g,inset,9,width-2*inset,13);
        int titleSpace=headerLayout().titleWidth();boolean emblem=titleSpace>=130;if(emblem)BookSkin.emblem(g,inset+4,10);titleText(g,UiText.t("Bitácora del Ingeniero"),inset+(emblem?18:4),11,INK,titleSpace-(emblem?14:0));
        if(indexOpen)text(g,sidebar==0?UiText.t("Buscar material"):sidebar==1?UiText.t("Buscar plano"):UiText.t("Buscar hoja"),inset,fieldY()-9,MUTED,left-inset-6);
        fieldLabel(g,amount,UiText.t("Cantidad"));fieldLabel(g,minutes,UiText.t("Minutos"));fieldLabel(g,rpm,"RPM");fieldLabel(g,name,UiText.t("Nombre del plano"));
        pagePanels(g);
        if(indexOpen&&bottom>top+17){iconRegion(inset-1,top+1,left-4,bottom-1,false);g.enableScissor(inset-1,top+1,left-4,bottom-1);renderSidebar(g,mx,my);g.disableScissor();}
        String graphTitle=(recipes.indexing()?UiText.t("Indexando alternativas de EMI…")+" | ":"")+modeName()+" | "+(project.automatic?PlanningOptionsScreen.goalLabel(project.goal):UiText.t("MANUAL"))+" | "+result.nodes().size()+UiText.t(" nodos | ")+result.machines()+UiText.t(" maq. | ")+fmt(result.stress())+" SU*";
        tech(g,graphTitle,left+7,top+5,GOLD,right-left-15);
        if(mx>left+3&&mx<right-3&&my>=top&&my<top+17)hoverTip=graphTitle;
        if(bottom>top+17){graphTools(g,mx,my);renderGraph(g,mx,my);if(detailsOpen)renderDetails(g);}
        renderPlanSummary(g,mx,my);toolbar(g);
        if(!message.isBlank())text(g,message,inset, height-10,MUTED,width-2*inset);
        // All controls share the same palette and render above the canvas.
        if(my>=bottom+12&&my<footer(!toolsOpen?0:1)&&!message.isBlank())hoverTip=message;
        for(EditBox e:List.of(search,amount,minutes,rpm,name))if(e.visible)fieldFrame(g,e);
        super.render(g,mx,my,dt);renderHover(g,mx,my);transition.draw(g,width,height);
    }
    private void renderPlanSummary(GuiGraphics g,int mx,int my){
        if(planSummary==null)return;int h=PlanSummary.rowHeight(height);int x=inset+2,y=bottom+PlanSummary.GAP,w=width-2*inset-4;
        BookSkin.panel(g,x-2,y-2,w+4,2*h+4,0xffe6d2aa);
        summaryRow(g,mx,my,x,y,w,h,UiText.t("Equipo · ")+planSummary.processes().size(),planSummary.equipment(),equipmentOffset,0);
        summaryRow(g,mx,my,x,y+h,w,h,"Materiales",planSummary.materials(),materialsOffset,1);
    }
    private void summaryRow(GuiGraphics g,int mx,int my,int x,int y,int w,int h,String label,Map<String,Long> entries,int offset,int section){
        int head=Math.min(92,Math.max(65,w/4)),end=x+w-25;box(g,x,y,w,h,section==0?0xffefe1ca:BookPalette.PANEL);box(g,x,y,3,h,section==0?0xff88613d:0xff55725b);box(g,x+head-2,y+2,1,h-4,LINE);text(g,label,x+4,y+(h-8)/2,GOLD,head-6);
        hits.add(new Hit(x,y,head,h,()->summaryScreen(section)));text(g,UiText.t("Ver ›"),end,y+(h-8)/2,GOLD,25);hits.add(new Hit(end,y,25,h,()->summaryScreen(section)));
        iconRegion(x+head,y,end,y+h,true);g.enableScissor(x+head,y,end,y+h);int at=x+head+2,i=0;int size=Math.min(16,h-2);
        for(var entry:entries.entrySet()){if(i++<offset)continue;String k=entry.getKey(),qty="×"+entry.getValue()+recipes.unit(k);int slot=size+bookFont.width(qty)+8;if(at+slot>end)break;scaledIcon(g,k,at,y+(h-size)/2,size,recipes.name(k)+" · "+entry.getValue()+recipes.unit(k)+(section==0?UiText.t(" · equipo estimado"):UiText.t(" · material externo")));text(g,qty,at+size+2,y+(h-8)/2,INK,slot-size-3);at+=slot;}
        g.disableScissor();if(mx>=x&&mx<x+w&&my>=y&&my<y+h)hoverTip=section==0?UiText.t("Equipo estimado · clic en Procesos para ver etapas y máquinas · rueda: más equipo"):UiText.t("Materiales externos · clic en Materiales para ver la lista y sobrantes · rueda: más materiales");
    }
    private void pagePanels(GuiGraphics g){
        if(indexOpen)BookSkin.panel(g,inset-2,top,left-inset-4,bottom-top,0xffe4d9ba);
        BookSkin.panel(g,left+3,top,right-left-6,bottom-top,0xfff2e7cc);
        if(detailsOpen)BookSkin.panel(g,right+1,top,detailWidth,bottom-top,0xffe4d9ba);
        if(indexOpen)BookSkin.rule(g,inset-1,top+16,left-6);
        BookSkin.rule(g,left+4,top+16,right-4);
        if(detailsOpen)BookSkin.rule(g,right+2,top+16,width-inset-1);
    }
    private boolean matchesProject(Project p){String q=search.getValue().strip().toLowerCase(Locale.ROOT);return (p.name+" "+recipes.name(p.target)+" "+p.target).toLowerCase(Locale.ROOT).contains(q);}
    private List<Integer> visiblePlanIndices(){List<Integer> indices=new ArrayList<>();for(int i=0;i<plans.size();i++)if(matchesProject(plans.get(i)))indices.add(i);return indices;}
    private List<SheetEntry> visibleSheets(){return sheets().stream().filter(e->matchesProject(e.plan())).toList();}
    private void renderSidebar(GuiGraphics g,int mx,int my){
        int y=top+20,w=left-inset-6;
        if(sidebar==0){text(g,UiText.t("PRODUCTOS · ")+matches.size(),inset+1,top+5,GOLD,w);for(int i=targetOffset;i<matches.size()&&y+21<bottom;i++,y+=22){String k=matches.get(i);BookSkin.listRow(g,inset,y,w,20,k.equals(project.target),mx>=inset&&mx<left-4&&my>=y&&my<y+21,(i&1)!=0);drawIcon(g,k,inset+2,y+2);text(g,recipes.name(k),inset+22,y+6,INK,left-inset-27);hits.add(new Hit(inset,y,w,21,()->choose(k)));}return;}
        if(sidebar==1){text(g,UiText.t("PLANOS · ")+plans.size()+"/20",inset+1,top+5,GOLD,w);if(plans.isEmpty()){text(g,UiText.t("Sin planos guardados"),inset+1,y,MUTED,w);text(g,UiText.t("Usa Guardar"),inset+1,y+13,MUTED,w);return;}
            var indices=visiblePlanIndices();if(indices.isEmpty()){text(g,UiText.t("Sin coincidencias"),inset+1,y,MUTED,w);return;}for(int i=sidebarOffset;i<indices.size()&&y+30<bottom;i++,y+=31){final int index=indices.get(i);Project p=plans.get(index);BookSkin.listRow(g,inset,y,w,29,index==saved,mx>=inset&&mx<left-4&&my>=y&&my<y+29,(i&1)!=0);drawIcon(g,p.target,inset+2,y+5);text(g,(index+1)+". "+p.name,inset+22,y+4,index==saved?GOLD:INK,left-inset-27);text(g,p.amount+recipes.unit(p.target)+" / "+p.minutes+" min",inset+22,y+16,MUTED,left-inset-27);hits.add(new Hit(inset,y,w,29,()->openPlan(index)));if(mx>=inset&&mx<left-4&&my>=y&&my<y+29)hoverTip=p.name+" · "+recipes.name(p.target);}
            return;
        }
        var entries=visibleSheets();text(g,UiText.t("HOJAS · ")+entries.size(),inset+1,top+5,GOLD,w);if(entries.isEmpty()){text(g,sheets().isEmpty()?UiText.t("No hay hojas con planos"):UiText.t("Sin coincidencias"),inset+1,y,MUTED,w);text(g,sheets().isEmpty()?UiText.t("Usa Compartir"):UiText.t("Cambia la búsqueda"),inset+1,y+13,MUTED,w);return;}
        box(g,inset,y,w,15,0xffd9bc87);text(g,UiText.t("Todas (inventario)"),inset+3,y+3,INK,w-5);hits.add(new Hit(inset,y,w,15,this::importAll));y+=19;
        for(int i=sidebarOffset;i<entries.size()&&y+30<bottom;i++,y+=31){SheetEntry e=entries.get(i);Project p=e.plan();BookSkin.listRow(g,inset,y,w,29,false,mx>=inset&&mx<left-4&&my>=y&&my<y+29,(i&1)!=0);drawIcon(g,p.target,inset+2,y+5);text(g,p.name,inset+22,y+3,INK,left-inset-27);text(g,UiText.t("Añadir · ")+p.amount,inset+22,y+16,GOLD,left-inset-27);hits.add(new Hit(inset,y,w,29,()->importSheet(e)));if(mx>=inset&&mx<left-4&&my>=y&&my<y+29)hoverTip=UiText.t("Importar ")+p.name+UiText.t(" (consume esta hoja)");}
    }
    private void renderSheet(GuiGraphics g,int mx,int my,float dt){
        BookSkin.draw(g,width,height,left,inset,true);
        BookSkin.heading(g,inset,9,width-2*inset,13);
        titleText(g,UiText.t("Hoja de bitácora · visor de plano"),inset+4,11,GOLD,headerLayout().titleWidth());
        text(g,project.target.isBlank()?UiText.t("Hoja en blanco"):project.name,inset,27,INK,width-2*inset);
        text(g,project.target.isBlank()?UiText.t("Usa Exportar proceso o Compartir plano desde la bitácora."):recipes.name(project.target)+" · "+project.amount+recipes.unit(project.target)+" / "+project.minutes+" min · "+project.rpm+" RPM",inset,37,MUTED,width-2*inset);
        pagePanels(g);
        if(indexOpen){iconRegion(inset,top+17,left-4,bottom-1,true);text(g,UiText.t("MATERIALES"),inset+1,top+5,GOLD,left-inset-6);int y=top+20,i=0;for(var e:result.bases().entrySet()){if(i++<sidebarOffset)continue;if(y+21>=bottom)break;drawIcon(g,e.getKey(),inset+1,y);text(g,recipes.name(e.getKey()),inset+21,y+1,INK,left-inset-26);text(g,e.getValue()+recipes.unit(e.getKey()),inset+21,y+11,MUTED,left-inset-26);y+=22;}}
        tech(g,progressiveSheet()?UiText.t("Nodos desbloqueados: ")+guideRevealed.size()+" / "+guideSteps.size():modeName()+" · "+result.machines()+UiText.t(" maq. · ")+fmt(result.stress())+" SU*",left+7,top+5,GOLD,right-left-15);
        if(project.target.isBlank()){text(g,UiText.t("Sin plano almacenado"),left+9,top+24,INK,right-left-18);text(g,UiText.t("Comparte un plano desde el libro"),left+9,top+39,MUTED,right-left-18);}else{graphTools(g,mx,my);renderGraph(g,mx,my);if(detailsOpen)renderDetails(g);}
        if(progressiveSheet()){int y=bottom+PlanSummary.GAP,h=PlanSummary.rowHeight(height);BookSkin.panel(g,inset,y,width-2*inset,2*h,0xffe6d2aa);text(g,UiText.t("Nodos desbloqueados: ")+guideRevealed.size()+" / "+guideSteps.size(),inset+4,y+3,GOLD,width-2*inset-8);bar(g,inset+4,y+h,width-2*inset-8,guideRevealed.size()/(double)Math.max(1,guideSteps.size()),GREEN);}else renderPlanSummary(g,mx,my);toolbar(g);if(!message.isBlank())text(g,message,inset,height-10,MUTED,width-2*inset);
        super.render(g,mx,my,dt);renderHover(g,mx,my);
    }
    private void graphTools(GuiGraphics g,int mx,int my){
        int x=left+5,y=top+18,w=right-left-10;if(w<30)return;
        String[] labels={vertical?UiText.t("Vertical"):UiText.t("Horizontal"),viewMode==0?UiText.t("Expandir"):UiText.t("Compactar"),followBranch?UiText.t("Foco ✓"):UiText.t("Foco"), UiText.t("Centrar"),legend?UiText.t("Leyenda −"):UiText.t("Leyenda +"), UiText.t("Ordenar"),UiText.t(progressiveSheet()?"Ruta":"Guía paso a paso")};
        String[] tips={UiText.t("Cambiar orientación del árbol"),UiText.t("Expandir máquinas y recetas de todas las etapas / compactar"),UiText.t("Seguir las entradas y el camino al objetivo del nodo seleccionado"),UiText.t("Centrar la ficha seleccionada"),UiText.t("Mostrar u ocultar la leyenda"),UiText.t("Ordenar automáticamente sin borrar posiciones guardadas"),UiText.t("Ruta de fabricación paso a paso")};
        Runnable[] ops={()->arrange(!vertical,compactLayout),()->setView(viewMode==0?1:0),()->followBranch=!followBranch,this::centerSelected,this::toggleLegend,()->arrange(vertical,compactLayout),this::openRoute};
        if(!readOnly){labels=Arrays.copyOf(labels,8);labels[7]=UiText.t("Autoensamblar");tips=Arrays.copyOf(tips,8);tips[7]=UiText.t("Generar montaje editable de la receta seleccionada en el taller");ops=Arrays.copyOf(ops,8);ops[7]=this::selectedAssembly;}
        for(int i=0;i<labels.length;i++){int a=x+w*i/labels.length,b=x+w*(i+1)/labels.length-1;boolean hover=mx>=a&&mx<b&&my>=y&&my<y+15;BookSkin.tool(g,a,y,b-a,15,hover,(i==2&&followBranch)||(i==4&&legend),false);String label=shorten(w<240?new String[]{vertical?"V":"H",viewMode==0?"+":"−",followBranch?"F✓":"F","◎","?","↻","→","⚙"}[i]:labels[i],b-a-4,false,false);text(g,label,a+Math.max(2,(b-a-measure(label,false,false))/2),y+3,INK,b-a-4);if(hover)hoverTip=tips[i]+(i==4&&legend&&legendHeight()==0?UiText.t(" · Amplía el espacio del plano para mostrar la leyenda."):"");hits.add(new Hit(a,y,b-a,15,ops[i]));}
        if(legendHeight()>0){int yy=y+17;box(g,x,yy,w,44,LINE);box(g,x+1,yy+1,w-2,42,0xfff5e6c2);int half=w/2;titleText(g,UiText.t("Leyenda del flujo"),x+4,yy+3,GOLD,w-8);box(g,x+5,yy+17,12,3,ITEM);text(g,UiText.t("Objetos →"),x+21,yy+13,INK,half-23);box(g,x+half+4,yy+17,12,3,FLUID);text(g,UiText.t("Fluidos (mB)"),x+half+20,yy+13,INK,w-half-24);text(g,UiText.t("Oro: objetivo · gris: suministro · ! ocupación"),x+4,yy+24,MUTED,w-8);text(g,UiText.t("Ocupación = uso de capacidad · ✓ completado"),x+4,yy+34,MUTED,w-8);if(mx>=x&&mx<x+w&&my>=yy&&my<yy+44)hoverTip=UiText.t("Material base: suministro externo. Coproducto: salida adicional. Ocupación: fracción del tiempo disponible de las estaciones. Las flechas apuntan al proceso consumidor.");}
    }
    private Node nodeAt(List<Node> visible,int mx,int my){if(!graph(mx,my))return null;for(int i=visible.size()-1;i>=0;i--){Node n=visible.get(i);int[] p=layout.get(n.key);if(p!=null&&mx>=gx(p[0])&&mx<gx(p[0])+CARD_W*zoom&&my>=gy(p[1])&&my<gy(p[1])+cardHeight(n)*zoom)return n;}return null;}
    private void wireHit(int ax,int ay,int bx,int by,String key,String desc){wireHits.add(new EdgeHit(Math.min(ax,bx)-3,Math.min(ay,by)-3,Math.abs(bx-ax)+7,Math.abs(by-ay)+7,key,desc));}
    private void segment(GuiGraphics g,int ax,int ay,int bx,int by,int c,int thick){if(ax==bx)box(g,ax-thick/2,Math.min(ay,by),thick,Math.abs(by-ay)+1,c);else box(g,Math.min(ax,bx),ay-thick/2,Math.abs(bx-ax)+1,thick,c);}
    private void arrow(GuiGraphics g,int x,int y,boolean v,int dir,int color){for(int i=0;i<6;i++){if(v)box(g,x-i,y+dir*i,i*2+1,1,color);else box(g,x+dir*i,y-i,1,i*2+1,color);}}
    private void renderGraph(GuiGraphics g,int mx,int my){
        int x0=left+4,y0=graphTop(),x1=right-3,y1=bottom-1;if(x1<=x0||y1<=y0)return;
        iconRegion(x0,y0,x1,y1,true);g.enableScissor(x0,y0,x1,y1);
        int step=Math.max(8,(int)(16*zoom)),major=step*4;
        box(g,x0,y0,x1-x0,y1-y0,BookPalette.CANVAS);
        for(int x=x0+Math.floorMod((int)panX,step);x<x1;x+=step)box(g,x,y0,1,y1-y0,Math.floorMod(x-x0-(int)panX,major)==0?BookPalette.GRID_MAJOR:BookPalette.GRID);
        for(int y=y0+Math.floorMod((int)panY,step);y<y1;y+=step)box(g,x0,y,x1-x0,1,Math.floorMod(y-y0-(int)panY,major)==0?BookPalette.GRID_MAJOR:BookPalette.GRID);
        if(layout.isEmpty())text(g,UiText.t(progressiveSheet()?(guideValid?"Completa la primera etapa para desbloquear el gráfico":"Las recetas cambiaron; exporta una guía nueva"):"Elige un producto para trazar el plano"),x0+8,y0+12,MUTED,x1-x0-12);
        int cw=Math.max(12,(int)(CARD_W*zoom));List<Node> visible=visibleNodes();Node hover=nodeAt(visible,mx,my);String focus=followBranch?selected:"";if(cachedTrace==null||!Objects.equals(traceFocus,focus)){traceFocus=focus;cachedTrace=GraphVisual.trace(visible,collapsed,focus);}GraphVisual.Trace trace=cachedTrace;boolean focusing=!trace.nodes().isEmpty();
        // Each dependency is routed to its consumer; distinct ports and channels reduce coincident edges.
        Map<String,Integer> incoming=new HashMap<>(),usedIncoming=new HashMap<>();for(Node n:visible)if(!collapsed.contains(n.key))for(String child:n.children.keySet())if(layout.containsKey(child))incoming.merge(child,1,Integer::sum);
        record Label(int x,int y,int color,Node source,Node target,long flow,boolean faded,int lo,int hi){} List<Label> labels=new ArrayList<>();
        int ox=originX(),oy=originY();Map<String,int[]> cardRects=new LinkedHashMap<>();long geometry=vertical?1:0;for(Node node:visible){int[] pt=layout.get(node.key);if(pt!=null){int[] rect={gx(pt[0])-ox-2,gy(pt[1])-oy-2,cw+4,Math.max(8,(int)(cardHeight(node)*zoom))+4};cardRects.put(node.key,rect);geometry=31*geometry+node.key.hashCode();geometry=31*geometry+Arrays.hashCode(rect);}}if(geometry!=wireGeometry){wireGeometry=geometry;wireCache.clear();}
        long routeStart=System.nanoTime();int newRoutes=0;
        for(Node n:visible){int[] pos=layout.get(n.key);if(pos==null||collapsed.contains(n.key))continue;int x=gx(pos[0]),y=gy(pos[1]),ch=Math.max(8,(int)(cardHeight(n)*zoom)),i=0,count=n.children.size();for(String child:n.children.keySet()){int[] q=layout.get(child);if(q==null)continue;Node source=result.nodes().get(child);int xx=gx(q[0]),yy=gy(q[1]),childH=Math.max(8,(int)(cardHeight(source)*zoom));int j=usedIncoming.merge(child,1,Integer::sum)-1;if(Math.max(x+cw,xx+cw)<x0||Math.min(x,xx)>x1||Math.max(y+ch,yy+childH)<y0||Math.min(y,yy)>y1){i++;continue;}boolean active=!focusing||trace.edges().contains(new GraphVisual.Edge(n.key,child));int def=source.material.startsWith("fluid/")?FLUID:source.method==null?0xff80705d:n.key.equals(project.target)?GOLD:ITEM;int color=BookSkin.processInk(project.colors.getOrDefault(n.material,def));if(!active)color=GraphVisual.mix(color,0xfff2e7cc,70);int thick=active&&focusing?3:2;
            int ax,ay,bx,by,mid,lx,ly;long flow=Planner.timesForDisplay(n.operations,n.children.get(child));String desc=recipes.name(source.material)+" → "+recipes.name(n.material)+" | Total: "+flow+recipes.unit(source.material)+UiText.t(" | Por operación: ")+n.children.get(child)+recipes.unit(source.material)+" | "+(source.method==null?UiText.t("Suministro externo"):UiText.t("Producto derivado"));
            boolean forward=vertical?yy>=y:xx>=x;
            if(vertical){ax=x+(i+1)*cw/(count+1);ay=forward?y+ch:y;bx=xx+(j+1)*cw/(incoming.get(child)+1);by=forward?yy:yy+childH;}
            else{ax=forward?x+cw:x;ay=y+(i+1)*ch/(count+1);bx=forward?xx:xx+cw;by=yy+(j+1)*childH/(incoming.get(child)+1);}
            GraphVisual.Edge edgeKey=new GraphVisual.Edge(n.key,child);List<int[]> route=wireCache.get(edgeKey);
            if(route==null&&(newRoutes==0||newRoutes<8&&System.nanoTime()-routeStart<4_000_000L)){newRoutes++;List<int[]> obstacles=new ArrayList<>();cardRects.forEach((key,rect)->{if(!key.equals(n.key)&&!key.equals(child))obstacles.add(rect);});route=GraphVisual.route(ax-ox,ay-oy,bx-ox,by-oy,vertical,obstacles,(i-(count-1)/2)*5);wireCache.put(edgeKey,route);}
            if(route==null||route.isEmpty()){int d=forward?5:-5;int ex=vertical?ax:ax+d,ey=vertical?ay+d:ay;int fx=vertical?bx:bx-d,fy=vertical?by-d:by;segment(g,ax,ay,ex,ey,color,thick);segment(g,bx,by,fx,fy,color,thick);wireHit(ax,ay,ex,ey,source.material,desc);wireHit(bx,by,fx,fy,source.material,desc);box(g,ex-1,ey-1,3,3,color);box(g,fx-1,fy-1,3,3,color);i++;continue;}
            int longest=-1,lo=0,hi=0;lx=ax;ly=ay;
            for(int k=1;k<route.size();k++){int[] rawA=route.get(k-1),rawB=route.get(k);int[] a={rawA[0]+ox,rawA[1]+oy},b={rawB[0]+ox,rawB[1]+oy};segment(g,a[0],a[1],b[0],b[1],color,thick);wireHit(a[0],a[1],b[0],b[1],source.material,desc);int length=Math.abs(a[0]-b[0])+Math.abs(a[1]-b[1]);if((vertical?a[1]==b[1]:a[0]==b[0])&&length>longest){longest=length;lx=(a[0]+b[0])/2;ly=(a[1]+b[1])/2;lo=vertical?Math.min(a[0],b[0]):Math.min(a[1],b[1]);hi=vertical?Math.max(a[0],b[0]):Math.max(a[1],b[1]);}}
            arrow(g,ax+(!vertical?(forward?1:-1):0),ay+(vertical?(forward?1:-1):0),vertical,forward?1:-1,color);
            labels.add(new Label(lx,ly,color,source,n,flow,!active,lo,hi));i++;}}
        // Place badges in free space, never on top of a node or another badge.
        List<int[]> occupied=new ArrayList<>();for(Node n:visible){int[] p=layout.get(n.key);if(p!=null)occupied.add(new int[]{gx(p[0])-1,gy(p[1])-1,cw+2,Math.max(8,(int)(cardHeight(n)*zoom))+2});}
        labels.sort(Comparator.comparing(Label::faded));for(Label l:labels){if(l.faded||zoom<.25)continue;String label=l.source.material.startsWith("fluid/")?l.flow+" mB":"x"+l.flow;int ww=measure(label,true,false)+21,hh=17;int[] rect=null;for(int k=0;k<13;k++){int d=k==0?0:((k+1)/2)*19*(k%2==1?1:-1);int center=(vertical?l.x:l.y)+d;if(center<l.lo||center>l.hi)continue;int ax=l.x-ww/2+(vertical?d:0),ay=l.y-hh/2+(vertical?0:d);int[] r={ax,ay,ww,hh};if(ax<x0||ay<y0||ax+ww>x1||ay+hh>y1||occupied.stream().anyMatch(o->overlap(o,r)))continue;rect=r;break;}if(rect==null)continue;occupied.add(rect);int ax=rect[0],ay=rect[1];box(g,ax,ay,ww,hh,l.color);box(g,ax+1,ay+1,ww-2,hh-2,l.faded?0xffeadbb8:0xfffdf0d0);ItemStack stack=recipes.icon(l.source.material);if(!stack.isEmpty()){g.pose().pushPose();g.pose().translate(ax+2,ay+2,0);g.pose().scale(.75f,.75f,1);g.renderItem(stack,0,0);g.pose().popPose();}else text(g,l.source.material.startsWith("fluid/")?"~":"•",ax+4,ay+4,l.color,12);tech(g,label,ax+15,ay+4,l.faded?MUTED:INK,ww-16);long per=l.target.children.get(l.source.key);edgeHits.add(new EdgeHit(ax,ay,ww,hh,l.source.material,recipes.name(l.source.material)+" → "+recipes.name(l.target.material)+UiText.t(" | total ")+l.flow+recipes.unit(l.source.material)+UiText.t(" | por operación ")+per+recipes.unit(l.source.material)+" | "+(l.source.method==null?UiText.t("suministro externo"):UiText.t("producto derivado"))));}
        Node busiest=visible.stream().filter(v->v.method!=null&&v.machines>0).max(Comparator.comparingDouble(v->v.utilization)).orElse(null);
        for(Node n:visible){int[] p=layout.get(n.key);if(p==null)continue;int x=gx(p[0]),y=gy(p[1]),ch=Math.max(8,(int)(cardHeight(n)*zoom)),mode=nodeMode(n);if(x+cw<x0||x>x1||y+ch<y0||y>y1)continue;boolean active=!focusing||trace.nodes().contains(n.key),chosen=n.key.equals(selected),done=project.done.contains(project.guided?n.key:n.material),root=n.key.equals(project.target);int accent=n.method==null?0xff826a4d:BookSkin.processInk(ProcessVisual.color(n.method.machine()));int border=chosen?0xff9b521b:done?GREEN:root?GOLD:accent;int paper=BookPalette.CARD;if(!active){border=GraphVisual.mix(border,paper,55);accent=GraphVisual.mix(accent,paper,50);}BookSkin.node(g,x,y,cw,ch,border,paper,chosen);
            if(GraphZoom.detail(zoom)){cardFaded=!active;iconOriginX=x;iconOriginY=y;iconScale=zoom;iconNode=n.key;iconContext=UiText.t("Resultado / material: ")+n.demand+recipes.unit(n.material);g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale((float)zoom,(float)zoom,1);
                box(g,3,3,CARD_W-6,34,GraphVisual.mix(accent,paper,90));box(g,3,5,2,cardHeight(n)-10,accent);resultIcon(g,n.material,10,7);cardText(g,stepNumbers.getOrDefault(n.key,0)+" · "+recipes.name(n.material),41,6,INK,CARD_W-65,false,true);cardText(g,n.demand+recipes.unit(n.material),41,22,GOLD,CARD_W-65,true,false);cardText(g,done?"✓":root?"★":collapsed.contains(n.key)?"+":n==busiest?"!":n.material.startsWith("fluid/")?"~":n.method==null?"B":"·",CARD_W-21,6,border,17,false,true);if(n.method!=null){boolean fluid=n.method.inputs().stream().anyMatch(input->input.options().stream().anyMatch(k->k.startsWith("fluid/")));String marker=n.method.probabilistic()?"~":fluid?"~":recipes.catalog.forItem(n.material).size()>1?"≡":"";cardText(g,marker,CARD_W-21,22,fluid?FLUID:border,17,false,true);}
                {if(n.method==null){cardText(g,UiText.legacy(n.reason),11,44,MUTED,CARD_W-22,false,false);cardText(g,UiText.t("SUMINISTRO EXTERNO"),11,62,accent,CARD_W-22,false,true);}else{int ix=11;iconContext=equipmentContext(n);for(String key:recipes.equipment(n.method).stream().limit(3).toList()){drawIcon(g,key,ix,44);ix+=20;}cardText(g,(UiText.machine(n.method.machine())+(n.method.probabilistic()?" ~":"")),ix+2,43,INK,CARD_W-ix-10,false,true);cardText(g,n.machines+UiText.t(" est. · ")+(n.method.kinetic()?n.rpm+" RPM":UiText.t("sin RPM")),ix+2,59,MUTED,CARD_W-ix-10,true,false);
                    if(mode==0){cardText(g,UiText.t("+ Expandir proceso"),11,73,GOLD,CARD_W-22,false,true);}
                    if(mode>0){
                        box(g,9,77,CARD_W-18,119,0xffbda37c);box(g,10,78,CARD_W-20,117,BookPalette.PANEL);
                        boolean shown=emiPreview.draw(g,recipes,n,10,78,CARD_W-20,117,graph(mx,my)?(mx-x)/zoom:-1,graph(mx,my)?(my-y)/zoom:-1,renderDelta);
                        if(shown)processHit(x+(int)(10*zoom),y+(int)(78*zoom),Math.max(8,(int)((CARD_W-20)*zoom)),Math.max(8,(int)(117*zoom)),()->openExact(n));
                        if(!shown){cardText(g,UiText.t("Entradas"),13,85,MUTED,105,false,true);cardText(g,UiText.t("Salida"),CARD_W-51,85,GOLD,44,false,true);int idx=0;
                            for(var input:n.method.inputs()){if(idx>=5)break;String mat=inputChoice(n,idx);int xx=13+idx*29;iconContext=UiText.t("Entrada: ")+input.amount()+recipes.unit(mat)+UiText.t(" por operación");drawIcon(g,mat,xx,104);cardText(g,input.amount()+recipes.unit(mat),xx,124,INK,28,true,false);idx++;}
                            if(n.method.inputs().size()>5)cardText(g,"+"+(n.method.inputs().size()-5),158,106,GOLD,20,true,true);
                            cardText(g,"→",174,108,accent,14,false,true);iconContext=UiText.t("Salida por operación");drawIcon(g,n.material,189,104);cardText(g,n.method.probabilistic()?"~"+fmt(n.method.expectedYield()):"x"+n.method.yield(),181,124,GOLD,32,true,false);
                            cardText(g,UiText.t("Vista EMI no disponible"),13,160,MUTED,CARD_W-26,false,true);cardText(g,UiText.t("Consulta la guía o la receta externa"),13,175,MUTED,CARD_W-26,false,false);
                        }
                        box(g,9,201,CARD_W-18,33,0xfff1e3cd);cardText(g,fmt(n.seconds)+" s/op · "+fmt(n.rate*Math.max(1,n.machines))+"/min*",12,205,INK,CARD_W-24,true,false);cardText(g,UiText.t("Ocupación ")+fmt(n.utilization*100)+"%",12,220,MUTED,130,true,false);bar(g,145,222,CARD_W-155,n.utilization,accent);
                        box(g,9,239,CARD_W-18,25,0xffe9d9bd);cardText(g,UiText.t("Abrir receta en EMI  ›"),13,246,GOLD,CARD_W-26,false,true);
                        if(mode==2){cardText(g,UiText.t("Estrés: ")+fmt(n.stress)+" SU*",11,273,INK,CARD_W-22,true,false);cardText(g,UiText.t("Operaciones: ")+n.operations+UiText.t(" · sobra ")+n.surplus,11,286,MUTED,CARD_W-22,true,false);cardText(g,UiText.t("Coproductos: ")+n.method.coproducts().size()+UiText.t(" · útiles: ")+n.method.reusable().size(),11,299,INK,CARD_W-22,true,false);}}
                    // An independent fold control, separate from branch collapse and recipe navigation.
                    box(g,CARD_W-23,19,16,15,0xffe6d5b8);cardText(g,mode==0?"+":"−",CARD_W-19,22,INK,14,false,true);
                }}if(alternativeButton(n)){int ay=cardHeight(n)-19;box(g,9,ay,CARD_W-18,15,0xffe7d4b5);cardText(g,alternativesLabel(n)+"  ›",13,ay+3,GOLD,CARD_W-26,false,true);}
                g.pose().popPose();cardFaded=false;
                if(n.method!=null){processHit(x+(int)((CARD_W-23)*zoom),y+(int)(19*zoom),Math.max(8,(int)(16*zoom)),Math.max(8,(int)(15*zoom)),()->toggleProcess(n));
                    if(mode==0)processHit(x+(int)(9*zoom),y+(int)(70*zoom),Math.max(12,(int)((CARD_W-18)*zoom)),Math.max(8,(int)(17*zoom)),()->toggleProcess(n));
                    else processHit(x+(int)(9*zoom),y+(int)(239*zoom),Math.max(12,(int)((CARD_W-18)*zoom)),Math.max(8,(int)(25*zoom)),()->openExact(n));}
                }else {
                    int contentH=ch-(alternativeButton(n)&&cw>=65?13:0);if(mode>0&&cw>=72&&contentH>=83){renderMedium(g,n,x,y,cw,contentH,accent,active);}
                    else renderOverview(g,n,x,y,cw,Math.max(8,contentH),accent,active,done,root);
                    if(n.method!=null&&cw>=42&&ch>=20){int bx=x+cw-13,by=y+2;box(g,bx,by,11,11,0xffe6d5b8);text(g,mode==0?"+":"−",bx+3,by+1,INK,8);processHit(bx,by,11,11,()->toggleProcess(n));}
                }
            if(alternativeButton(n)&&cw>=65&&ch>=24){int ah=GraphZoom.detail(zoom)?Math.max(10,(int)(15*zoom)):12;int ay=GraphZoom.detail(zoom)?y+(int)((cardHeight(n)-19)*zoom):y+ch-13;
                if(!GraphZoom.detail(zoom)){box(g,x+3,ay,cw-6,ah,0xffe7d4b5);text(g,alternativesLabel(n),x+5,ay+2,GOLD,cw-10);}
                processHit(x+3,ay,cw-6,ah,()->openAlternatives(n));}
            if(hover==n&&(zoom<.33||hasShiftDown()))hoverTip=recipes.name(n.material)+" · "+n.demand+recipes.unit(n.material)+" · "+(n.method==null?UiText.legacy(n.reason):equipmentContext(n))+(collapsed.contains(n.key)?UiText.t(" · Rama plegada"):"")+(n==busiest?UiText.t(" · Mayor ocupación estimada"):"")+(done?UiText.t(" · Completado"):"");
        }g.disableScissor();
    }
    private void openGuide(Node n){if(n==null)return;if(pendingAction!=-1){message=UiText.t("Espera a que termine la operación del libro");return;}if(!readOnly)readFields();minecraft.setScreen(new ProcessGuideScreen(this,recipes,n));}
    private void scaledIcon(GuiGraphics g,String key,int x,int y,int size,String context){
        int ox=iconOriginX,oy=iconOriginY;double old=iconScale;String oldContext=iconContext;
        iconOriginX=x;iconOriginY=y;iconScale=size/16.0;iconContext=context;
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(size/16f,size/16f,1);drawIcon(g,key,0,0);g.pose().popPose();
        iconOriginX=ox;iconOriginY=oy;iconScale=old;iconContext=oldContext;
    }
    private void renderOverview(GuiGraphics g,Node n,int x,int y,int w,int h,int accent,boolean active,boolean done,boolean root){
        var l=OverviewLayout.of(w,h);int size=l.icon();int startX=x+2,startY=y+2;iconNode=n.key;
        int paper=0xfff4e8cc;box(g,x+1,y+1,w-2,Math.min(h-2,size+3),GraphVisual.mix(accent,paper,90));
        List<String> keys=new ArrayList<>(),ctx=new ArrayList<>();keys.add(n.material);ctx.add(UiText.t("Resultado / material: ")+n.demand+recipes.unit(n.material)+(n.method==null?" · "+UiText.legacy(n.reason):" · "+equipmentContext(n)));
        if(n.method!=null){for(String k:recipes.equipment(n.method)){keys.add(k);ctx.add(equipmentContext(n));}for(int i=0;i<n.method.inputs().size();i++){String k=inputChoice(n,i);keys.add(k);ctx.add(UiText.t("Entrada: ")+n.method.inputs().get(i).amount()+recipes.unit(k)+UiText.t(" por operación"));}}
        // Wide enough for a readable name: dedicate the first row to result and name.
        int slots=l.capacity(),first=0,rowStart=0;
        if(l.captions()){
            scaledIcon(g,n.material,startX,startY,size,ctx.getFirst());
            titleText(g,stepNumbers.getOrDefault(n.key,0)+" · "+recipes.name(n.material),startX+size+2,startY+1,active?INK:MUTED,w-size-19);
            first=1;rowStart=1;slots=Math.max(0,(l.rows()-1)*l.columns());
            if(l.footer()){int bottomY=y+h-10;tech(g,n.demand+recipes.unit(n.material)+" · "+(n.method==null?UiText.t("Base"):UiText.machine(n.method.machine())),x+3,bottomY,active?INK:MUTED,w-6);}
        }
        int remain=keys.size()-first;boolean overflow=remain>slots;int show=Math.min(remain,slots);if(overflow&&slots>=2)show--;
        for(int i=0;i<show;i++){int row=i/l.columns()+rowStart,col=i%l.columns();scaledIcon(g,keys.get(first+i),startX+col*l.rowHeight(),startY+row*l.rowHeight(),size,ctx.get(first+i));}
        if(overflow&&slots>=2){int row=show/l.columns()+rowStart,col=show%l.columns();int xx=startX+col*l.rowHeight(),yy=startY+row*l.rowHeight();box(g,xx,yy,size,size,accent);if(size>=8)text(g,"+",xx+1,yy,0xfffdf0d0,size-1);else{box(g,xx+size/2,yy+1,1,Math.max(1,size-2),0xfffdf0d0);box(g,xx+1,yy+size/2,Math.max(1,size-2),1,0xfffdf0d0);}int ax=Math.max(xx,iconClipX),ay=Math.max(yy,iconClipY),bx=Math.min(xx+size,iconClipRight),by=Math.min(yy+size,iconClipBottom);if(bx>ax&&by>ay)hits.add(new Hit(ax,ay,bx-ax,by-ay,()->openGuide(n)));}
        if(done||root)box(g,x+w-3,y+1,2,Math.max(1,h-2),done?GREEN:GOLD);
    }
    private void renderMedium(GuiGraphics g,Node n,int x,int y,int w,int h,int accent,boolean active){
        iconNode=n.key;
        box(g,x+2,y+2,w-4,28,GraphVisual.mix(accent,BookPalette.CARD,90));
        scaledIcon(g,n.material,x+4,y+4,14,recipes.name(n.material));
        titleText(g,stepNumbers.getOrDefault(n.key,0)+" · "+recipes.name(n.material),x+20,y+4,INK,w-36);
        text(g,n.demand+recipes.unit(n.material),x+20,y+15,GOLD,w-24);
        text(g,(UiText.machine(n.method.machine())+(n.method.probabilistic()?" ~":"")),x+4,y+32,INK,w-8);
        int ph=h-56;if(ph>=24){box(g,x+3,y+43,w-6,ph,BookPalette.PANEL);boolean drawn=emiPreview.draw(g,recipes,n,x+3,y+43,w-6,ph,graph(pointerX,pointerY)?pointerX:-1,graph(pointerX,pointerY)?pointerY:-1,renderDelta);
            if(!drawn){int size=Math.min(14,Math.max(8,ph-6));String input=n.method.inputs().isEmpty()?n.material:inputChoice(n,0);scaledIcon(g,input,x+7,y+46,size,UiText.t("Entradas"));text(g,"→",x+w/2-3,y+48,GOLD,12);scaledIcon(g,n.material,x+w-size-7,y+46,size,UiText.t("Salida"));}processHit(x+3,y+43,w-6,ph,()->openExact(n));}
        text(g,n.method.kinetic()?n.rpm+" RPM":UiText.t("Manual"),x+4,y+h-11,MUTED,w-8);
    }
    private static boolean overlap(int[] a,int[] b){return a[0]<b[0]+b[2]&&a[0]+a[2]>b[0]&&a[1]<b[1]+b[3]&&a[1]+a[3]>b[1];}
    private void renderDetails(GuiGraphics g){
        int x=right+6,w=detailWidth-10;Node n=progressiveSheet()&&!guideRevealed.contains(selected)?null:result.nodes().get(selected);text(g,UiText.t("DETALLE · ")+fmt(zoom*100)+"%",x,top+5,GOLD,w);
        int y=top+20-detailOffset;
        iconRegion(right+2,top+17,width-inset,bottom-1,true);g.enableScissor(right+2,top+17,width-inset,bottom-1);
        if(n!=null){
            y=section(g,UiText.t("1 · Resumen"),x,y,w);y=detailItem(g,n.material,recipes.name(n.material),x,y,w,UiText.t("Material seleccionado"));y=line(g,UiText.t("Necesario: ")+n.demand+recipes.unit(n.material),x,y,INK,w);y=act(g,"Guía del proceso",x,y,w,()->openGuide(n));
            List<Planner.Method> methods=recipes.catalog.forItem(n.material).stream().filter(m->!m.probabilistic()).toList();
            if(alternativeButton(n))y=act(g,alternativesLabel(n),x,y,w,()->openAlternatives(n));
            if(n.method==null)y=line(g,UiText.legacy(n.reason),x,y,MUTED,w);
            else{y=section(g,UiText.t("2 · Equipo del proceso"),x,y,w);int yy=y;for(String key:recipes.equipment(n.method)){if(yy>=top+17&&yy+18<bottom){iconContext=equipmentContext(n);drawIcon(g,key,x,yy);iconContext="";text(g,recipes.name(key),x+20,yy+4,INK,w-21);}yy+=20;}y=yy;y=line(g,(UiText.machine(n.method.machine())+(n.method.probabilistic()?" ~":"")),x,y,INK,w);y=section(g,UiText.t("3 · Producción"),x,y,w);if(n.method.probabilistic())y=line(g,UiText.t("Resultado esperado; no garantizado"),x,y,GOLD,w);y=metric(g,UiText.t("Operaciones"),Long.toString(n.operations),x,y,w);y=metric(g,UiText.t("Estaciones"),Long.toString(n.machines),x,y,w);y=metric(g,UiText.t("Tiempo/op"),fmt(n.seconds)+" s*",x,y,w);y=metric(g,UiText.t("Capacidad/est."),fmt(n.rate)+"/min*",x,y,w);y=metric(g,UiText.t("Capacidad total"),fmt(n.rate*Math.max(1,n.machines))+"/min*",x,y,w);y=metric(g,UiText.t("Sobrantes"),Long.toString(n.surplus),x,y,w);y=section(g,UiText.t("4 · Potencia"),x,y,w);y=metric(g,UiText.t("Velocidad"),n.method.kinetic()?n.rpm+" RPM":UiText.t("Sin RPM"),x,y,w);y=metric(g,UiText.t("Estrés estimado"),fmt(n.stress)+" SU*",x,y,w);y=metric(g,UiText.t("Ocupación"),fmt(n.utilization*100)+"%",x,y,w);if(y>=top+17&&y+6<bottom)bar(g,x,y,w,n.utilization,GREEN);y+=11;if(n.method.kinetic()){int cur=n.rpm;y=actions(g,x,y,w,"RPM -16",()->speed(n,cur-16),"RPM +16",()->speed(n,cur+16));y=act(g,UiText.t("Usar RPM general"),x,y,w,()->{project.speeds.remove(n.material);rebuild(false);});int best=n.suggestedRpm;if(best>0)y=act(g,UiText.t("Una máquina: ")+best+" RPM",x,y,w,()->speed(n,best));else y=line(g,UiText.t("Ni a 256 RPM basta una máquina"),x,y,MUTED,w);}

            }
            if(!methods.isEmpty()&&!n.key.startsWith("external|")){
                y=section(g,UiText.t("5 · Métodos de fabricación"),x,y,w);
                y=act(g,UiText.t("Método siguiente (")+methods.size()+")",x,y,w,()->{int idx=n.method==null?-1:methods.indexOf(n.method);Planner.selectMethod(recipes.catalog,project,n.material,methods.get((idx+1)%methods.size()).id());rebuild(false);});
                y=act(g,UiText.t("Método por defecto"),x,y,w,()->{project.methods.remove(n.material);project.external.remove(n.material);rebuild(false);});
                y=act(g,UiText.t("Método anterior"),x,y,w,()->{int idx=n.method==null?0:methods.indexOf(n.method);Planner.selectMethod(recipes.catalog,project,n.material,methods.get(Math.floorMod(idx-1,methods.size())).id());rebuild(false);});
                y=act(g,(project.external.contains(n.material)||n.reason.equals("Material base predeterminado"))?UiText.t("Fabricar"):UiText.t("Tratar como material base"),x,y,w,()->{if(project.external.contains(n.material)||n.reason.equals("Material base predeterminado")){project.external.remove(n.material);project.methods.put(n.material,methods.getFirst().id());}else project.external.add(n.material);rebuild(false);});
            }
            if(n.method!=null){y=section(g,UiText.t("ENTRADAS / ALTERNATIVAS"),x,y+3,w);for(int i=0;i<n.method.inputs().size();i++){Planner.Input in=n.method.inputs().get(i);String k=n.method.id()+"#"+i;String choice=inputChoice(n,i);if(!in.options().contains(choice))choice=in.options().getFirst();String c=choice;
                    if(in.options().size()>1&&!readOnly){if(y>=top+17&&y+18<bottom){iconContext=UiText.t("Entrada por operación · ingrediente alternativo");drawIcon(g,c,x,y);iconContext="";action(g,in.amount()+recipes.unit(c)+" · "+recipes.name(c)+" >",x+19,y+1,w-19,()->{project.alternatives.put(k,in.options().get((in.options().indexOf(c)+1)%in.options().size()));rebuild(false);});}y+=20;}else y=detailItem(g,c,in.amount()+recipes.unit(c)+" · "+recipes.name(c),x,y,w,UiText.t("Entrada por operación"));}
                for(String reusable:n.method.reusable())y=detailItem(g,reusable,UiText.t("No se gasta: ")+recipes.name(reusable),x,y,w,UiText.t("Reutilizable"));
                if(!n.method.coproducts().isEmpty()){y=line(g,UiText.t("COPRODUCTOS GARANTIZADOS"),x,y+3,GOLD,w);for(var co:n.method.coproducts().entrySet())y=detailItem(g,co.getKey(),Planner.timesForDisplay(n.operations,co.getValue())+recipes.unit(co.getKey())+" · "+recipes.name(co.getKey()),x,y,w,UiText.t("Coproducto garantizado"));y=line(g,UiText.t("Crédito externo conservador; flujo bruto"),x,y,MUTED,w);}
                y=line(g,n.method.id(),x,y+3,MUTED,w);for(String part:wrap(n.method.note(),w))y=line(g,part,x,y,MUTED,w);
            }
            y=section(g,UiText.t("6 · Acciones del plano"),x,y,w);
            y=act(g,UiText.t("Cambiar color de conexiones"),x,y,w,()->{int old=project.colors.getOrDefault(n.material,COLORS[0]),i=0;while(i<COLORS.length&&COLORS[i]!=old)i++;project.colors.put(n.material,COLORS[(i+1)%COLORS.length]);});
            y=act(g,UiText.t("Restablecer disposición"),x,y,w,()->{project.positions.clear();viewOffsets.clear();autoLayout=false;vertical=false;compactLayout=false;rebuild(false);fit();});
            if(n.method!=null)y=act(g,project.done.contains(n.material)?UiText.t("Desmarcar etapa"):UiText.t("Marcar completada"),x,y,w,()->{if(!project.done.add(n.material))project.done.remove(n.material);});
            y=act(g,"Ver recetas en EMI",x,y,w,()->{showEmi(n.material);});
        }
        if(progressiveSheet()){detailMax=Math.max(0,y+detailOffset-bottom+4);detailOffset=Math.min(detailOffset,detailMax);g.disableScissor();return;}
        y=section(g,UiText.t("RESUMEN DEL PLANO"),x,y+4,w);y=line(g,UiText.t("Pendientes: ")+result.pending(),x,y,INK,w);y=line(g,UiText.t("Máquinas: ")+result.machines(),x,y,INK,w);y=line(g,UiText.t("Estrés total*: ")+fmt(result.stress())+" SU",x,y,INK,w);
        Node bottleneck=result.nodes().values().stream().filter(v->v.method!=null&&v.machines>0).max(Comparator.comparingDouble(v->v.utilization)).orElse(null);if(bottleneck!=null){y=line(g,UiText.t("Etapa más ocupada: ")+fmt(bottleneck.utilization*100)+"%",x,y,GOLD,w);y=line(g,recipes.name(bottleneck.material),x,y,INK,w);}
        long completed=result.nodes().values().stream().filter(v->v.method!=null&&project.done.contains(v.material)).count();long total=result.nodes().values().stream().filter(v->v.method!=null).count();y=line(g,UiText.t("Procesos: ")+completed+"/"+total,x,y,INK,w);
        y=section(g,UiText.t("MATERIALES EXTERNOS"),x,y+3,w);for(var base:result.bases().entrySet())y=detailItem(g,base.getKey(),base.getValue()+recipes.unit(base.getKey())+" · "+recipes.name(base.getKey()),x,y,w,UiText.t("Total del proyecto"));
        y=line(g,UiText.t("Flujo: verde objetos, azul fluidos, oro objetivo, gris suministro (salvo colores personalizados)."),x,y+3,MUTED,w);
        y=section(g,UiText.t("LIMITACIONES / DIAGNÓSTICO"),x,y+3,w);for(String s:result.warnings())for(String l:wrap(UiText.legacy(s),w))y=line(g,l,x,y,MUTED,w);
        var expected=recipes.catalog.expected.getOrDefault(project.target,List.of());if(!expected.isEmpty()){y=line(g,UiText.t("RENDIMIENTO ESPERADO (NO GARANTIZADO)"),x,y+3,GOLD,w);for(var e:expected.stream().limit(6).toList())for(String part:wrap(UiText.machine(e.machine())+": "+String.format(Locale.ROOT,"%.2f",e.perOperation())+UiText.t("/op · aprox. ")+e.operations(project.amount)+UiText.t(" operaciones"),w))y=line(g,part,x,y,MUTED,w);}
        for(String s:List.of(UiText.t("* Estimación; no simulación de fábrica."),UiText.t("Recetas leídas: ")+recipes.scanned,UiText.t("EMI sintéticas: ")+recipes.syntheticAdded+UiText.t(" · descartadas: ")+recipes.syntheticRejected,UiText.t("No admitidas: ")+recipes.unsupported,UiText.t("Fallos: ")+recipes.skipped,UiText.t("Salidas aleatorias no garantizadas: ")+recipes.stochastic,UiText.t("Estrés de respaldo: ")+recipes.stressFallbacks,UiText.t("Rueda: zoom / listas; arrastra fondo para mover el plano. Las cantidades de conexiones son totales del proyecto."),UiText.t("Arrastra una ficha para recolocarla.")))for(String l:wrap(UiText.legacy(s),w))y=line(g,l,x,y,MUTED,w);
        detailMax=Math.max(0,y+detailOffset-bottom+4);detailOffset=Math.min(detailOffset,detailMax);g.disableScissor();
    }
    private int section(GuiGraphics g,String title,int x,int y,int w){y+=3;if(y>=top+17&&y+13<bottom){BookSkin.heading(g,x,y,w,13);titleText(g,title,x+4,y+3,GOLD,w-8);}return y+17;}
    private int detailItem(GuiGraphics g,String key,String label,int x,int y,int w,String context){List<String> parts=wrap(label,w-21);int h=Math.max(20,parts.size()*12+4);if(y>=top+17&&y+18<bottom){iconContext=context+" · "+label;drawIcon(g,key,x,y);iconContext="";}int yy=y+3;for(String part:parts){if(yy>=top+17&&yy+9<bottom)text(g,part,x+20,yy,INK,w-21);yy+=12;}return y+h;}
    private int metric(GuiGraphics g,String label,String value,int x,int y,int w){int vw=measure(value,true,false);if(vw+measure(label,false,false)+8>w){y=line(g,label,x,y,MUTED,w);if(y>=top+17&&y+9<bottom)tech(g,value,x,y,INK,w);return y+14;}if(y>=top+17&&y+12<bottom){box(g,x,y,w,13,0xfff1e4cf);text(g,label,x+2,y+2,MUTED,w-vw-6);tech(g,value,x+w-vw-2,y+2,INK,vw+1);}return y+15;}
    private int detailMax;
    private String shortenForWrap(String s,int w){int lo=0,hi=s.codePointCount(0,s.length());while(lo<hi){int m=(lo+hi+1)/2;if(measure(s.substring(0,s.offsetByCodePoints(0,m)),false,false)<=w)lo=m;else hi=m-1;}return s.substring(0,s.offsetByCodePoints(0,Math.max(1,lo)));}
    private List<String> wrap(String s,int w){if(s==null||s.isBlank())return List.of();List<String> out=new ArrayList<>();String left=s;while(!left.isEmpty()){String p=shortenForWrap(left,Math.max(12,w));if(p.isEmpty())break;int cut=p.length();if(cut<left.length()&&p.lastIndexOf(' ')>0)cut=p.lastIndexOf(' ');out.add(left.substring(0,cut));left=left.substring(cut).stripLeading();}return out;}
    private int line(GuiGraphics g,String s,int x,int y,int c,int w){for(String part:wrap(s,w)){if(y>=top+17&&y+9<bottom)text(g,part,x,y,c,w);y+=12;}return y;}
    private int act(GuiGraphics g,String s,int x,int y,int w,Runnable r){if(readOnly&&!s.equals("Ver recetas en EMI")&&!s.equals("Guía del proceso"))return y;if(y>=top+17)action(g,s,x,y,w,r);return y+17;}
    private int actions(GuiGraphics g,int x,int y,int w,String a,Runnable ra,String b,Runnable rb){if(readOnly)return y;if(y>=top+17){action(g,a,x,y,(w-2)/2,ra);action(g,b,x+(w+2)/2,y,(w-2)/2,rb);}return y+17;}
    private void speed(Node n,int speed){project.speeds.put(n.material,Math.max(1,Math.min(256,speed)));rebuild(false);}
    private boolean graph(double x,double y){return x>=left+4&&x<right-3&&y>=graphTop()&&y<bottom;}
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(super.mouseClicked(mx,my,button))return true;
        if(button==1&&graph(mx,my)){Node n=nodeAt(visibleNodes(),(int)mx,(int)my);if(n!=null){if(hasShiftDown()&&alternativeButton(n))openAlternatives(n);else openGuide(n);return true;}}
        IconHit ih=iconAt(mx,my);if(button==0&&ih!=null&&(ih.direct()||hasControlDown())){showEmi(ih.key());return true;}
        if(button==0&&hasControlDown()&&graph(mx,my)){for(EdgeHit e:edgeHits)if(e.contains((int)mx,(int)my)){showEmi(e.material());return true;}}
        if(button==0){for(Hit h:List.copyOf(hits))if(h.contains(mx,my)){h.action.run();return true;}}
        if(graph(mx,my)&&(button==0||button==1||button==2)){dragging="";panning=true;
            if(button==0){List<Node> nodes=new ArrayList<>(visibleNodes());Collections.reverse(nodes);for(Node n:nodes){int[] p=layout.get(n.key);if(p==null)continue;int x=gx(p[0]),y=gy(p[1]);if(mx>=x&&mx<x+CARD_W*zoom&&my>=y&&my<y+cardHeight(n)*zoom){selected=n.key;detailOffset=0;dragging=editMode&&!readOnly?n.key:"";panning=false;break;}}}return true;}
        return false;
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){if(!dragging.isEmpty()){int[] p=layout.get(dragging);if(p!=null){int[] q={p[0]+(int)Math.round(dx/zoom),p[1]+(int)Math.round(dy/zoom)};layout.put(dragging,q);if(autoLayout)viewOffsets.put(dragging,q);project.positions.put(dragging,q);}return true;}if(panning){panX+=dx;panY+=dy;return true;}return super.mouseDragged(mx,my,button,dx,dy);}
    @Override public boolean mouseReleased(double mx,double my,int button){panning=false;dragging="";return super.mouseReleased(mx,my,button);}
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){if(!progressiveSheet()&&planSummary!=null&&mx>=inset&&mx<width-inset&&my>=bottom+PlanSummary.GAP&&my<bottom+PlanSummary.GAP+2*PlanSummary.rowHeight(height)){int step=(int)Math.signum(sy);if(my<bottom+PlanSummary.GAP+PlanSummary.rowHeight(height))equipmentOffset=Math.max(0,Math.min(Math.max(0,planSummary.equipment().size()-1),equipmentOffset-step));else materialsOffset=Math.max(0,Math.min(Math.max(0,planSummary.materials().size()-1),materialsOffset-step));return true;}if(indexOpen&&mx>=inset-2&&mx<left&&my>=top&&my<bottom){if(readOnly||sidebar!=0){int count=readOnly?result.bases().size():sidebar==1?visiblePlanIndices().size():visibleSheets().size();int visible=Math.max(1,(bottom-top-21-(readOnly||sidebar==1?0:19))/(readOnly?22:31));sidebarOffset=Math.max(0,Math.min(Math.max(0,count-visible),sidebarOffset-(int)Math.signum(sy)*2));return true;}int visible=Math.max(1,(bottom-top-20)/22);targetOffset=Math.max(0,Math.min(Math.max(0,matches.size()-visible),targetOffset-(int)Math.signum(sy)*3));return true;}if(detailsOpen&&mx>right&&mx<width-inset&&my>=top&&my<bottom){detailOffset=Math.max(0,Math.min(detailMax,detailOffset-(int)Math.signum(sy)*36));return true;}if(graph(mx,my)){double old=zoom;zoom=GraphZoom.wheel(zoom,sy);double x=mx-left-5,y=my-graphTop()-3;panX=GraphZoom.anchor(x,panX,old,zoom);panY=GraphZoom.anchor(y,panY,old,zoom);return true;}return super.mouseScrolled(mx,my,sx,sy);}
}
