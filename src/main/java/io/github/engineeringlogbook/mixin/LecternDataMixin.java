package io.github.engineeringlogbook.mixin;

import io.github.engineeringlogbook.EngineeringLogbook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LecternBlockEntity.class)
public abstract class LecternDataMixin extends BlockEntity {
    protected LecternDataMixin(BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    @Shadow public abstract ItemStack getBook();
    @Inject(method="hasBook",at=@At("HEAD"),cancellable=true)
    private void engineeringlogbook$hasBook(CallbackInfoReturnable<Boolean> ci){if(getBook().is(EngineeringLogbook.BOOK.get()))ci.setReturnValue(true);}
    // Vanilla does not synchronize its lectern book to the world renderer. Only the custom book needs it.
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){
        return saveWithoutMetadata(registries);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
