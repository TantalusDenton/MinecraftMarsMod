package com.tantalus.marsmodterra.matter;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import java.util.List;
public final class MuonSampleItem extends Item {
    private final MuonModel.Kind referenceKind;
    public MuonSampleItem(MuonModel.Kind kind) { super(new Properties().stacksTo(1)); referenceKind=kind; }
    public MuonState settle(ItemStack stack,ServerLevel level) {
        long now=AntimatterCapsuleItem.clock(level);
        var tag=stack.getOrCreateTag();
        var state=tag.contains("MuonState")?MuonState.load(tag.getCompound("MuonState")):
                new MuonState(referenceKind,1000,now,MuonConfig.MEAN_TICKS.get());
        state.advance(now); tag.put("MuonState",state.save()); return state;
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity entity,int slot,boolean selected) {
        if(level instanceof ServerLevel server) settle(stack,server);
    }
    @Override public boolean onEntityItemUpdate(ItemStack stack,ItemEntity entity) {
        if(entity.level() instanceof ServerLevel server) settle(stack,server);
        return false;
    }
    @Override public Component getName(ItemStack stack) {
        if(stack.hasTag() && stack.getTag().contains("MuonState")) {
            var state=MuonState.load(stack.getTag().getCompound("MuonState"));
            if(state.remaining()==0) return Component.translatable("item.marsmodterra.muon_outcome_record");
        }
        return super.getName(stack);
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if(!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var stack=context.getItemInHand(); var state=settle(stack,level);
        if(level.getBlockEntity(context.getClickedPos()) instanceof MuonChamberBlockEntity chamber
                && chamber.insert(state)) {
            stack.getOrCreateTag().put("MuonState",state.save());
        }
        if(context.getPlayer()!=null) context.getPlayer().displayClientMessage(Component.literal(state.readout()),false);
        return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        var kind=referenceKind;
        if(stack.hasTag() && stack.getTag().contains("MuonState")) {
            var state=MuonState.load(stack.getTag().getCompound("MuonState")); kind=state.kind();
            lines.add(Component.literal(state.readout()));
        }
        var d=MuonModel.get(kind);
        lines.add(Component.literal(d.evidence()+" • "+d.composition()));
        lines.add(Component.literal("Muon rest lifetime 2.1969811 μs (MEAN, not half-life); time-expanded experimental ensemble"));
        lines.add(Component.literal("New cell: "+MuonConfig.MEAN_TICKS.get()+" ticks per free mean life; no permanent muonic water"));
        lines.add(Component.literal("Decay: "+d.decayProducts()));
        lines.add(Component.literal("Capture: "+d.captureProducts()));
    }
}
