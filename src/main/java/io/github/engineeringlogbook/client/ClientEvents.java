package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;
import io.github.engineeringlogbook.EngineeringLogbook;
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
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional e){e.register(BookModels.FRONT);e.register(BookModels.OPEN);e.register(BookModels.LECTERN);}
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(OPEN);EngineeringLogbook.openClient=ClientEvents::open;io.github.engineeringlogbook.LecternInteraction.openClient=pos->{Minecraft mc=Minecraft.getInstance();if(mc.level!=null&&mc.player!=null)mc.setScreen(new LogbookScreen(mc.screen,pos));};io.github.engineeringlogbook.BookNetwork.clientReply=r->{if(Minecraft.getInstance().screen instanceof LogbookScreen screen)screen.receive(r);};}
    static void open(InteractionHand hand){Minecraft mc=Minecraft.getInstance();if(mc.level!=null && mc.player!=null)mc.setScreen(new LogbookScreen(mc.screen,hand));}
    @EventBusSubscriber(modid=EngineeringLogbook.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.GAME)
    public static final class Ticks {
        private static int bookSlot(Minecraft mc){if(mc.player==null)return -1;for(int i=0;i<36;i++)if(mc.player.getInventory().getItem(i).is(EngineeringLogbook.BOOK.get()))return i;return -1;}
        @SubscribeEvent public static void inventory(ScreenEvent.Init.Post e){Minecraft mc=Minecraft.getInstance();if(!(e.getScreen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen screen)||mc.player==null)return;
            if(bookSlot(mc)<0&&!mc.player.getOffhandItem().is(EngineeringLogbook.BOOK.get()))return;
            e.addListener(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal(UiText.t("Bitácora")),b->{int slot=bookSlot(mc);if(slot>=0)mc.setScreen(new LogbookScreen(screen,slot));else if(mc.player!=null&&mc.player.getOffhandItem().is(EngineeringLogbook.BOOK.get()))open(InteractionHand.OFF_HAND);}).bounds(Math.max(2,(screen.width-176)/2),Math.max(2,(screen.height-166)/2-21),76,18).build());
        }
        @SubscribeEvent public static void tick(ClientTickEvent.Post e){EmiReturn.tick(Minecraft.getInstance());while(OPEN.consumeClick()){Minecraft mc=Minecraft.getInstance();if(mc.screen==null&&mc.player!=null&&(mc.player.getMainHandItem().is(EngineeringLogbook.BOOK.get())||mc.player.getOffhandItem().is(EngineeringLogbook.BOOK.get())))open(mc.player.getMainHandItem().is(EngineeringLogbook.BOOK.get())?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND);}}
    }
}
