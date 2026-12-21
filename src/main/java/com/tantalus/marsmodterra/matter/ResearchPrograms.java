package com.tantalus.marsmodterra.matter;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;
/** Bounded survival sampling/beam programs. SI creation budgets are separate from material properties. */
public final class ResearchPrograms {
    public static final double JOULES_PER_FE=1e-9; // This producer's declared calibration only.
    public record Feed(String item,int count,long minimumAtoms) {
        public Feed {
            if(item==null || item.isBlank() || count<1 || count>64 || minimumAtoms<0 || minimumAtoms>IsotopeSampleItem.DEFAULT_ATOMS)
                throw new IllegalArgumentException("Invalid production feed");
        }
        public boolean matches(ItemStack s) {
            boolean match=item.startsWith("#")?s.is(TagKey.create(Registries.ITEM,new ResourceLocation(item.substring(1)))):
                s.is(ForgeRegistries.ITEMS.getValue(new ResourceLocation(item)));
            return match && (minimumAtoms==0 || s.getItem() instanceof IsotopeSampleItem && IsotopeSampleItem.atoms(s)>=minimumAtoms);
        }
    }
    public record Program(String id,String label,String inputs,String notes,String output,String route,long amount,
            int fe,int ticks,boolean beam,double minimumCreationJ,long feedBaryons,long productBaryons,List<Feed> feeds) {
        public Program {
            if(id==null || !id.matches("[a-z0-9_]+") || label==null || inputs==null || notes==null || output==null
                || !Set.of("item","muon","quark").contains(route) || amount<1 || amount>IsotopeSampleItem.DEFAULT_ATOMS
                || fe<1 || fe>5000000 || ticks<20 || ticks>1200 || !Double.isFinite(minimumCreationJ) || minimumCreationJ<0
                || minimumCreationJ>fe*JOULES_PER_FE || feedBaryons<productBaryons || productBaryons<0
                || feeds==null || feeds.isEmpty() || feeds.size()>6)
                throw new IllegalArgumentException("Invalid production program "+id);
            feeds=List.copyOf(feeds);
        }
        public boolean direct() { return !route.equals("item"); }
    }
    private static final List<Program> DATA=load();
    private static List<Program> load() {
        try(var in=ResearchPrograms.class.getResourceAsStream("/data/marsmodterra/matter/survival_programs.json")) {
            if(in==null) throw new IllegalStateException("Missing survival programs");
            var list=List.of(new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8),Program[].class));
            if(list.stream().map(Program::id).distinct().count()!=list.size()) throw new IllegalArgumentException("Duplicate program");
            return list;
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static List<Program> all() { return DATA; }
    public static Program get(int index) { return DATA.get(Math.floorMod(index,DATA.size())); }
    public static int index(String id) { for(int i=0;i<DATA.size();i++) if(DATA.get(i).id().equals(id)) return i; return -1; }
    public static void validate() {
        for(var p:DATA) {
            if(p.route().equals("item") && !ForgeRegistries.ITEMS.containsKey(new ResourceLocation(p.output())))
                throw new IllegalStateException("Unregistered production output "+p.output());
            for(var f:p.feeds()) if(!f.item().startsWith("#") && !ForgeRegistries.ITEMS.containsKey(new ResourceLocation(f.item())))
                throw new IllegalStateException("Unregistered production input "+f.item());
            if(p.route().equals("muon")) {
                MuonModel.Kind.valueOf(p.output());
                double minimum=2*p.amount()*MuonModel.MASS_KG*AntimatterPhysics.C*AntimatterPhysics.C;
                if(p.amount()>MuonModel.MAX_MUONS || p.minimumCreationJ()<minimum)
                    throw new IllegalStateException("Invalid muon pair budget");
            }
            if(p.route().equals("quark") && p.amount()>QuarkMatterModel.get(QuarkMatterModel.Kind.valueOf(p.output())).maximumBaryons())
                throw new IllegalStateException("Oversize nuclear sample");
            if(p.id().startsWith("antimatter_")) {
                var s=AntimatterPhysics.Species.valueOf(p.id().substring(11).toUpperCase(Locale.ROOT).replace("SAMPLE","ANTIHYDROGEN"));
                double minimum=2*p.amount()*s.massKg*AntimatterPhysics.C*AntimatterPhysics.C;
                if(p.minimumCreationJ()<minimum || p.fe()*JOULES_PER_FE<minimum) throw new IllegalStateException("Underfunded pair production");
            }
        }
    }
    private ResearchPrograms() {}
}
