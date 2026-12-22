package com.tantalus.biomod.cell;

import com.tantalus.biomod.content.MetaboliteItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

/** What a held item delivers to a cell. Gases come from Elementarium buckets. */
public record CellFeed(Metabolite metabolite, int amount) {
    public static final Map<String, CellFeed> ELEMENTS = Map.of(
            "ptmaterials:oxygen_gas_bucket", new CellFeed(Metabolite.OXYGEN, 48));

    public static CellFeed of(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof MetaboliteItem item) return new CellFeed(item.metabolite, item.amount);
        if (stack.is(Items.WATER_BUCKET)) return new CellFeed(Metabolite.WATER, 48);
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? null : ELEMENTS.get(id.toString());
    }
}
