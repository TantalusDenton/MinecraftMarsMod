package com.tantalus.biomod.tool;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class EnzymeItem extends Item {
    public final Enzyme enzyme;

    public EnzymeItem(Enzyme enzyme, Properties properties) {
        super(properties);
        this.enzyme = enzyme;
    }

    @Override public float getDestroySpeed(ItemStack stack, BlockState state) { return state.is(enzyme.substrate) ? enzyme.speed : 1; }

    @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) { return state.is(enzyme.substrate); }

    @Override public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide && state.is(enzyme.substrate)) stack.hurtAndBreak(1, miner, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.biomod." + enzyme.id()).withStyle(ChatFormatting.GRAY));
    }
}
