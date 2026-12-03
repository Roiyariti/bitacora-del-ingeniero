package io.github.engineeringlogbook;

import io.github.engineeringlogbook.core.Planner.Project;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

/** The server owns all physical book changes. Every request gets a correlated reply,
 * including refusals; the screen no longer waits for an inventory-slot update. */
public final class BookNetwork {
 public record Command(int request,boolean offhand,int revision,int action,int index,String json,BlockPos lectern,String dimension,int inventorySlot) implements CustomPacketPayload {
  public static final Type<Command> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(EngineeringLogbook.ID,"book_command"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Command> CODEC=new StreamCodec<>(){
   public Command decode(RegistryFriendlyByteBuf b){return new Command(b.readInt(),b.readBoolean(),b.readInt(),b.readVarInt(),b.readVarInt(),b.readUtf(BookData.MAX_PLAN),b.readBoolean()?b.readBlockPos():null,b.readUtf(256),b.readInt());}
   public void encode(RegistryFriendlyByteBuf b,Command c){b.writeInt(c.request);b.writeBoolean(c.offhand);b.writeInt(c.revision);b.writeVarInt(c.action);b.writeVarInt(c.index);b.writeUtf(c.json,BookData.MAX_PLAN);b.writeBoolean(c.lectern!=null);if(c.lectern!=null)b.writeBlockPos(c.lectern);b.writeUtf(c.dimension,256);b.writeInt(c.inventorySlot);}
  };
  @Override public Type<Command> type(){return TYPE;}
 }
 public record Reply(int request,boolean ok,boolean validBook,int revision,int paper,int index,String message,List<String> plans) implements CustomPacketPayload {
  public Reply {plans=List.copyOf(plans);}
  public static final Type<Reply> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(EngineeringLogbook.ID,"book_reply"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Reply> CODEC=new StreamCodec<>(){
   public Reply decode(RegistryFriendlyByteBuf b){int id=b.readInt();boolean ok=b.readBoolean(),valid=b.readBoolean();int rev=b.readInt(),paper=b.readVarInt(),index=b.readVarInt();String msg=b.readUtf(256);int n=b.readVarInt();if(n<0||n>BookData.MAX)throw new IllegalArgumentException("Invalid plan count");List<String> plans=new ArrayList<>();for(int i=0;i<n;i++)plans.add(b.readUtf(BookData.MAX_PLAN));return new Reply(id,ok,valid,rev,paper,index,msg,plans);}
   public void encode(RegistryFriendlyByteBuf b,Reply r){b.writeInt(r.request);b.writeBoolean(r.ok);b.writeBoolean(r.validBook);b.writeInt(r.revision);b.writeVarInt(r.paper);b.writeVarInt(r.index);b.writeUtf(r.message,256);b.writeVarInt(r.plans.size());for(String plan:r.plans)b.writeUtf(plan,BookData.MAX_PLAN);}
  };
  @Override public Type<Reply> type(){return TYPE;}
 }
 public static final int SAVE=0,DELETE=1,LOAD_PAPER=2,SHARE=3,IMPORT=4,SNAPSHOT=5,SHARE_DRAFT=6,IMPORT_ONE=7,EXPORT_GUIDE=8,GUIDE_PROGRESS=9;
 // Installed only on the physical client. No client-only class in the common handler.
 public static java.util.function.Consumer<Reply> clientReply=r->{};
 public static void register(RegisterPayloadHandlersEvent e){var reg=e.registrar("8");reg.playToServer(Command.TYPE,Command.CODEC,BookNetwork::handle);reg.playToClient(Reply.TYPE,Reply.CODEC,(r,ctx)->{ctx.enqueueWork(()->clientReply.accept(r));});}
 private static void handle(Command c,IPayloadContext ctx){ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer p)apply(p,c);});}
 private static void reply(ServerPlayer p,Command c,ItemStack book,boolean ok,int index,String message){
  boolean valid=c.action==GUIDE_PROGRESS?book.is(EngineeringLogbook.SHEET.get()):book.is(EngineeringLogbook.BOOK.get());List<String> plans=new ArrayList<>();
  if(valid)for(Project plan:BookData.plans(book))plans.add(BookData.encode(plan));
  PacketDistributor.sendToPlayer(p,new Reply(c.request,ok,valid,valid?BookData.revision(book):0,valid?BookData.paper(book):0,index,message,plans));
 }
 private static void apply(ServerPlayer p,Command c){
  if((c.inventorySlot < -1&&!CuriosBridge.encoded(c.inventorySlot)) || (c.lectern!=null&&c.inventorySlot!=-1)){reply(p,c,ItemStack.EMPTY,false,-1,"Origen inválido");return;}
  LecternBlockEntity lectern=null;
  ItemStack book;
  if(c.lectern!=null){
   var level=p.serverLevel();BlockPos pos=c.lectern;
   if(!level.dimension().location().toString().equals(c.dimension)||p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>36||!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof LecternBlockEntity be)){reply(p,c,ItemStack.EMPTY,false,-1,"El atril ya no está disponible.");return;}
   lectern=be;book=be.getBook();
   if(c.action!=SNAPSHOT&&(!p.mayBuild()||!level.mayInteract(p,pos))){reply(p,c,book,false,-1,"No puedes editar este atril.");return;}
  }else if(CuriosBridge.encoded(c.inventorySlot)){if(!p.serverLevel().dimension().location().toString().equals(c.dimension)){reply(p,c,ItemStack.EMPTY,false,-1,"Origen inválido");return;}book=CuriosBridge.stack(p,c.inventorySlot);
  }else if(c.inventorySlot>=0){if(c.inventorySlot>=36||!p.serverLevel().dimension().location().toString().equals(c.dimension)){reply(p,c,ItemStack.EMPTY,false,-1,"Ranura de bitácora inválida");return;}book=p.getInventory().getItem(c.inventorySlot);}
  else book=p.getItemInHand(c.offhand?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
  if(c.action==GUIDE_PROGRESS){
   if(c.lectern!=null||!book.is(EngineeringLogbook.SHEET.get())||BookData.revision(book)!=c.revision){reply(p,c,book,false,-1,"La hoja cambió; vuelve a abrirla");return;}
   try{List<Project> contents=BookData.plans(book);if(contents.size()!=1||BookData.damaged(book)!=0)throw new IllegalArgumentException("La hoja no contiene una guía válida");Project old=contents.getFirst(),update=BookData.decode(c.json);
    if(!old.guided||!update.guided||!old.projectId.equals(update.projectId)||!old.guideSignature.equals(update.guideSignature))throw new IllegalArgumentException("La hoja cambió; vuelve a abrirla");
    old.done=new HashSet<>(update.done);BookData.write(book,List.of(old),0);p.getInventory().setChanged();p.containerMenu.broadcastChanges();reply(p,c,book,true,0,"Progreso guardado en la hoja");
   }catch(RuntimeException ex){reply(p,c,book,false,-1,"No se pudo guardar el progreso");}return;
  }
  if(!book.is(EngineeringLogbook.BOOK.get())){reply(p,c,book,false,-1,"Sostén la bitácora original en la mano.");return;}
  if(c.action==SNAPSHOT){reply(p,c,book,true,-1,"Bitácora sincronizada · dañados conservados: "+BookData.damaged(book));return;}
  if(BookData.revision(book)!=c.revision){reply(p,c,book,false,-1,"El libro cambió. Datos sincronizados; repite la operación si corresponde.");return;}
  if(c.action==EXPORT_GUIDE){
   try{Project plan=BookData.decode(c.json);if(!plan.guided||plan.projectId.isBlank())throw new IllegalArgumentException("Guía inválida");plan.done.clear();
    ItemStack blank=ItemStack.EMPTY;for(int i=0;i<36;i++){ItemStack candidate=p.getInventory().getItem(i);if(candidate.is(EngineeringLogbook.SHEET.get())&&BookData.plans(candidate).isEmpty()&&BookData.damaged(candidate)==0){blank=candidate;break;}}
    if(blank.isEmpty())throw new IllegalArgumentException("Necesitas una hoja de bitácora en blanco");
    BookData.write(blank,List.of(plan),0);p.getInventory().setChanged();p.containerMenu.broadcastChanges();reply(p,c,book,true,-1,"Proceso exportado a la hoja");
   }catch(RuntimeException ex){String msg=ex.getMessage();reply(p,c,book,false,-1,msg==null?"No se exportó la guía":msg.substring(0,Math.min(240,msg.length())));}return;
  }
  List<Project> plans=BookData.plans(book);int available=BookData.MAX-BookData.damaged(book);int paper=BookData.paper(book);int index=c.index;String message;
  try{
   switch(c.action){
    case SAVE -> {Project plan=BookData.decode(c.json);if(index==-1&&plans.size()<available){index=plans.size();plans.add(plan);}else if(index>=0&&index<plans.size())plans.set(index,plan);else throw new IllegalArgumentException("Sin espacio o índice inválido");message="Plano guardado";}
    case DELETE -> {if(index<0||index>=plans.size())throw new IllegalArgumentException("Plano inexistente");plans.remove(index);message="Plano eliminado";}
    case LOAD_PAPER -> {int got=takePaper(p,BookData.MAX_PAPER-paper);if(got==0)throw new IllegalArgumentException("No hay papel disponible o el libro está lleno");paper+=got;message="Papel añadido: "+got;}
    case SHARE,SHARE_DRAFT -> {Project plan;if(c.action==SHARE_DRAFT)plan=BookData.decode(c.json);else{if(index<0||index>=plans.size())throw new IllegalArgumentException("Guarda primero el plano");plan=plans.get(index);}ItemStack sheet=new ItemStack(EngineeringLogbook.SHEET.get());BookData.write(sheet,List.of(plan),0);if(paper>0)paper--;else if(takePaper(p,1)!=1)throw new IllegalArgumentException("Necesitas una hoja de papel");if(!p.getInventory().add(sheet))p.drop(sheet,false);message="Hoja creada en tu inventario (o junto a ti)";}
    case IMPORT_ONE -> {if(plans.size()>=available)throw new IllegalArgumentException("La bitácora está llena (20 planos)");if(c.index<0||c.index>=p.getInventory().getContainerSize())throw new IllegalArgumentException("Ranura inválida");ItemStack s=p.getInventory().getItem(c.index);if(!s.is(EngineeringLogbook.SHEET.get()))throw new IllegalArgumentException("La hoja ya no está en esa ranura");List<Project> contents=BookData.plans(s);if(BookData.damaged(s)>0||contents.size()!=1||!BookData.tag(s).getString("plan0").equals(c.json))throw new IllegalArgumentException("La hoja cambió; vuelve a seleccionarla");index=plans.size();plans.add(editable(contents.getFirst()));s.shrink(1);message="Hoja añadida: "+contents.getFirst().name;}
    case IMPORT -> {int imported=0;index=plans.size();for(int i=0;i<p.getInventory().getContainerSize()&&plans.size()<available;i++){ItemStack s=p.getInventory().getItem(i);if(!s.is(EngineeringLogbook.SHEET.get()))continue;List<Project> sheet=BookData.plans(s);if(sheet.size()==1&&BookData.damaged(s)==0){plans.add(editable(sheet.getFirst()));s.shrink(1);imported++;}}if(imported==0)throw new IllegalArgumentException("No hay hojas válidas o espacio disponible");message="Hojas importadas: "+imported;}
    default -> throw new IllegalArgumentException("Operación no admitida");
   }
   BookData.write(book,plans,paper);CuriosBridge.changed(p,c.inventorySlot,book);if(lectern!=null){lectern.setChanged();var state=lectern.getBlockState();p.serverLevel().sendBlockUpdated(c.lectern,state,state,3);}p.getInventory().setChanged();p.containerMenu.broadcastChanges();reply(p,c,book,true,index,message);
  }catch(RuntimeException ex){String msg=ex.getMessage();if(msg==null)msg="Error de operación";reply(p,c,book,false,-1,msg.substring(0,Math.min(240,msg.length())));}
 }
 private static Project editable(Project p){if(p.guided){p.guided=false;p.guideSignature="";p.done.clear();}return p;}
 private static int takePaper(ServerPlayer p,int wanted){int got=0;for(int i=0;i<p.getInventory().getContainerSize()&&got<wanted;i++){ItemStack s=p.getInventory().getItem(i);if(s.is(Items.PAPER)){int n=Math.min(s.getCount(),wanted-got);s.shrink(n);got+=n;}}return got;}
 private BookNetwork(){}
}
