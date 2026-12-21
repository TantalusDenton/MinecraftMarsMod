package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
public final class MuonChamberBlock extends Block implements EntityBlock {
    public MuonChamberBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new MuonChamberBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        if(level.isClientSide || type!=MuonContent.CHAMBER_ENTITY.get()) return null;
        return (l,p,s,be)->((MuonChamberBlockEntity)be).settle();
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(level.isClientSide) return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof MuonChamberBlockEntity chamber)) return InteractionResult.PASS;
        var held=player.getItemInHand(hand); if(held.getItem() instanceof MuonSampleItem) return InteractionResult.PASS;
        chamber.settle();
        if(held.is(Items.REDSTONE)) { chamber.charge(2000); if(!player.isCreative()) held.shrink(1); }
        else if(held.is(Items.WATER_BUCKET) && chamber.prepare(MuonModel.Kind.MUONIC_WATER,MuonModel.MAX_MUONS)) {
            if(!player.isCreative()) player.setItemInHand(hand,new ItemStack(Items.BUCKET));
        } else if(held.getItem() instanceof IsotopeSampleItem isotope && isotope.definition().id().equals("protium")
                && IsotopeSampleItem.atoms(held)>0
                && chamber.prepare(MuonModel.Kind.MUONIC_ATOM,Math.min(MuonModel.MAX_MUONS,IsotopeSampleItem.atoms(held)))) {
            if(!player.isCreative()) held.shrink(1);
        } else if(held.is(Items.IRON_INGOT) && chamber.prepare(MuonModel.Kind.MUON,0)) {
            if(!player.isCreative()) held.shrink(1);
        } else if(held.isEmpty() && player.isShiftKeyDown()) {
            var sample=chamber.extract(); if(!player.addItem(sample)) player.drop(sample,false);
        }
        player.displayClientMessage(Component.literal(chamber.readout()),false); return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof MuonChamberBlockEntity chamber)
            popResource(level,pos,chamber.extract());
        super.onRemove(state,level,pos,next,moving);
    }
}
