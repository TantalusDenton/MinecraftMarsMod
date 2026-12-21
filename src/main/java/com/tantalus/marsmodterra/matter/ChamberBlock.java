package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
public final class ChamberBlock extends Block implements EntityBlock {
    public ChamberBlock(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new ChamberBlockEntity(pos,state); }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,
            InteractionHand hand,BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        var chamber=(ChamberBlockEntity)level.getBlockEntity(pos);
        if (chamber==null) return InteractionResult.PASS;
        var held=player.getItemInHand(hand); var item=held.getItem();
        if(item==Items.PAPER && chamber.hasSample()) {
            var record=chamber.displaySample();
            var tag=record.getOrCreateTag(); tag.putBoolean("PhaseReport",true);
            tag.putDouble("RecordedK",chamber.kelvin()); tag.putDouble("RecordedPa",chamber.pascal());
            record.setHoverName(Component.literal(chamber.phase()+" — Phase Measurement Record"));
            if(!player.isCreative()) held.shrink(1);
            if(!player.addItem(record)) player.drop(record,false);
            return InteractionResult.CONSUME;
        }
        if(held.hasTag() && held.getTag().getBoolean("PhaseReport")) {
            player.displayClientMessage(Component.literal("This is a non-material phase record. Analyze it offhand; load ordinary water to repeat the experiment."),false);
            return InteractionResult.CONSUME;
        }
        if (!chamber.hasSample() && item==Items.WATER_BUCKET) {
            chamber.insert();
            if (!player.isCreative()) player.setItemInHand(hand,new ItemStack(Items.BUCKET));
        } else if (!chamber.hasSample() && (item==MatterContent.SAMPLES.get("ice_ih").get()
                || item==MatterContent.SAMPLES.get("liquid_water").get()
                || item==MatterContent.SAMPLES.get("water_vapor").get()
                || item==MatterContent.SAMPLES.get("ice_xi").get()
                || item==MatterContent.SAMPLES.get("ice_ic").get()
                || item==MatterContent.SAMPLES.get("amorphous_ice").get())) {
            chamber.insert(); if (!player.isCreative()) held.shrink(1);
        } else if (chamber.hasSample() && player.isShiftKeyDown() && held.isEmpty()) {
            var sample=chamber.extract(); if (!player.addItem(sample)) player.drop(sample,false);
        } else if (item==Items.REDSTONE || item==Items.SNOWBALL || item==Items.BLAZE_POWDER || item==Items.IRON_INGOT) {
            double k=chamber.kelvin(),p=chamber.pascal();
            if (item==Items.SNOWBALL) k=Math.max(40,k-5);
            if (item==Items.BLAZE_POWDER) k=Math.min(4000,k+5);
            if (item==Items.IRON_INGOT) p=player.isShiftKeyDown()?101325:Math.min(250e9,p+50e6);
            if (item==Items.REDSTONE) chamber.nextPreset(); else chamber.conditions(k,p);
            if (!player.isCreative()) held.shrink(1);
        }
        player.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT,
            "Chamber: %.2f K | %.6f GPa | %s | %.3f kg | ionic σ≈%.0f S/m",chamber.kelvin(),chamber.pascal()/1e9,
            chamber.hasSample()?chamber.phase():"empty",chamber.hasSample()?1.0:0.0,chamber.conductivity())),false);
        if (level instanceof net.minecraft.server.level.ServerLevel server && chamber.hasSample())
            server.sendParticles(ParticleTypes.END_ROD,pos.getX()+0.5,pos.getY()+1.1,pos.getZ()+0.5,2,0.15,0,0.15,0);
        return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof ChamberBlockEntity chamber)
            popResource(level,pos,chamber.extract());
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override public int getAnalogOutputSignal(BlockState state,Level level,BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ChamberBlockEntity c && c.conductivity()>0 ? 15 : 0;
    }
}
