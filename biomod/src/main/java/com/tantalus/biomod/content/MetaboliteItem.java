package com.tantalus.biomod.content;

import com.tantalus.biomod.cell.Formula;
import com.tantalus.biomod.cell.Metabolite;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A purified molecule that can be fed to living cells or loaded into the bioreactor. */
public final class MetaboliteItem extends Item {
    public final Metabolite metabolite;
    public final int amount;

    public MetaboliteItem(Metabolite metabolite, int amount) {
        super(new Properties());
        this.metabolite = metabolite;
        this.amount = amount;
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(Formula.pretty(metabolite.formula)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.biomod.feeds", amount).withStyle(ChatFormatting.GRAY));
    }
}
