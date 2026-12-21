package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.tantalus.marsmodterra.MarsModTerra;
@GameTestHolder(MarsModTerra.MODID)
@PrefixGameTestTemplate(false)
public final class MatterTests {
    @GameTest(template="empty",batch="mars")
    public static void analyzerSamplesElementariumAndSeparatesOnce(GameTestHelper h) {
        var player=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.getInventory().clearContent();
        var helium=com.ptmaterials.registry.PtContent.entries().stream()
                .filter(e->e.material().name().equals("helium")).findFirst().orElseThrow();
        var source=helium.fluids().get(com.ptmaterials.material.MaterialForm.GAS).bucket().get();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.item.ItemStack(IsotopeContent.ANALYZER.get()));
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new net.minecraft.world.item.ItemStack(source));
        IsotopeContent.ANALYZER.get().use(h.getLevel(),player,net.minecraft.world.InteractionHand.MAIN_HAND);
        int found=-1;
        for(int i=0;i<player.getInventory().getContainerSize();i++)
            if(player.getInventory().getItem(i).is(IsotopeContent.MIXTURE.get())) found=i;
        h.assertTrue(found>=0,"Elementarium gas bucket creates a finite mixture");
        var mixture=player.getInventory().removeItemNoUpdate(found);
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,mixture);
        player.setShiftKeyDown(true);
        IsotopeContent.ANALYZER.get().use(h.getLevel(),player,net.minecraft.world.InteractionHand.MAIN_HAND);
        IsotopeContent.ANALYZER.get().use(h.getLevel(),player,net.minecraft.world.InteractionHand.MAIN_HAND);
        long total=0; int cells=0;
        for(int i=0;i<player.getInventory().getContainerSize();i++) {
            var cell=player.getInventory().getItem(i);
            if(cell.getItem() instanceof IsotopeSampleItem) { cells++; total+=IsotopeSampleItem.atoms(cell); }
        }
        h.assertTrue(cells==2 && total==IsotopeSampleItem.DEFAULT_ATOMS,"Repeated use must not duplicate helium");
        player.setShiftKeyDown(false); player.getInventory().clearContent(); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void isotopeMetadataDecayAndSerialization(GameTestHelper h) {
        IsotopeCatalog.validate();
        h.assertTrue(IsotopeCatalog.all().size()==9,"All required isotopes registered");
        var he=IsotopeCatalog.get("helium_3");
        h.assertTrue(he.protons()==2 && he.neutrons()==1 && he.stable(),"Helium-3 nuclear metadata");
        h.assertTrue(he.remaining(1e10)==1,"Helium-3 cannot decay");
        for(var d:IsotopeCatalog.all()) {
            h.assertTrue(IsotopeContent.ITEMS.get(d.id()).isPresent(),"Registered isotope "+d.id());
            if(!d.stable()) h.assertTrue(Math.abs(d.remaining(d.halfLifeYears())-0.5)<1e-12,
                    "Correct isotope-specific half-life "+d.id());
        }
        h.assertTrue(IsotopeCatalog.get("tritium").daughter().equals("helium_3"),"Tritium product");
        h.assertTrue(IsotopeCatalog.get("uranium_238").daughter().equals("thorium_234"),"U238 first daughter");
        var sample=IsotopeContent.cell("tritium",1000);
        IsotopeSampleItem.update(sample,100);
        IsotopeSampleItem.update(sample,100+(long)(12.32*24000));
        double age=IsotopeSampleItem.age(sample);
        h.assertTrue(Math.abs(IsotopeCatalog.get("tritium").remaining(age)-0.5)<1e-6,"Elapsed server time");
        var restored=net.minecraft.world.item.ItemStack.of(sample.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(IsotopeSampleItem.atoms(restored)==1000 && IsotopeSampleItem.age(restored)==age,
                "Cell quantity/age survives reload");
        IsotopeSampleItem.update(restored,100+(long)(12.32*24000));
        h.assertTrue(IsotopeSampleItem.age(restored)==age,"Repeated read cannot double age");
        long he3=IsotopeSampleItem.atoms(IsotopeContent.cell("helium_3",1370000));
        long he4=IsotopeSampleItem.atoms(IsotopeContent.cell("helium_4",1000000000000L-1370000));
        h.assertTrue(he3+he4==IsotopeSampleItem.DEFAULT_ATOMS,"Helium partition conserves atoms");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void remainingIcePhases(GameTestHelper h) {
        var c=new ChamberBlockEntity(BlockPos.ZERO,MatterContent.CHAMBER.get().defaultBlockState());
        c.insert();
        String[] phases={"ice_ii","ice_iii","ice_ix","ice_v","ice_vi","ice_vii","ice_viii",
                "ice_xi","ice_ic","amorphous_ice","superionic_ice"};
        for(String expected:phases) {
            c.nextPreset();
            h.assertTrue(c.phase().equals(expected),"Preset must produce "+expected+", got "+c.phase());
            h.assertTrue(c.displaySample().is(MatterContent.SAMPLES.get(expected).get()),"Registered sample "+expected);
            var restored=new ChamberBlockEntity(BlockPos.ZERO,c.getBlockState());
            restored.load(c.saveWithoutMetadata());
            h.assertTrue(restored.phase().equals(expected),"Persist preparation/history "+expected);
        }
        h.assertTrue(c.conductivity()==10000,"Mobile-ion conductivity");
        c.conditions(300,3e9);
        h.assertTrue(c.phase().equals("ice_vii") && c.conductivity()==0,"Cooling loses superionic conduction");
        h.assertTrue(WaterPhaseModel.phase(140,300e6).equals("unresolved_water"),"IX requires III history");
        h.assertTrue(WaterPhaseModel.phase(60,101325).equals("ice_ih"),"XI requires ordering protocol");
        c.conditions(2500,150e9);
        h.assertTrue(c.extract().is(MatterContent.SAMPLES.get("water_vapor").get()),"Hot decompression gives vapor");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void phaseAndPersistence(GameTestHelper h) {
        MatterCatalog.validateChemistry();
        h.assertTrue(WaterPhaseModel.phase(220,300e6).equals("ice_ii"),"Ice II");
        h.assertTrue(WaterPhaseModel.phase(250,300e6).equals("ice_iii"),"Ice III");
        h.assertTrue(WaterPhaseModel.phase(220,101325).equals("ice_ih"),"Decompression");
        h.assertTrue(WaterPhaseModel.phase(300,101325).equals("liquid_water"),"Melting");
        h.assertTrue(WaterPhaseModel.phase(240,300e6).equals("unresolved_water"),"Do not invent a boundary");
        var state=MatterContent.CHAMBER.get().defaultBlockState();
        var chamber=new ChamberBlockEntity(BlockPos.ZERO,state);
        chamber.insert(); chamber.conditions(250,300e6);
        var restored=new ChamberBlockEntity(BlockPos.ZERO,state);
        restored.load(chamber.saveWithoutMetadata());
        h.assertTrue(restored.hasSample() && restored.phase().equals("ice_iii"),"Save/reload");
        h.assertTrue(restored.extract().is(MatterContent.SAMPLES.get("ice_ih").get()),"Released charge decompresses");
        h.assertTrue(restored.extract().isEmpty(),"Extraction cannot duplicate");
        boolean rejected=false;
        try { WaterPhaseModel.phase(Double.NaN,300e6); } catch(IllegalArgumentException e) { rejected=true; }
        h.assertTrue(rejected,"Reject invalid SI values");
        rejected=false;
        try { new MatterDefinition("bad","test",java.util.Map.of("hydrogen",2),"solid",
                java.util.Map.of("densityKgM3",-1.0),"unknown","unknown",
                MatterDefinition.Evidence.SPECULATIVE,"test"); } catch(IllegalArgumentException e) { rejected=true; }
        h.assertTrue(rejected,"Validate schema");
        h.succeed();
    }
}
