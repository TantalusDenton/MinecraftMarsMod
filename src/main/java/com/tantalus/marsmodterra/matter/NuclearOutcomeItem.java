package com.tantalus.marsmodterra.matter;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import java.util.List;
public final class NuclearOutcomeItem extends Item {
    public NuclearOutcomeItem() { super(new Properties().stacksTo(1)); }
    public static NuclearOutcome settle(ItemStack stack,ServerLevel level) {
        var t=stack.getOrCreateTag();
        var outcome=NuclearOutcome.load(t.getCompound("NuclearOutcome"));
        outcome.advance(AntimatterCapsuleItem.clock(level)); t.put("NuclearOutcome",outcome.save()); return outcome;
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity entity,int slot,boolean selected) {
        if(level instanceof ServerLevel s && level.getGameTime()%20==0) settle(stack,s);
    }
    @Override public boolean onEntityItemUpdate(ItemStack stack,ItemEntity entity) {
        if(entity.level() instanceof ServerLevel s && s.getGameTime()%20==0) settle(stack,s);
        return false;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,net.minecraft.world.entity.player.Player p,InteractionHand hand) {
        var stack=p.getItemInHand(hand);
        if(level instanceof ServerLevel s) p.displayClientMessage(Component.literal(settle(stack,s).readout()),false);
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        var outcome=NuclearOutcome.load(stack.hasTag()?stack.getTag().getCompound("NuclearOutcome"):new net.minecraft.nbt.CompoundTag());
        lines.add(Component.literal(outcome.readout()));
        lines.add(Component.literal("SPECULATIVE free-nucleon decompression channel; inert outcome record"));
        lines.add(Component.literal("Established free-neutron beta decay: n -> p + e- + electron antineutrino"));
        lines.add(Component.literal("Mean life 878.4 real s = 17568 game ticks; no radiation damage or fuel"));
    }
}
