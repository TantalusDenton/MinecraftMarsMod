package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
public final class ResearchBlock extends Block implements EntityBlock {
    public ResearchBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new ResearchBlockEntity(p,s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t) {
        return l.isClientSide || t!=ResearchContent.ENTITY.get()?null:(level,pos,state,be)->((ResearchBlockEntity)be).tick();
    }
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit) {
        if(l.isClientSide) return InteractionResult.SUCCESS;
        if(!(l.getBlockEntity(p) instanceof ResearchBlockEntity be)) return InteractionResult.PASS;
        var held=player.getItemInHand(hand);
        if(held.is(Items.REDSTONE) || held.is(Items.REDSTONE_BLOCK)) {
            be.charge(held.is(Items.REDSTONE_BLOCK)?180000:20000);
            if(!player.isCreative()) held.shrink(1);
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(be.status()),false);
        } else if(player instanceof ServerPlayer server) NetworkHooks.openScreen(server,be,p);
        return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving) {
        if(!s.is(next.getBlock()) && !l.isClientSide && l.getBlockEntity(p) instanceof ResearchBlockEntity be) {
            be.settleOutput(); be.abort();
            for(int slot=0;slot<9;slot++) popResource(l,p,be.inventory().extractItem(slot,64,false));
        }
        super.onRemove(s,l,p,next,moving);
    }
}
