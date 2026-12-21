package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.gametest.framework.*;
import net.minecraftforge.gametest.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
@GameTestHolder(MarsModTerra.MODID)
@PrefixGameTestTemplate(false)
public final class SurvivalResearchTests {
    private static ResearchBlockEntity create(GameTestHelper h,int x) {
        var pos=h.absolutePos(new BlockPos(x,2,0));
        h.getLevel().setBlockAndUpdate(pos,ResearchContent.FABRICATOR.get().defaultBlockState());
        return (ResearchBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    private static void feed(ResearchBlockEntity be,String id) {
        be.select(ResearchPrograms.index(id));
        var p=be.program();
        if(p.beam()) be.inventory().insertItem(6,new ItemStack(ResearchContent.CORE.get()),false);
        for(var f:p.feeds()) {
            var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(f.item().startsWith("#")?"minecraft:coal":f.item()));
            int remaining=f.count();
            while(remaining>0) {
                var stack=item instanceof IsotopeSampleItem iso?IsotopeContent.cell(iso.definition().id(),Math.max(f.minimumAtoms(),10000)):new ItemStack(item,Math.min(remaining,item.getMaxStackSize(new ItemStack(item))));
                int supplied=stack.getCount();
                for(int slot=0;slot<6 && !stack.isEmpty();slot++) stack=be.inventory().insertItem(slot,stack,false);
                if(!stack.isEmpty()) throw new IllegalStateException("Test feed did not fit");
                remaining-=supplied;
            }
        }
        be.charge(p.fe()); be.seal(true);
    }
    private static void finish(ResearchBlockEntity be) { for(int tick=0;tick<be.program().ticks()+1;tick++) be.tick(); }
    @GameTest(template="empty",batch="mars")
    public static void programsCoverAllSurvivalFamilies(GameTestHelper h) {
        ResearchPrograms.validate();
        var ids=ResearchPrograms.all().stream().filter(p->p.route().equals("item")).map(ResearchPrograms.Program::output).collect(java.util.stream.Collectors.toSet());
        for(var d:IsotopeCatalog.all()) h.assertTrue(ids.contains("marsmodterra:"+d.id()+"_sample"),"Survival isotope source "+d.id());
        for(var species:AntimatterPhysics.Species.values()) h.assertTrue(ids.contains("marsmodterra:"+species.name().toLowerCase(java.util.Locale.ROOT)+"_capsule"),"Antiparticle capsule source");
        for(var item:QuantumContent.REFERENCES.values())
            h.assertTrue(ids.contains(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.get()).toString()),"Quantum reference source");
        h.assertTrue(ids.contains("marsmodterra:antimatter_sample") && ids.contains("marsmodterra:nuclear_matter_reference") && ids.contains("marsmodterra:dark_matter_calibration_card"),"Former creative-only controls have sources");
        h.assertTrue(ResearchPrograms.all().size()==24,"Complete catalog");
        for(var p:ResearchPrograms.all()) h.assertTrue(p.fe()*ResearchPrograms.JOULES_PER_FE>=p.minimumCreationJ() && p.feedBaryons()>=p.productBaryons(),"Funded finite program "+p.id());
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void stableProgramsConsumeFeedAndPower(GameTestHelper h) {
        for(var p:ResearchPrograms.all()) if(p.route().equals("item")) {
            var be=create(h,0); feed(be,p.id());
            h.assertTrue(be.start(),"Available survival program starts "+p.id());
            h.assertTrue(be.energy()==0 && !be.select(0),"FE prepaid and selection locked");
            for(int slot=0;slot<6;slot++) h.assertTrue(be.inventory().getStackInSlot(slot).isEmpty(),"Feed consumed once");
            finish(be); h.assertTrue(be.completed()==1 && !be.running(),"Program finishes once "+p.id());
            var result=be.inventory().extractItem(7,1,false);
            h.assertTrue(!result.isEmpty() && result.getTag().getInt("ProductionFE")==p.fe(),"Production receipt "+p.id());
            if(result.getItem() instanceof IsotopeSampleItem) h.assertTrue(IsotopeSampleItem.atoms(result)==p.amount(),"Finite atom count "+p.id());
            if(result.getItem() instanceof AntimatterCapsuleItem anti) {
                h.assertTrue(anti.particles(result)==p.amount(),"Finite antiparticle charge");
                h.assertTrue(result.getTag().getDouble("ProductionInputJ")>=2*p.amount()*anti.species().massKg*AntimatterPhysics.C*AntimatterPhysics.C,"Both pair masses funded");
            }
            if(p.id().equals("protium") || p.id().equals("deuterium"))
                h.assertTrue(be.inventory().getStackInSlot(8).is(Items.BUCKET),"Consumed water returns empty bucket");
            be.tick(); h.assertTrue(be.completed()==1 && be.inventory().extractItem(7,1,false).isEmpty(),"No replay or duplicated output");
            h.getLevel().setBlockAndUpdate(be.getBlockPos(),Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void directBeamsWaitForPreparedReceivers(GameTestHelper h) {
        for(var p:ResearchPrograms.all()) if(p.direct()) {
            var be=create(h,0); feed(be,p.id()); h.assertTrue(be.start(),"Beam program starts");
            finish(be); h.assertTrue(be.running() && be.completed()==0 && be.inventory().getStackInSlot(7).isEmpty(),"No unstable product without receiver");
            var nbt=be.saveWithoutMetadata(); be.load(nbt);
            var pos=be.getBlockPos().east();
            if(p.route().equals("muon")) {
                h.getLevel().setBlockAndUpdate(pos,MuonContent.CHAMBER.get().defaultBlockState());
                var receiver=(MuonChamberBlockEntity)h.getLevel().getBlockEntity(pos); receiver.charge(2000);
                be.tick(); h.assertTrue(receiver.state()!=null && receiver.state().initial()==p.amount(),"Live muons delivered at current server time");
                h.assertTrue(receiver.state().kind()==MuonModel.Kind.valueOf(p.output()),"Correct beam charge");
            } else {
                h.getLevel().setBlockAndUpdate(pos,QuarkMatterContent.CHAMBER.get().defaultBlockState());
                var receiver=(QuarkChamberBlockEntity)h.getLevel().getBlockEntity(pos); receiver.charge(20000);
                receiver.prepare(QuarkMatterModel.Kind.valueOf(p.output()));
                be.tick(); h.assertTrue(receiver.baryons()==p.amount() && !receiver.hadronized(),"Active finite quark charge delivered");
            }
            h.assertTrue(!be.running() && be.completed()==1,"Exactly one committed beam");
            var receipt=be.inventory().extractItem(7,1,false);
            if(receipt.getItem() instanceof MuonSampleItem mu) h.assertTrue(mu.settle(receipt,h.getLevel()).initial()==0,"Receipt cannot duplicate live muons");
            if(receipt.getItem() instanceof QuarkSampleItem quark) h.assertTrue(quark.baryons(receipt)==0,"Receipt cannot duplicate baryons");
            be.tick(); h.assertTrue(be.completed()==1,"Completed beam cannot replay after reload");
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            h.getLevel().setBlockAndUpdate(be.getBlockPos(),Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void muonicHostFormationInSurvival(GameTestHelper h) {
        for(var host:new MuonModel.Kind[]{MuonModel.Kind.MUONIC_ATOM,MuonModel.Kind.MUONIC_WATER}) {
            var be=create(h,0); feed(be,"muon");
            var pos=be.getBlockPos().east();
            h.getLevel().setBlockAndUpdate(pos,MuonContent.CHAMBER.get().defaultBlockState());
            var receiver=(MuonChamberBlockEntity)h.getLevel().getBlockEntity(pos);
            receiver.charge(2000); receiver.prepare(host,1000);
            h.assertTrue(be.start(),"Paid muon source starts"); finish(be);
            h.assertTrue(receiver.state()!=null && receiver.state().kind()==host && receiver.state().initial()==1000,"Prepared host binds finite survival beam");
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            h.getLevel().setBlockAndUpdate(be.getBlockPos(),Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="mars",timeoutTicks=100)
    public static void serverJobsReloadAndAbortSafely(GameTestHelper h) {
        var be=create(h,0); feed(be,"protium");
        be.seal(false); h.assertTrue(!be.start(),"Unsealed source rejected"); be.seal(true);
        h.assertTrue(be.start(),"Prepared source starts");
        h.runAfterDelay(25,()->{
            h.assertTrue(be.progress()>=20 && be.progress()<be.program().ticks(),"Actual server ticks advance work");
            var saved=be.saveWithoutMetadata(); int progress=be.progress(); be.load(saved);
            h.assertTrue(be.progress()==progress && be.running() && be.energy()==0,"Reload does not reset paid work or refund energy");
            be.abort(); h.assertTrue(!be.running() && be.energy()==0 && !be.start(),"Abort cannot refund or remint consumed feed");
            saved.putInt("PaidFE",0); saved.getCompound("Inventory").putInt("Size",0); be.load(saved);
            h.assertTrue(!be.running() && be.inventory().getSlots()==9,"Malformed escrow/inventory fails safely");
            var cap=be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
            h.assertTrue(cap.extractEnergy(5000000,false)==0,"No FE generator loop");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="mars")
    public static void phaseRecordsAreSurvivalMeasurements(GameTestHelper h) {
        var level=h.getLevel(); var pos=h.absolutePos(new BlockPos(0,2,0));
        level.setBlockAndUpdate(pos,MatterContent.CHAMBER.get().defaultBlockState());
        var chamber=(ChamberBlockEntity)level.getBlockEntity(pos); chamber.insert();
        var player=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
        player.setGameMode(GameType.SURVIVAL); player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.PAPER,32));
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
        var phases=new java.util.HashSet<String>();
        for(int i=0;i<11;i++) {
            chamber.nextPreset(); phases.add(chamber.phase());
            MatterContent.CHAMBER.get().use(level.getBlockState(pos),level,pos,player,InteractionHand.MAIN_HAND,hit);
        }
        h.assertTrue(phases.containsAll(java.util.List.of("ice_ii","ice_iii","ice_v","ice_vi","ice_vii","ice_viii","ice_ix","ice_xi","ice_ic","amorphous_ice","superionic_ice")),"All controlled ice protocols reachable");
        h.assertTrue(player.getMainHandItem().getCount()==21 && chamber.hasSample(),"Paper consumed; water remains contained");
        ItemStack record=ItemStack.EMPTY; int records=0;
        for(int slot=0;slot<player.getInventory().getContainerSize();slot++) {
            var stack=player.getInventory().getItem(slot);
            if(stack.hasTag() && stack.getTag().getBoolean("PhaseReport")) { records++; record=stack; }
        }
        h.assertTrue(records==11,"Each distinct phase yields an actual report item");
        chamber.extract(); player.setItemInHand(InteractionHand.MAIN_HAND,record.copy());
        MatterContent.CHAMBER.get().use(level.getBlockState(pos),level,pos,player,InteractionHand.MAIN_HAND,hit);
        h.assertTrue(!chamber.hasSample(),"A report cannot duplicate the measured water");
        player.getInventory().clearContent(); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void survivalCalibrationAndCapsuleExpiry(GameTestHelper h) {
        var player=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        player.setGameMode(GameType.SURVIVAL); player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(DarkMatterContent.CALIBRATION_CARD.get()));
        var pos=h.absolutePos(new BlockPos(0,2,0)); h.getLevel().setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());
        var context=new UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));
        var result=DarkMatterContent.CALIBRATION_CARD.get().useOn(context);
        h.assertTrue(result.consumesAction() && player.getMainHandItem().isEmpty(),"Survival calibration consumes its finite control");
        h.getLevel().getEntitiesOfClass(DarkMatterCloud.class,new AABB(pos).inflate(2)).forEach(net.minecraft.world.entity.Entity::discard);
        var be=create(h,0); feed(be,"antimatter_positron"); h.assertTrue(be.start(),"Paid capsule source"); finish(be);
        var saved=be.saveWithoutMetadata(); var items=saved.getCompound("Inventory").getList("Items",10);
        for(int i=0;i<items.size();i++) if(items.getCompound(i).getInt("Slot")==7)
            items.getCompound(i).getCompound("tag").putLong("SupportUntil",AntimatterCapsuleItem.clock(h.getLevel())-1);
        be.load(saved); var expired=be.inventory().extractItem(7,1,false);
        h.assertTrue(((AntimatterCapsuleItem)expired.getItem()).particles(expired)==0,"Output extraction settles an unloaded expired capsule");
        h.assertTrue(expired.getTag().getDouble("ReleasedJ")<=expired.getTag().getDouble("ProductionInputJ"),"No rest-energy profit from funded charge");
        player.getInventory().clearContent(); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void menuRecipesAndReleaseAssets(GameTestHelper h) throws Exception {
        var be=create(h,0); be.charge(5000000);
        var player=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel()); player.setGameMode(GameType.SURVIVAL);
        var menu=new ResearchMenu(1,player.getInventory(),be);
        h.assertTrue(menu.energy()==5000000 && menu.stillValid(player)==(player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos()))<=64),"Energy high/low words and menu distance");
        for(String id:java.util.List.of("research_fabricator","specimen_vial","accelerator_core","isotope_analyzer"))
            h.assertTrue(h.getLevel().getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation(MarsModTerra.MODID,id)).isPresent(),"Survival crafting recipe "+id);
        for(String path:java.util.List.of("blockstates/research_fabricator.json","models/block/research_fabricator.json","models/item/research_fabricator.json","models/item/specimen_vial.json","models/item/accelerator_core.json")) {
            try(var in=SurvivalResearchTests.class.getResourceAsStream("/assets/marsmodterra/"+path)) {
                h.assertTrue(in!=null,"Resource "+path); com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in));
            }
        }
        h.succeed();
    }
}
