package com.tantalus.biomod.tool;

import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.cell.CellBlock;
import com.tantalus.biomod.cell.CellBlockEntity;
import com.tantalus.biomod.cell.Metabolite;
import com.tantalus.biomod.content.MetaboliteItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/** Micromanipulation: breaking lifts any Biomod block out intact, right-clicking draws a product out of a cell. */
public final class MicropipetteItem extends Item {
    public MicropipetteItem(Properties properties) { super(properties); }

    private static boolean ours(BlockState state) {
        var id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && id.getNamespace().equals(Biomod.MODID);
    }

    @Override public float getDestroySpeed(ItemStack stack, BlockState state) { return ours(state) ? 3 : 1; }

    @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) { return ours(state); }

    @Override public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide && ours(state)) stack.hurtAndBreak(1, miner, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockState(context.getClickedPos()).getBlock() instanceof CellBlock)) return InteractionResult.PASS;
        if (level.isClientSide || context.getPlayer() == null) return InteractionResult.SUCCESS;
        CellBlockEntity cell = CellBlock.wake(level, context.getClickedPos());
        ItemStack product = cell == null ? ItemStack.EMPTY : draw(cell);
        if (product.isEmpty()) {
            context.getPlayer().displayClientMessage(Component.translatable("message.biomod.nothing_to_draw"), true);
            return InteractionResult.CONSUME;
        }
        context.getItemInHand().hurtAndBreak(1, context.getPlayer(), p -> p.broadcastBreakEvent(context.getHand()));
        if (!context.getPlayer().addItem(product)) context.getPlayer().drop(product, false);
        return InteractionResult.CONSUME;
    }

    /** Takes one item of the most plentiful product, leaving the cell enough glucose and amino acid to live on. */
    public static ItemStack draw(CellBlockEntity cell) {
        MetaboliteItem best = null;
        int most = 0;
        for (Item item : ForgeRegistries.ITEMS) {
            if (!(item instanceof MetaboliteItem m)) continue;
            // Only what this cell makes counts as its product, and CO2 gas would escape.
            if (m.metabolite == Metabolite.CARBON_DIOXIDE
                    || cell.kind().reactions().stream().noneMatch(r -> r.out().containsKey(m.metabolite))) continue;
            int reserve = m.metabolite == Metabolite.GLUCOSE ? 8 : m.metabolite == Metabolite.AMINO_ACID ? 16 : 0;
            int spare = cell.get(m.metabolite) - reserve;
            if (spare >= m.amount && spare > most) { most = spare; best = m; }
        }
        if (best == null) return ItemStack.EMPTY;
        cell.add(best.metabolite, -best.amount);
        return new ItemStack(best);
    }
}
