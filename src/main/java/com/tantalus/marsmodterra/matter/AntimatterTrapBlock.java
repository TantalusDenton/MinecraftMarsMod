package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
public final class AntimatterTrapBlock extends Block implements EntityBlock {
    public AntimatterTrapBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new AntimatterTrapBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        if(level.isClientSide || type!=AntimatterContent.TRAP_ENTITY.get()) return null;
        return (l,p,s,be)-> { if(l.getGameTime()%20==0) ((AntimatterTrapBlockEntity)be).settle(); };
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(level.isClientSide) return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof AntimatterTrapBlockEntity trap)) return InteractionResult.PASS;
        var held=player.getItemInHand(hand);
        if(held.getItem() instanceof AntimatterCapsuleItem) return InteractionResult.PASS;
        trap.settle();
        if(held.is(Items.REDSTONE)) { trap.charge(10000); if(!player.isCreative()) held.shrink(1); }
        else if(held.is(Items.IRON_INGOT) && trap.particles()==0) {
            trap.prepare(false); if(!player.isCreative()) held.shrink(1);
        } else if(held.is(Items.BLUE_ICE) && trap.particles()==0) {
            trap.prepare(true); if(!player.isCreative()) held.shrink(1);
        } else if(held.isEmpty() && player.isShiftKeyDown()) {
            var capsule=trap.extract(); if(!player.addItem(capsule)) player.drop(capsule,false);
        } else if(held.is(Items.STICK) && player.isShiftKeyDown()) trap.fail();
        player.displayClientMessage(Component.literal(trap.readout()),false);
        return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof AntimatterTrapBlockEntity trap) trap.fail();
        super.onRemove(state,level,pos,next,moving);
    }
}
