package io.github.engineeringlogbook;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Uses the actual vanilla lectern inventory; no duplicate book or separate world file. */
@EventBusSubscriber(modid=EngineeringLogbook.ID,bus=EventBusSubscriber.Bus.GAME)
public final class LecternInteraction {
    public static java.util.function.Consumer<BlockPos> openClient=pos->{};
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock e){
        var level=e.getLevel();var pos=e.getPos();var player=e.getEntity();var state=level.getBlockState(pos);
        if(!(state.getBlock() instanceof LecternBlock)||!(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern))return;
        ItemStack held=e.getItemStack();
        if(!state.getValue(LecternBlock.HAS_BOOK)&&held.is(EngineeringLogbook.BOOK.get())){
            if(!player.mayBuild()||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,e.getFace(),held))return;
            if(LecternBlock.tryPlaceBook(player,level,pos,state,held)){
                if(!level.isClientSide)level.sendBlockUpdated(pos,state,level.getBlockState(pos),3);
                e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));e.setCanceled(true);
            }return;
        }
        if(!state.getValue(LecternBlock.HAS_BOOK)||!lectern.getBook().is(EngineeringLogbook.BOOK.get()))return;
        if(e.getHand()!=InteractionHand.MAIN_HAND)return;
        if(player.isShiftKeyDown()){
            if(!player.mayBuild()||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,e.getFace(),held))return;
            if(!level.isClientSide){
                ItemStack book=lectern.getBook();lectern.setBook(ItemStack.EMPTY);LecternBlock.resetBookState(player,level,pos,state,false);
                if(!player.getInventory().add(book))player.drop(book,false);
                level.sendBlockUpdated(pos,state,level.getBlockState(pos),3);
            }
        }else if(level.isClientSide)openClient.accept(pos.immutable());
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));e.setCanceled(true);
    }
    private LecternInteraction(){}
}
