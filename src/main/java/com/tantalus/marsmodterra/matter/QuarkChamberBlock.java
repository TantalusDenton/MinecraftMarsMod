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
public final class QuarkChamberBlock extends Block implements EntityBlock {
    public QuarkChamberBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new QuarkChamberBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        if(level.isClientSide || type!=QuarkMatterContent.CHAMBER_ENTITY.get()) return null;
        return (l,p,s,be)-> { if(l.getGameTime()%5==0) ((QuarkChamberBlockEntity)be).settle(); };
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(level.isClientSide) return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof QuarkChamberBlockEntity chamber)) return InteractionResult.PASS;
        var held=player.getItemInHand(hand);
        if(held.getItem() instanceof QuarkSampleItem) return InteractionResult.PASS;
        chamber.settle();
        if(held.is(Items.REDSTONE)) { chamber.charge(20000); if(!player.isCreative()) held.shrink(1); }
        else if(held.is(Items.IRON_INGOT) && chamber.baryons()==0) {
            chamber.prepare(QuarkMatterModel.Kind.STRANGELET); if(!player.isCreative()) held.shrink(1);
        } else if(held.is(Items.BLAZE_POWDER) && chamber.baryons()==0) {
            chamber.prepare(QuarkMatterModel.Kind.QUARK_GLUON_PLASMA); if(!player.isCreative()) held.shrink(1);
        } else if(held.is(Items.SNOWBALL)) {
            chamber.conditions(293.15,101325,0,false); if(!player.isCreative()) held.shrink(1);
        } else if(held.isEmpty() && player.isShiftKeyDown()) {
            var sample=chamber.extract(); if(!player.addItem(sample)) player.drop(sample,false);
        }
        player.displayClientMessage(Component.literal(chamber.readout()),false); return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof QuarkChamberBlockEntity chamber) {
            chamber.relax(); popResource(level,pos,chamber.extract());
        }
        super.onRemove(state,level,pos,next,moving);
    }
}
