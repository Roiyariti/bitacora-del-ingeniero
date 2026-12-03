package io.github.engineeringlogbook;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
/** Server and client use an explicit belt index. Never treat cosmetic slots as a real book. */
public final class CuriosBridge {
 public static final int NONE=-1,MIN=-1025;
 public static boolean encoded(int slot){return slot<=-2&&slot>=MIN;}
 public static int first(Player player){if(player==null||!ModList.get().isLoaded("curios"))return NONE;return Access.first(player);}
 public static ItemStack stack(Player player,int slot){if(player==null||!encoded(slot)||!ModList.get().isLoaded("curios"))return ItemStack.EMPTY;return Access.stack(player,-slot-2);}
 public static void changed(Player player,int slot,ItemStack stack){if(encoded(slot)&&ModList.get().isLoaded("curios"))Access.changed(player,-slot-2,stack);}
 private static final class Access {
  static int first(Player p){return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).map(h->{var slots=h.getStacksHandler("belt");if(slots.isEmpty())return NONE;var stacks=slots.get().getStacks();for(int i=0;i<Math.min(1024,stacks.getSlots());i++)if(h.isSlotActive("belt",i)&&stacks.getStackInSlot(i).is(EngineeringLogbook.BOOK.get()))return -2-i;return NONE;}).orElse(NONE);}
  static ItemStack stack(Player p,int i){return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).map(h->{var handler=h.getStacksHandler("belt");if(handler.isEmpty()||i<0||i>=handler.get().getStacks().getSlots()||!h.isSlotActive("belt",i))return ItemStack.EMPTY;var s=handler.get().getStacks().getStackInSlot(i);return s.is(EngineeringLogbook.BOOK.get())?s:ItemStack.EMPTY;}).orElse(ItemStack.EMPTY);}
  static void changed(Player p,int i,ItemStack s){top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).ifPresent(h->{if(!stack(p,i).isEmpty())h.setEquippedCurio("belt",i,s.copy());});}
 }
 private CuriosBridge(){}
}
