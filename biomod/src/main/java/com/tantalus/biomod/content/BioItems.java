package com.tantalus.biomod.content;

import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.cell.Metabolite;
import com.tantalus.biomod.tool.Enzyme;
import com.tantalus.biomod.tool.EnzymeItem;
import com.tantalus.biomod.tool.MicropipetteItem;
import com.tantalus.biomod.tool.ProbeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

public final class BioItems {
    private BioItems() {}

    public static final TagKey<Item> CALCIUM_SOURCES = TagKey.create(Registries.ITEM, Biomod.id("calcium_sources"));

    public static final RegistryObject<Item> MICROPIPETTE = item("micropipette", () -> new MicropipetteItem(new Item.Properties().durability(256)));
    public static final RegistryObject<Item> METABOLIC_PROBE = item("metabolic_probe", () -> new ProbeItem(new Item.Properties().stacksTo(1)));
    public static final Map<Enzyme, RegistryObject<Item>> ENZYMES = new EnumMap<>(Enzyme.class);

    static {
        for (Enzyme e : Enzyme.values()) ENZYMES.put(e, item(e.id(), () -> new EnzymeItem(e, new Item.Properties().durability(e.uses))));
        metabolite("glucose", Metabolite.GLUCOSE, 8);
        metabolite("starch", Metabolite.GLYCOGEN, 8);
        metabolite("pyruvate", Metabolite.PYRUVATE, 8);
        metabolite("lactate", Metabolite.LACTATE, 8);
        metabolite("ethanol", Metabolite.ETHANOL, 8);
        metabolite("protein", Metabolite.PROTEIN, 8);
        metabolite("amino_acid", Metabolite.AMINO_ACID, 8);
        metabolite("triglyceride", Metabolite.TRIGLYCERIDE, 4);
        metabolite("fatty_acid", Metabolite.FATTY_ACID, 4);
        metabolite("glycerol", Metabolite.GLYCEROL, 8);
        metabolite("salt", Metabolite.SALT, 32);
        metabolite("ammonia", Metabolite.AMMONIA, 8);
        metabolite("carbon_dioxide", Metabolite.CARBON_DIOXIDE, 48);
        metabolite("hydrochloric_acid", Metabolite.HYDROCHLORIC_ACID, 8);
        // Urea is a real nitrogen fertiliser, so it also works as bone meal.
        item("urea", () -> new BoneMealItem(new Item.Properties()));
        for (String plain : new String[]{"phosphate", "phospholipid", "nucleotide", "cellulose", "protoporphyrin", "heme", "hemoglobin"})
            item(plain, () -> new Item(new Item.Properties()));
    }

    public static final RegistryObject<Item> GROWTH_FACTOR = item("growth_factor", () -> new Item(new Item.Properties()));

    private static RegistryObject<Item> item(String name, Supplier<Item> factory) { return Biomod.ITEMS.register(name, factory); }

    private static void metabolite(String name, Metabolite m, int amount) { item(name, () -> new MetaboliteItem(m, amount)); }

    public static RegistryObject<Item> enzyme(Enzyme e) { return ENZYMES.get(e); }

    /** Forces class loading so that every item registers. */
    public static void init() {}
}
