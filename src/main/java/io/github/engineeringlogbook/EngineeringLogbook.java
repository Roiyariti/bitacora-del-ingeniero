package io.github.engineeringlogbook;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(EngineeringLogbook.ID)
public final class EngineeringLogbook {
    public static final String ID="engineeringlogbook";
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    public static final DeferredItem<Item> BOOK=ITEMS.register("engineers_logbook",()->new Book(new Item.Properties().stacksTo(1),false));
    public static final DeferredItem<Item> SHEET=ITEMS.register("logbook_sheet",()->new Book(new Item.Properties().stacksTo(1),true));
    public static java.util.function.Consumer<InteractionHand> openClient=hand->{};
    public EngineeringLogbook(IEventBus bus){ITEMS.register(bus);bus.addListener(this::creative);bus.addListener(BookNetwork::register);}
    private void creative(BuildCreativeModeTabContentsEvent e){if(e.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)){e.accept(BOOK.get());e.accept(SHEET.get());}}
    private static final class Book extends Item {
        private final boolean sheet;
        Book(Properties p,boolean sheet){super(p);this.sheet=sheet;}
        @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,List<Component> lines,TooltipFlag flag){
            super.appendHoverText(stack,context,lines,flag);
            var plans=BookData.plans(stack);
            if(sheet){if(plans.size()!=1){lines.add(UiText.component("Hoja en blanco: comparte un plano desde una bitácora."));return;}
                var plan=plans.getFirst();lines.add(Component.literal(plan.name));lines.add(Component.literal(plan.amount+" × "+plan.target+" / "+plan.minutes+" min"));lines.add(UiText.component(plan.guided?"Clic derecho: continuar ruta de fabricación":"Clic derecho: consultar plano"));lines.add(UiText.component("En una bitácora: Añadir hojas para importar"));
            }else{lines.add(Component.literal(UiText.t("Planos: ")+plans.size()+UiText.t("/20 · Papel: ")+BookData.paper(stack)+"/64"));if(BookData.damaged(stack)>0)lines.add(Component.literal(UiText.t("Planos dañados conservados: ")+BookData.damaged(stack)));lines.add(UiText.component("Clic derecho: abrir biblioteca y planificador"));lines.add(UiText.component("Atril: colocar / consultar · Agacharse + clic derecho: recoger"));}
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            if(level.isClientSide)openClient.accept(hand);return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
        }
    }
}
