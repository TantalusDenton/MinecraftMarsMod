package com.tantalus.biomod;

import com.tantalus.biomod.cell.CellBlock;
import com.tantalus.biomod.cell.CellBlockEntity;
import com.tantalus.biomod.cell.CellKind;
import com.tantalus.biomod.cell.CellReaction;
import com.tantalus.biomod.cell.Formula;
import com.tantalus.biomod.cell.Metabolite;
import com.tantalus.biomod.cell.Physiology;
import com.tantalus.biomod.content.BioBlocks;
import com.tantalus.biomod.content.BioFluids;
import com.tantalus.biomod.content.BioItems;
import com.tantalus.biomod.reactor.BioreactorBlockEntity;
import com.tantalus.biomod.reactor.ReactorContent;
import com.tantalus.biomod.tool.Enzyme;
import com.tantalus.biomod.tool.EnzymeKinetics;
import com.tantalus.biomod.tool.MicropipetteItem;
import com.tantalus.biomod.world.BioTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Integration checks, run in an isolated GameTest save. Each test gets its own sealed stone room. */
@GameTestHolder(Biomod.MODID)
@PrefixGameTestTemplate(false)
@Mod.EventBusSubscriber(modid = Biomod.MODID)
public final class BiomodTests {
    private static int rooms;

    @SubscribeEvent public static void template(ServerStartingEvent event) {
        ServerLevel level = event.getServer().overworld();
        level.getStructureManager().getOrCreate(Biomod.id("empty")).fillFromWorld(level, new BlockPos(0, 250, 0), new Vec3i(1, 1, 1), false, Blocks.STRUCTURE_VOID);
    }

    /** Centre of a stone block 13 wide, 9 high, with an open space of the given half width. */
    private static BlockPos room(ServerLevel level, int open) {
        BlockPos c = new BlockPos(1000 + 48 * rooms++, 150, 1000);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            ChunkPos chunk = new ChunkPos(c.offset(16 * x, 0, 16 * z));
            level.setChunkForced(chunk.x, chunk.z, true);
        }
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-7, -5, -7), c.offset(7, 5, 7))) {
            boolean inside = Math.abs(p.getX() - c.getX()) <= open && Math.abs(p.getY() - c.getY()) <= Math.min(open, 3) && Math.abs(p.getZ() - c.getZ()) <= open;
            level.setBlock(p, (inside && open >= 0 ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 2);
        }
        return c;
    }

    private static CellBlockEntity cell(ServerLevel level, BlockPos pos, CellKind kind) {
        level.setBlock(pos, BioBlocks.cell(kind).defaultBlockState().setValue(CellBlock.METABOLIZING, true), 3);
        return (CellBlockEntity) level.getBlockEntity(pos);
    }

    private static Item item(String id) { return ForgeRegistries.ITEMS.getValue(id.contains(":") ? new ResourceLocation(id) : Biomod.id(id)); }

    private static Map<String, Integer> atoms(CellBlockEntity... cells) {
        Map<String, Integer> total = new TreeMap<>();
        for (var c : cells) for (Metabolite m : Metabolite.values())
            Formula.atoms(m.formula).forEach((k, v) -> total.merge(k, v * c.get(m), Integer::sum));
        for (var c : cells) total.merge("O", 2 * c.boundOxygen(), Integer::sum);
        return total;
    }

    @GameTest(template = "empty") public static void everyReactionBalances(GameTestHelper h) {
        h.assertTrue(!Formula.balanced("C6H12O6 + 5 O2 -> 6 CO2 + 6 H2O"), "The checker must notice missing atoms");
        for (CellReaction r : CellReaction.all()) h.assertTrue(Formula.balanced(r.equation()), "Unbalanced " + r.id() + ": " + r.equation());
        h.assertTrue(Formula.pretty("Fe^2+ + 6 C16H32O2 -> 2 H^+").equals("Fe\u00b2\u207a + 6 C\u2081\u2086H\u2083\u2082O\u2082 \u2192 2 H\u207a"), Formula.pretty("Fe^2+ + 6 C16H32O2 -> 2 H^+"));
        int exact = 0;
        for (var r : ReactorContent.reactions(h.getLevel())) {
            if (r.schematic()) continue;
            h.assertTrue(Formula.balanced(r.equation()), "Unbalanced " + r.getId() + ": " + r.equation());
            exact++;
        }
        h.assertTrue(exact >= 20, "Expected at least 20 exact reactor equations, found " + exact);
        h.succeed();
    }

    @GameTest(template = "empty") public static void recipesUseRealItems(GameTestHelper h) {
        int n = 0;
        for (var r : h.getLevel().getRecipeManager().getRecipes()) {
            if (!r.getId().getNamespace().equals(Biomod.MODID)) continue;
            n++;
            h.assertTrue(!r.getResultItem(h.getLevel().registryAccess()).isEmpty(), "Empty result " + r.getId());
            for (var i : r.getIngredients()) for (ItemStack s : i.getItems()) h.assertTrue(!s.is(Items.BARRIER), "Missing item in " + r.getId());
        }
        int files = 88; // a recipe that fails to parse is dropped by Minecraft with only a log line
        h.assertTrue(n >= files, "Only " + n + " Biomod recipes loaded");
        for (String id : com.tantalus.biomod.cell.CellFeed.ELEMENTS.keySet()) h.assertTrue(ForgeRegistries.ITEMS.containsKey(new ResourceLocation(id)), id);
        for (Enzyme e : Enzyme.values()) h.assertTrue(e == Enzyme.AMYLASE || BioBlocks.CELLS.values().stream().anyMatch(b -> b.get().defaultBlockState().is(e.substrate))
                || List.of(BioBlocks.BONE_MATRIX, BioBlocks.CHROMATIN, BioBlocks.COLLAGEN_MATRIX).stream().anyMatch(b -> b.get().defaultBlockState().is(e.substrate)), "No substrate for " + e);
        h.succeed();
    }

    @GameTest(template = "empty") public static void sealedCellsConserveAtoms(GameTestHelper h) {
        BlockPos c = room(h.getLevel(), -1);
        var cells = new CellBlockEntity[]{cell(h.getLevel(), c, CellKind.HEPATOCYTE), cell(h.getLevel(), c.east(), CellKind.MUSCLE_FIBER),
                cell(h.getLevel(), c.west(), CellKind.RED_BLOOD_CELL), cell(h.getLevel(), c.above(), CellKind.ADIPOCYTE), cell(h.getLevel(), c.below(), CellKind.ENTEROCYTE)};
        cells[0].set(Metabolite.LACTATE, 40);
        cells[1].set(Metabolite.OXYGEN, 200);
        cells[4].set(Metabolite.PROTEIN, 40);
        var before = atoms(cells);
        for (int i = 0; i < 80; i++) for (var cell : cells) cell.cycle();
        h.assertTrue(before.equals(atoms(cells)), "Atoms changed from " + before + " to " + atoms(cells));
        h.assertTrue(cells[0].get(Metabolite.CARBON_DIOXIDE) > 0, "Respiration should have made CO2");
        h.succeed();
    }

    @GameTest(template = "empty") public static void oxygenDecidesBetweenRespirationAndFermentation(GameTestHelper h) {
        BlockPos c = room(h.getLevel(), -1);
        var muscle = cell(h.getLevel(), c, CellKind.MUSCLE_FIBER);
        muscle.set(Metabolite.OXYGEN, 0);
        muscle.setAtp(20);
        muscle.cycle();
        h.assertTrue(muscle.get(Metabolite.LACTATE) == 4 && muscle.get(Metabolite.CARBON_DIOXIDE) == 0, "Without oxygen muscle makes lactate: " + muscle.readout());
        h.assertTrue(muscle.atp() == 23, "Two glucose ferment to four ATP, one is spent on upkeep: " + muscle.atp());
        muscle.set(Metabolite.OXYGEN, 40);
        muscle.setAtp(20);
        muscle.cycle();
        h.assertTrue(muscle.get(Metabolite.LACTATE) == 4 && muscle.get(Metabolite.CARBON_DIOXIDE) == 12 && muscle.atp() == 79, "With oxygen it respires: " + muscle.readout() + " ATP " + muscle.atp());
        var red = cell(h.getLevel(), c.above(3), CellKind.RED_BLOOD_CELL);
        red.cycle();
        h.assertTrue(red.get(Metabolite.LACTATE) > 0 && red.get(Metabolite.CARBON_DIOXIDE) == 0, "Red cells ferment even with oxygen");
        h.succeed();
    }

    @GameTest(template = "empty") public static void hemoglobinLoadsAndUnloads(GameTestHelper h) {
        h.assertTrue(Math.abs(Physiology.hemoglobinSaturation(26.6, 0) - .5) < 1e-9, "P50");
        h.assertTrue(Physiology.hemoglobinSaturation(100, 0) > .97 && Physiology.hemoglobinSaturation(40, 0) < .78, "Arterial and venous saturation");
        h.assertTrue(Physiology.hemoglobinSaturation(40, 40) < Physiology.hemoglobinSaturation(40, 0), "Bohr effect");
        BlockPos c = room(h.getLevel(), 1);
        var red = cell(h.getLevel(), c, CellKind.RED_BLOOD_CELL);
        for (int i = 0; i < 10; i++) red.cycle();
        h.assertTrue(red.boundOxygen() > 58 && red.isActive(), "Oxygenated in air: " + red.boundOxygen());
        for (Direction d : Direction.values()) h.getLevel().setBlock(c.relative(d), Blocks.STONE.defaultBlockState(), 2);
        for (int i = 0; i < 30; i++) { red.set(Metabolite.OXYGEN, Math.max(0, red.get(Metabolite.OXYGEN) - 10)); red.cycle(); }
        h.assertTrue(red.boundOxygen() < 20 && !red.isActive(), "Deoxygenated in hungry tissue: " + red.boundOxygen());
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200) public static void photosynthesisNeedsLight(GameTestHelper h) {
        BlockPos c = room(h.getLevel(), 1);
        var leaf = cell(h.getLevel(), c, CellKind.CHLOROPLAST);
        leaf.set(Metabolite.CARBON_DIOXIDE, 60);
        leaf.set(Metabolite.GLUCOSE, 0);
        h.runAfterDelay(20, () -> {
            leaf.cycle();
            h.assertTrue(leaf.get(Metabolite.GLUCOSE) == 0, "No sugar in the dark");
            h.getLevel().setBlock(c.above(), Blocks.GLOWSTONE.defaultBlockState(), 3);
        });
        h.runAfterDelay(60, () -> {
            leaf.set(Metabolite.CARBON_DIOXIDE, 60);
            leaf.cycle();
            h.assertTrue(leaf.get(Metabolite.GLUCOSE) >= 2, "Light makes sugar: " + leaf.readout());
            h.succeed();
        });
    }

    @GameTest(template = "empty") public static void mitosisFollowsTheRules(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 2);
        var skin = cell(level, c, CellKind.ENDOTHELIAL_CELL);
        skin.setAtp(100);
        var before = atoms(skin);
        h.assertTrue(skin.divide(Direction.EAST) == CellBlockEntity.Division.DIVIDED, "Divides into open space");
        var child = (CellBlockEntity) level.getBlockEntity(c.east());
        h.assertTrue(before.equals(atoms(skin, child)) && skin.atp() + child.atp() == 80, "Daughters share the parent's contents");
        h.assertTrue(skin.divide(Direction.EAST) == CellBlockEntity.Division.CONTACT_INHIBITED, "Contact inhibition");
        skin.setAtp(5);
        h.assertTrue(skin.divide(Direction.WEST) == CellBlockEntity.Division.STARVED, "Needs ATP");
        h.assertTrue(cell(level, c.above(2), CellKind.NEURON).divide(Direction.WEST) == CellBlockEntity.Division.DIFFERENTIATED_CELL, "Neurons do not divide");
        var stem = cell(level, c.below(2), CellKind.STEM_CELL);
        stem.setAtp(100);
        level.setBlock(c.below(2).east(2), BioBlocks.BONE_MATRIX.get().defaultBlockState(), 2);
        stem.divide(Direction.EAST);
        h.assertTrue(level.getBlockState(c.below(2).east()).is(BioBlocks.cell(CellKind.RED_BLOOD_CELL)), "Marrow niche makes red cells");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400) public static void nerveImpulseContractsMuscle(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 6);
        for (int i = -4; i < 4; i++) cell(level, c.east(i), CellKind.NEURON);
        var muscle = cell(level, c.east(4), CellKind.MUSCLE_FIBER);
        int[] atp = {0};
        // Wait for forced chunks to start ticking before stimulating.
        h.runAfterDelay(60, () -> { atp[0] = muscle.atp(); level.setBlock(c.east(-5), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); });
        h.runAfterDelay(63, () -> h.assertTrue(!level.getBlockState(c.east(3)).getValue(CellBlock.ACTIVE), "The far neuron must not fire at once"));
        boolean[] seen = {false};
        for (int t = 64; t < 200; t++) h.runAfterDelay(t, () -> seen[0] |= muscle.isActive());
        h.runAfterDelay(200, () -> {
            h.assertTrue(seen[0], "Muscle never contracted");
            h.assertTrue(level.getBlockEntity(c.east(-4)) instanceof CellBlockEntity n && n.atp() < 200, "Spikes cost ATP");
            level.removeBlock(c.east(-5), false);
        });
        h.runAfterDelay(290, () -> {
            for (int i = -4; i <= 4; i++) h.assertTrue(!level.getBlockState(c.east(i)).getValue(CellBlock.ACTIVE), "Everything rests without a stimulus, but " + i + " is active");
            h.succeed();
        });
    }

    private static int count(ServerLevel level, BlockPos c, CellKind kind) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-6, -4, -6), c.offset(6, 4, 6))) if (level.getBlockState(p).is(BioBlocks.cell(kind))) n++;
        return n;
    }

    private static void everyone(ServerLevel level, BlockPos c) {
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-6, -4, -6), c.offset(6, 4, 6))) if (level.getBlockEntity(p) instanceof CellBlockEntity cell) cell.cycle();
    }

    @GameTest(template = "empty") public static void bacteriaStayBounded(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 5);
        var first = cell(level, c.below(3), CellKind.BACTERIUM);
        first.set(Metabolite.GLUCOSE, 500);
        for (int i = 0; i < 300; i++) everyone(level, c);
        int n = count(level, c, CellKind.BACTERIUM);
        h.assertTrue(n > 1 && n <= 1 << BioConfig.BACTERIAL_GENERATIONS.get(), "Colony size " + n);
        h.succeed();
    }

    @GameTest(template = "empty") public static void neutrophilHuntsBacteria(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 5);
        // A dormant neutrophil across the room has to be woken, crawl over and engulf.
        level.setBlock(c.offset(-4, -3, -4), BioBlocks.cell(CellKind.NEUTROPHIL).defaultBlockState(), 3);
        cell(level, c.offset(1, -3, 1), CellKind.BACTERIUM).set(Metabolite.GLUCOSE, 0);
        for (int i = 0; i < 120 && count(level, c, CellKind.BACTERIUM) > 0; i++) everyone(level, c);
        h.assertTrue(count(level, c, CellKind.BACTERIUM) == 0, "Infection was not cleared");
        h.assertTrue(count(level, c, CellKind.NEUTROPHIL) == 1, "Exactly one neutrophil should remain, found " + count(level, c, CellKind.NEUTROPHIL));
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-6, -4, -6), c.offset(6, 4, 6)))
            if (level.getBlockEntity(p) instanceof CellBlockEntity n && n.kind() == CellKind.NEUTROPHIL)
                h.assertTrue(n.kills() >= 1 && n.get(Metabolite.HYPOCHLOROUS_ACID) > 0, "The respiratory burst should leave bleach: " + n.readout());
        h.succeed();
    }

    @GameTest(template = "empty") public static void adaptiveResponseRemembers(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 5);
        var t = cell(level, c, CellKind.HELPER_T_CELL);
        var b = cell(level, c.east(2), CellKind.B_CELL);
        BlockPos germ = c.offset(0, -3, 3);
        cell(level, germ, CellKind.BACTERIUM);
        for (int i = 0; i < 15; i++) { t.cycle(); b.cycle(); }
        h.assertTrue(!b.isActive(), "No antibody without T cell help");
        var macrophage = cell(level, c.west(4), CellKind.MACROPHAGE);
        macrophage.setActive(true); // has already eaten and presents antigen
        int primary = 0;
        while (!b.isActive() && primary++ < 60) { t.setAtp(100); b.setAtp(100); t.cycle(); b.cycle(); }
        h.assertTrue(b.isActive() && t.isActive(), "Primary response");
        b.cycle();
        h.assertTrue(level.getBlockState(germ).getValue(CellBlock.ACTIVE), "Antibody coats the bacterium");
        for (int i = 0; i < 60 && b.isActive(); i++) { b.setAtp(100); b.cycle(); }
        h.assertTrue(b.stage() == 2, "Becomes a memory cell");
        int secondary = 0;
        while (!b.isActive() && secondary++ < 60) { t.setAtp(100); b.setAtp(100); t.cycle(); b.cycle(); }
        h.assertTrue(secondary < primary, "Memory is faster: " + secondary + " against " + primary);
        h.succeed();
    }

    @GameTest(template = "empty") public static void enzymesChooseTheirSubstrate(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 1);
        BlockState red = BioBlocks.cell(CellKind.RED_BLOOD_CELL).defaultBlockState();
        ItemStack trypsin = new ItemStack(BioItems.enzyme(Enzyme.TRYPSIN).get()), pepsin = new ItemStack(BioItems.enzyme(Enzyme.PEPSIN).get());
        h.assertTrue(drop(level, red, c, trypsin).is(red.getBlock().asItem()), "Trypsin frees the cell whole");
        h.assertTrue(drop(level, red, c, pepsin).is(item("hemoglobin")), "Pepsin digests it");
        h.assertTrue(red.requiresCorrectToolForDrops() && !new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(red), "Pickaxes tear cells");
        var bone = Block.getDrops(BioBlocks.BONE_MATRIX.get().defaultBlockState(), level, c, null, null, new ItemStack(BioItems.enzyme(Enzyme.ACID_APPLICATOR).get()));
        h.assertTrue(bone.stream().anyMatch(s -> s.is(item("ptmaterials:calcium_tiny_dust")) && s.getCount() == 5) && bone.stream().anyMatch(s -> s.is(item("phosphate")) && s.getCount() == 3), "Hydroxyapatite is Ca5(PO4)3OH: " + bone);
        h.assertTrue(drop(level, BioBlocks.CHROMATIN.get().defaultBlockState(), c, new ItemStack(BioItems.MICROPIPETTE.get())).is(BioBlocks.CHROMATIN.get().asItem()), "Micropipette lifts blocks intact");
        double neutral = EnzymeKinetics.factor(Enzyme.TRYPSIN, level, c);
        level.setBlock(c.east(), BioFluids.GASTRIC_JUICE.block().get().defaultBlockState(), 2);
        h.assertTrue(EnzymeKinetics.factor(Enzyme.TRYPSIN, level, c) < neutral && EnzymeKinetics.factor(Enzyme.PEPSIN, level, c) > EnzymeKinetics.factor(Enzyme.TRYPSIN, level, c), "Acid favours pepsin");
        h.assertTrue(Physiology.enzymeTemperatureFactor(37) == 1 && Math.abs(Physiology.enzymeTemperatureFactor(27) - .5) < 1e-9 && Physiology.enzymeTemperatureFactor(90) < .05, "Q10 and denaturation");
        h.succeed();
    }

    private static ItemStack drop(ServerLevel level, BlockState state, BlockPos pos, ItemStack tool) {
        var drops = Block.getDrops(state, level, pos, null, null, tool);
        return drops.isEmpty() ? ItemStack.EMPTY : drops.get(0);
    }

    private static BioreactorBlockEntity reactor(ServerLevel level, BlockPos c, String reaction, String catalyst, int atp, ItemStack... feeds) {
        level.setBlock(c, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(c, ReactorContent.BIOREACTOR.get().defaultBlockState(), 3);
        var r = (BioreactorBlockEntity) level.getBlockEntity(c);
        if (!r.select(Biomod.id("bioreaction/" + reaction))) throw new IllegalStateException("No reaction " + reaction);
        for (int i = 0; i < feeds.length; i++) r.inventory().setStackInSlot(i, feeds[i]);
        if (catalyst != null) r.inventory().setStackInSlot(BioreactorBlockEntity.CATALYST, new ItemStack(item(catalyst)));
        r.setAtp(atp);
        r.toggle();
        for (int i = 0; i < 260; i++) r.tick();
        return r;
    }

    private static int made(BioreactorBlockEntity r, String id) {
        int n = 0;
        for (int i = BioreactorBlockEntity.FIRST_OUTPUT; i < BioreactorBlockEntity.SLOTS; i++) if (r.inventory().getStackInSlot(i).is(item(id))) n += r.inventory().getStackInSlot(i).getCount();
        return n;
    }

    @GameTest(template = "empty") public static void bioreactorRunsMetabolism(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 1);
        var r = reactor(level, c, "a_aerobic_respiration", "yeast_cell", 0, new ItemStack(item("glucose"), 2));
        h.assertTrue(r.atp() == 60 && made(r, "carbon_dioxide") == 2, "Two glucose give 60 ATP, got " + r.atp());
        h.assertTrue(r.inventory().getStackInSlot(BioreactorBlockEntity.CATALYST).getCount() == 1, "Catalysts are not consumed");
        r = reactor(level, c, "a_aerobic_respiration", "phosphate", 0, new ItemStack(item("glucose"), 2));
        h.assertTrue(r.atp() == 0 && r.problem() == BioreactorBlockEntity.Problem.CATALYST, "Needs the right catalyst");
        r = reactor(level, c, "e_translation", "rough_er", 10, new ItemStack(item("amino_acid"), 4));
        h.assertTrue(made(r, "protein") == 0 && r.problem() == BioreactorBlockEntity.Problem.ATP, "Synthesis needs ATP");
        r = reactor(level, c, "e_translation", "rough_er", 16, new ItemStack(item("amino_acid"), 4));
        h.assertTrue(made(r, "protein") == 1 && r.atp() == 0, "Synthesis spends ATP");
        r = reactor(level, c, "e_heme", "mitochondrion", 0, new ItemStack(Items.IRON_NUGGET, 4), new ItemStack(item("protoporphyrin"), 4));
        h.assertTrue(made(r, "heme") >= 3, "Iron goes into heme");
        r = reactor(level, c, "f_pepsin", "yeast_cell", 100, new ItemStack(item("protein"), 3), new ItemStack(item("hydrochloric_acid")), new ItemStack(Items.GLASS_BOTTLE));
        h.assertTrue(made(r, "pepsin") == 1, "Enzyme expression");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200) public static void bioreactorPhotosynthesisReturnsTheBucket(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 1);
        level.setBlock(c.above(), Blocks.GLOWSTONE.defaultBlockState(), 3);
        h.runAfterDelay(40, () -> {
            var r = reactor(level, c, "a_photosynthesis", "chloroplast", 0, new ItemStack(item("carbon_dioxide")), new ItemStack(Items.WATER_BUCKET));
            h.assertTrue(made(r, "glucose") == 1 && made(r, "ptmaterials:oxygen_gas_bucket") == 1 && made(r, "minecraft:bucket") == 0, "One bucket in, one bucket out");
            h.succeed();
        });
    }

    @GameTest(template = "empty") public static void clottingAndDrawingProducts(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = room(level, 1);
        var gut = cell(level, c, CellKind.ENTEROCYTE);
        gut.set(Metabolite.GLYCOGEN, 60);
        for (int i = 0; i < 12; i++) gut.cycle();
        h.assertTrue(MicropipetteItem.draw(gut).is(item("glucose")), "Digested starch comes out as glucose: " + gut.readout());
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) level.setBlock(p, BioFluids.PLASMA.block().get().defaultBlockState(), 2);
        level.setBlock(c, BioBlocks.cell(CellKind.PLATELET).defaultBlockState(), 2);
        var player = h.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(item("ptmaterials:calcium_tiny_dust")));
        level.getBlockState(c).use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(c.getCenter(), Direction.UP, c, false));
        int fibrin = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) if (level.getBlockState(p).is(BioBlocks.FIBRIN_CLOT.get())) fibrin++;
        h.assertTrue(fibrin == 10, "Platelet plus nine sealed plasma blocks, found " + fibrin);
        h.succeed();
    }

    @GameTest(template = "empty") public static void cellsSurviveSaving(GameTestHelper h) {
        BlockPos c = room(h.getLevel(), -1);
        var a = cell(h.getLevel(), c, CellKind.HEPATOCYTE);
        a.set(Metabolite.UREA, 77);
        a.setAtp(123);
        var tag = a.saveWithFullMetadata();
        var copy = (CellBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(c, a.getBlockState(), tag);
        h.assertTrue(copy != null && copy.get(Metabolite.UREA) == 77 && copy.atp() == 123 && copy.readout().equals(a.readout()), "Saved state differs");
        h.succeed();
    }

    // The three worlds are generated in separate tests so that a failure names the world.
    private static void world(GameTestHelper h, String id, int biomes, String... mustContain) {
        ServerLevel level = h.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(id)));
        h.assertTrue(level != null, id + " did not load");
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        Map<String, BlockPos> samples = new TreeMap<>();
        for (int x = -1536; x <= 1536; x += 48) for (int z = -1536; z <= 1536; z += 48)
            samples.putIfAbsent(source.getNoiseBiome(x >> 2, 20, z >> 2, level.getChunkSource().randomState().sampler()).unwrapKey().orElseThrow().location().toString(), new BlockPos(x, 80, z));
        h.assertTrue(samples.size() == biomes, id + " biomes " + samples.keySet());
        Set<String> seen = new HashSet<>();
        for (var sample : samples.entrySet()) {
            int air = 0, solid = 0;
            for (int cx = 0; cx < 2; cx++) for (int cz = 0; cz < 2; cz++) {
                var chunk = level.getChunk((sample.getValue().getX() >> 4) + cx, (sample.getValue().getZ() >> 4) + cz);
                h.assertTrue(chunk.getBlockEntities().isEmpty(), "Generated cells must be dormant in " + sample.getKey());
                for (BlockPos p : BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), 0, chunk.getPos().getMinBlockZ(), chunk.getPos().getMaxBlockX(), 191, chunk.getPos().getMaxBlockZ())) {
                    BlockState s = chunk.getBlockState(p);
                    if (s.isAir()) air++; else solid++;
                    if (s.getBlock() instanceof CellBlock && s.getValue(CellBlock.IN_PLASMA)) seen.add("suspended cell");
                    seen.add(ForgeRegistries.BLOCKS.getKey(s.getBlock()).getPath());
                }
            }
            h.assertTrue(air > 4000 && solid > 40000, sample.getKey() + " has " + air + " air and " + solid + " solid");
            h.assertTrue(BioTravel.isBiomodWorld(level, sample.getValue()), sample.getKey() + " is not tagged microscopic");
        }
        for (String block : mustContain) h.assertTrue(seen.contains(block), id + " has no " + block + ", only " + seen);
        BlockPos spot = BioTravel.safeSpot(level);
        h.assertTrue(level.getBlockState(spot).isAir() && level.getBlockState(spot.above()).isAir() && !level.getBlockState(spot.below()).isAir(), "Unsafe arrival at " + spot);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "body", timeoutTicks = 2400) public static void bodyWorld(GameTestHelper h) {
        world(h, "biomod:body", 6, "suspended cell", "red_blood_cell", "blood_plasma", "endothelial_cell", "muscle_fiber", "bone_matrix", "stem_cell", "enterocyte", "gastric_juice", "neuron", "myelin", "neutrophil", "bacterium");
    }

    @GameTest(template = "empty", batch = "cell", timeoutTicks = 2400) public static void cellWorld(GameTestHelper h) {
        world(h, "biomod:cell", 3, "cytoplasm", "cytosol", "rough_er", "golgi_apparatus", "phospholipid_membrane", "mitochondrion", "lysosome");
    }

    @GameTest(template = "empty", batch = "leaf", timeoutTicks = 2400) public static void leafExampleDatapack(GameTestHelper h) {
        var lactose = h.getLevel().getRecipeManager().byKey(new ResourceLocation("leafworld:lactose"));
        h.assertTrue(lactose.isPresent() && lactose.get() instanceof com.tantalus.biomod.reactor.BioreactionRecipe r
                && Formula.balanced(r.equation()) && r.feeds().size() == 1, "The guide's sample reaction loads and balances");
        world(h, "leafworld:leaf", 1, "cellulose_wall", "chloroplast", "plant_cell");
    }
}
