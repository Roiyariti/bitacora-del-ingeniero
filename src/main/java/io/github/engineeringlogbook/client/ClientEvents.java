package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.EngineeringLogbook;
import io.github.engineeringlogbook.CuriosBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid=EngineeringLogbook.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class ClientEvents {
    static final KeyMapping OPEN=new KeyMapping("key.engineeringlogbook.open",GLFW.GLFW_KEY_J,"key.categories.engineeringlogbook");
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST) public static void layers(EntityRenderersEvent.AddLayers e){if(ModList.get().isLoaded("curios"))for(var skin:e.getSkins()){if(e.getSkin(skin) instanceof PlayerRenderer renderer)renderer.addLayer(new CuriosBookRenderer(renderer));}}
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional e){e.register(BookModels.CLOSED);e.register(BookModels.FRONT);e.register(BookModels.OPEN);e.register(BookModels.LECTERN);e.register(BookModels.BELT);}
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(OPEN);EngineeringLogbook.openClient=ClientEvents::open;io.github.engineeringlogbook.LecternInteraction.openClient=pos->{Minecraft mc=Minecraft.getInstance();if(mc.level!=null&&mc.player!=null)mc.setScreen(new LogbookScreen(mc.screen,pos));};io.github.engineeringlogbook.BookNetwork.clientReply=r->{if(Minecraft.getInstance().screen instanceof LogbookScreen screen)screen.receive(r);else if(Minecraft.getInstance().screen instanceof GuidedPlanScreen guide)guide.receive(r);};}
    static void open(InteractionHand hand){Minecraft mc=Minecraft.getInstance();if(mc.level!=null && mc.player!=null)mc.setScreen(new LogbookScreen(mc.screen,hand));}
    @EventBusSubscriber(modid=EngineeringLogbook.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.GAME)
    public static final class Ticks {
        private static int bookSlot(Minecraft mc){if(mc.player==null)return -1;for(int i=0;i<36;i++)if(mc.player.getInventory().getItem(i).is(EngineeringLogbook.BOOK.get()))return i;return -1;}
        private static boolean hasBook(Minecraft mc){return mc.player!=null&&(CuriosBridge.first(mc.player)!=-1||bookSlot(mc)>=0||mc.player.getOffhandItem().is(EngineeringLogbook.BOOK.get()));}
        private static void openActive(Minecraft mc){if(mc.player==null||mc.level==null)return;int curio=CuriosBridge.first(mc.player);if(curio!=-1){mc.setScreen(new LogbookScreen(mc.screen,curio));return;}if(mc.player.getMainHandItem().is(EngineeringLogbook.BOOK.get())){open(InteractionHand.MAIN_HAND);return;}int slot=bookSlot(mc);if(slot>=0){mc.setScreen(new LogbookScreen(mc.screen,slot));return;}if(mc.player.getOffhandItem().is(EngineeringLogbook.BOOK.get()))open(InteractionHand.OFF_HAND);}
        @SubscribeEvent public static void inventory(ScreenEvent.Init.Post e){Minecraft mc=Minecraft.getInstance();if(!(e.getScreen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen screen)||!hasBook(mc))return;
            e.addListener(new BookIconButton(Math.max(2,(screen.width-176)/2),Math.max(2,(screen.height-166)/2-23),()->openActive(mc)));}
        @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){RecipeCatalog.invalidate();}
        @SubscribeEvent public static void tick(ClientTickEvent.Post e){Minecraft mc=Minecraft.getInstance();EmiReturn.tick(mc);while(OPEN.consumeClick())if(mc.screen==null)openActive(mc);}
    }
    private static final class BookIconButton extends Button {
        BookIconButton(int x,int y,Runnable action){super(x,y,22,22,UiText.component("Bitácora"),b->action.run(),DEFAULT_NARRATION);setTooltip(Tooltip.create(UiText.component("Abrir bitácora (J)")));}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.tool(g,getX(),getY(),getWidth(),getHeight(),isHoveredOrFocused(),false,false);g.renderItem(new ItemStack(EngineeringLogbook.BOOK.get()),getX()+3,getY()+3);}
    }
}
