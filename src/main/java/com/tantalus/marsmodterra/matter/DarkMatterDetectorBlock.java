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
public final class DarkMatterDetectorBlock extends Block implements EntityBlock {
    public DarkMatterDetectorBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new DarkMatterDetectorBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        if(level.isClientSide || type!=DarkMatterContent.DETECTOR_ENTITY.get()) return null;
        return (l,p,s,be)-> { if(Math.floorMod(l.getGameTime()+p.asLong(),20)==0) ((DarkMatterDetectorBlockEntity)be).sample(); };
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(level.isClientSide) return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof DarkMatterDetectorBlockEntity detector)) return InteractionResult.PASS;
        var held=player.getItemInHand(hand);
        if(held.is(DarkMatterContent.CALIBRATION_CARD.get())) return InteractionResult.PASS;
        if(held.is(Items.REDSTONE)) { detector.charge(2000); if(!player.isCreative()) held.shrink(1); }
        if(held.isEmpty() && player.isShiftKeyDown()) detector.toggle();
        detector.sample(); player.displayClientMessage(Component.literal(detector.readout()),false);
        return InteractionResult.CONSUME;
    }
    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override public int getAnalogOutputSignal(BlockState state,Level level,BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DarkMatterDetectorBlockEntity detector?detector.signal():0;
    }
}
