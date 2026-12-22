package com.tantalus.biomod.tool;

import com.tantalus.biomod.cell.CellBlock;
import com.tantalus.biomod.cell.CellBlockEntity;
import com.tantalus.biomod.cell.CellKind;
import com.tantalus.biomod.cell.CellReaction;
import com.tantalus.biomod.cell.Formula;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Reads the molecules inside a living cell. */
public final class ProbeItem extends Item {
    public ProbeItem(Properties properties) { super(properties); }

    @Override public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        if (!(level.getBlockState(context.getClickedPos()).getBlock() instanceof CellBlock)) return InteractionResult.PASS;
        if (level.isClientSide || context.getPlayer() == null) return InteractionResult.SUCCESS;
        CellBlockEntity cell = CellBlock.wake(level, context.getClickedPos());
        if (cell == null) return InteractionResult.PASS;
        var player = context.getPlayer();
        player.displayClientMessage(Component.translatable("message.biomod.probe", cell.getBlockState().getBlock().getName(),
                cell.atp(), CellBlockEntity.ATP_MAX).withStyle(ChatFormatting.GOLD), false);
        player.displayClientMessage(Component.literal(cell.readout()), false);
        if (cell.kind() == CellKind.RED_BLOOD_CELL)
            player.displayClientMessage(Component.translatable("message.biomod.saturation", cell.boundOxygen() * 100 / CellBlockEntity.HEME_SITES), false);
        for (CellReaction r : cell.kind().reactions())
            player.displayClientMessage(Component.literal(Formula.pretty(r.equation()) + (r.atp() == 0 ? "" : "  (" + (r.atp() > 0 ? "+" : "") + r.atp() + " ATP)")).withStyle(ChatFormatting.GRAY), false);
        return InteractionResult.CONSUME;
    }
}
