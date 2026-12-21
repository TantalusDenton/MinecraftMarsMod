package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import com.ptmaterials.registry.PtContent;
import com.ptmaterials.material.MaterialForm;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraftforge.registries.RegistryObject;
import java.util.*;
public final class IsotopeContent {
    public static final Map<String,RegistryObject<Item>> ITEMS=new LinkedHashMap<>();
    static {
        for(var d:IsotopeCatalog.all())
            ITEMS.put(d.id(),MarsModTerra.ITEMS.register(d.id()+"_sample",()->new IsotopeSampleItem(d)));
    }
    public static final RegistryObject<Item> MIXTURE=MarsModTerra.ITEMS.register("helium_mixture_sample",
        ()->new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ANALYZER=MarsModTerra.ITEMS.register("isotope_analyzer",()->new Item(new Item.Properties().stacksTo(1)) {
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
            var tool=player.getItemInHand(hand);
            if(level.isClientSide) return InteractionResultHolder.success(tool);
            var source=player.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
            if(source.hasTag() && source.getTag().getBoolean("PhaseReport")) {
                player.displayClientMessage(Component.literal(source.getHoverName().getString()+" | "+
                    source.getTag().getDouble("RecordedK")+" K | "+source.getTag().getDouble("RecordedPa")+" Pa | non-material record"),false);
            } else if(source.getItem() instanceof IsotopeSampleItem sample) {
                IsotopeSampleItem.update(source,level.getServer().overworld().getGameTime());
                player.displayClientMessage(sample.analysis(source),false);
            } else if(source.is(MIXTURE.get()) && player.isShiftKeyDown()) {
                // The entire finite charge is partitioned, never copied into two full-size samples.
                source.shrink(1);
                give(player,cell("helium_3",1_370_000));
                give(player,cell("helium_4",IsotopeSampleItem.DEFAULT_ATOMS-1_370_000));
            } else if(isHeliumBucket(source)) {
                source.shrink(1); give(player,new ItemStack(net.minecraft.world.item.Items.BUCKET));
                give(player,new ItemStack(MIXTURE.get()));
                player.displayClientMessage(Component.literal("Sampled 10^12 helium atoms; bulk excess vented. Shift-use to separate modeled atmospheric composition."),false);
            } else player.displayClientMessage(Component.literal("Offhand: isotope cell to analyze; Elementarium helium gas bucket to sample; shift-use helium mixture to separate."),false);
            return InteractionResultHolder.success(tool);
        }
    });
    public static ItemStack cell(String id,long atoms) {
        if(atoms<0 || atoms>IsotopeSampleItem.DEFAULT_ATOMS) throw new IllegalArgumentException("Invalid cell amount");
        var stack=new ItemStack(ITEMS.get(id).get()); stack.getOrCreateTag().putLong("Atoms",atoms); return stack;
    }
    private static boolean isHeliumBucket(ItemStack stack) {
        for(var entry:PtContent.entries()) if(entry.material().name().equals("helium")) {
            var gas=entry.fluids().get(MaterialForm.GAS);
            return gas!=null && stack.is(gas.bucket().get());
        }
        return false;
    }
    private static void give(Player player,ItemStack stack) { if(!player.addItem(stack)) player.drop(stack,false); }
    public static void init() {}
    private IsotopeContent() {}
}
