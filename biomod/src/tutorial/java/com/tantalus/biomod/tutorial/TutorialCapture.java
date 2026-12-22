package com.tantalus.biomod.tutorial;

import com.mojang.blaze3d.platform.NativeImage;
import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.cell.CellBlock;
import com.tantalus.biomod.cell.CellBlockEntity;
import com.tantalus.biomod.cell.CellKind;
import com.tantalus.biomod.cell.Metabolite;
import com.tantalus.biomod.client.BioreactorScreen;
import com.tantalus.biomod.content.BioBlocks;
import com.tantalus.biomod.content.BioFluids;
import com.tantalus.biomod.reactor.BioreactorBlockEntity;
import com.tantalus.biomod.reactor.ReactorContent;
import com.tantalus.biomod.world.BioTravel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Opt-in scene runner, modelled on MarsModTerra's. It captures Minecraft's own framebuffer from an isolated
 * world: never the desktop, never a player's save. It is not part of the release jar.
 */
@Mod.EventBusSubscriber(modid = Biomod.MODID, value = Dist.CLIENT)
public final class TutorialCapture {
    private record Scene(String file, String heading, String text, int settle, java.util.function.Consumer<Stage> setup) {}

    private static final BlockPos O = new BlockPos(0, 180, 0);
    private static final List<Scene> SCENES = new ArrayList<>();
    private static final String ONLY = System.getProperty("biomod.tutorial.scenes", "");
    private static boolean launched, queued;
    private static volatile boolean ready;
    private static int index, wait, warmup;

    /** Helpers for building a scene on the server thread. */
    private record Stage(ServerPlayer player, ServerLevel level) {
        void set(int x, int y, int z, Block block) { set(x, y, z, block.defaultBlockState()); }
        void set(int x, int y, int z, BlockState state) { level.setBlock(O.offset(x, y, z), state, 3); }
        CellBlockEntity cell(int x, int y, int z, CellKind kind) {
            set(x, y, z, BioBlocks.cell(kind).defaultBlockState().setValue(CellBlock.METABOLIZING, true));
            return (CellBlockEntity) level.getBlockEntity(O.offset(x, y, z));
        }
        void look(double x, double y, double z, double tx, double ty, double tz) {
            double dx = tx - x, dy = ty - y - 1.62, dz = tz - z;
            player.teleportTo(level, O.getX() + x, O.getY() + y, O.getZ() + z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        }
        void cycle(int n) {
            for (int i = 0; i < n; i++) for (BlockPos p : BlockPos.betweenClosed(O.offset(-9, -1, -9), O.offset(9, 9, 9)))
                if (level.getBlockEntity(p) instanceof CellBlockEntity c) c.cycle();
        }
    }

    private static Item item(String id) { return new Item(id); }
    private record Item(String id) {
        ItemStack stack(int n) { return new ItemStack(ForgeRegistries.ITEMS.getValue(id.contains(":") ? new ResourceLocation(id) : Biomod.id(id)), n); }
    }

    private static void scene(String file, String heading, String text, int settle, java.util.function.Consumer<Stage> setup) {
        if (ONLY.isEmpty() || List.of(ONLY.split(",")).contains(file.substring(0, 2))) SCENES.add(new Scene(file, heading, text, settle, setup));
    }

    static {
        scene("01-cells.png", "Living cells", "Back: hepatocyte, muscle, neuron, adipocyte, stem cell, enterocyte, parietal cell, endothelium, leaf cell, yeast. Front: red cells without and with oxygen, neutrophil, macrophage, T cell, B cell, platelet, bacterium.", 40, s -> {
            CellKind[] back = {CellKind.HEPATOCYTE, CellKind.MUSCLE_FIBER, CellKind.NEURON, CellKind.ADIPOCYTE, CellKind.STEM_CELL, CellKind.ENTEROCYTE, CellKind.GASTRIC_PARIETAL_CELL, CellKind.ENDOTHELIAL_CELL, CellKind.PLANT_CELL, CellKind.YEAST_CELL};
            for (int i = 0; i < back.length; i++) s.set(5 - i, 1, 1, BioBlocks.cell(back[i]));
            for (int i = 0; i < back.length; i++) s.set(5 - i, 0, 1, Blocks.SMOOTH_QUARTZ);
            CellKind[] front = {CellKind.RED_BLOOD_CELL, CellKind.RED_BLOOD_CELL, CellKind.NEUTROPHIL, CellKind.MACROPHAGE, CellKind.HELPER_T_CELL, CellKind.B_CELL, CellKind.PLATELET, CellKind.BACTERIUM};
            for (int i = 0; i < front.length; i++) s.set(4 - i, 0, -1, BioBlocks.cell(front[i]).defaultBlockState().setValue(CellBlock.ACTIVE, i == 1));
            s.look(1, 1.3, -4.3, 1, .75, 0);
        });
        scene("02-organelles.png", "Organelles and structural materials", "Top: phospholipid bilayer, nuclear envelope, chromatin, rough ER, Golgi, mitochondrion, chloroplast, lysosome. Bottom: cytoplasm, cellulose wall, collagen, bone, myelin, fibrin, bioreactor, microscope.", 40, s -> {
            Block[] top = {BioBlocks.PHOSPHOLIPID_MEMBRANE.get(), BioBlocks.NUCLEAR_ENVELOPE.get(), BioBlocks.CHROMATIN.get(), BioBlocks.ROUGH_ER.get(), BioBlocks.GOLGI_APPARATUS.get(), BioBlocks.cell(CellKind.MITOCHONDRION), BioBlocks.cell(CellKind.CHLOROPLAST), BioBlocks.cell(CellKind.LYSOSOME)};
            Block[] low = {BioBlocks.CYTOPLASM.get(), BioBlocks.CELLULOSE_WALL.get(), BioBlocks.COLLAGEN_MATRIX.get(), BioBlocks.BONE_MATRIX.get(), BioBlocks.MYELIN.get(), BioBlocks.FIBRIN_CLOT.get(), ReactorContent.BIOREACTOR.get(), BioBlocks.MICROSCOPE.get()};
            for (int i = 0; i < 8; i++) { s.set(4 - i, 0, 1, Blocks.SMOOTH_QUARTZ); s.set(4 - i, 1, 1, top[i]); s.set(4 - i, 0, -1, low[i]); }
            s.look(1, 1.4, -3.9, 1, .75, 0);
        });
        scene("03-respiration.png", "Respiration: C6H12O6 + 6 O2 -> 6 CO2 + 6 H2O", "", 30, s -> {
            var muscle = s.cell(0, 0, 0, CellKind.MUSCLE_FIBER);
            s.cell(1, 0, 0, CellKind.RED_BLOOD_CELL);
            muscle.set(Metabolite.GLUCOSE, 24);
            muscle.setAtp(10);
            s.cycle(3);
            note("Muscle fibre: " + muscle.atp() + " ATP. " + muscle.readout());
            s.look(1.2, .4, -2.6, .8, .4, .5);
        });
        scene("04-photosynthesis.png", "Photosynthesis in leaf cells: 6 CO2 + 6 H2O -> C6H12O6 + 6 O2", "", 30, s -> {
            for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) s.set(x, y, 1, BioBlocks.CELLULOSE_WALL.get());
            for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) s.cell(x, y, 0, CellKind.PLANT_CELL).set(Metabolite.CARBON_DIOXIDE, 48);
            s.set(-2, 0, 0, Blocks.SEA_LANTERN);
            s.set(2, 0, 0, Blocks.SEA_LANTERN);
        });
        scene("05-bioreactor.png", "", "", 40, s -> {
            s.set(0, 0, 0, ReactorContent.BIOREACTOR.get());
            s.cell(1, 0, 0, CellKind.MITOCHONDRION);
            var r = (BioreactorBlockEntity) s.level.getBlockEntity(O);
            r.select(Biomod.id("bioreaction/a_aerobic_respiration"));
            r.inventory().setStackInSlot(0, item("glucose").stack(12));
            r.inventory().setStackInSlot(BioreactorBlockEntity.CATALYST, item("yeast_cell").stack(1));
            r.setAtp(310);
            r.toggle();
            s.look(.5, .2, -2.5, .5, .4, .5);
            NetworkHooks.openScreen(s.player, r, O);
        });
        scene("06-hemoglobin.png", "", "", 40, s -> {
            s.set(0, 0, 0, ReactorContent.BIOREACTOR.get());
            var r = (BioreactorBlockEntity) s.level.getBlockEntity(O);
            r.select(Biomod.id("bioreaction/e_heme"));
            r.inventory().setStackInSlot(0, item("minecraft:iron_nugget").stack(16));
            r.inventory().setStackInSlot(1, item("protoporphyrin").stack(16));
            r.inventory().setStackInSlot(BioreactorBlockEntity.CATALYST, item("mitochondrion").stack(1));
            r.setAtp(120);
            r.toggle();
            for (var i : List.of(item("heme"), item("hemoglobin"), item("minecraft:iron_nugget"))) s.player.getInventory().add(i.stack(4));
            s.look(.5, .2, -2.5, .5, .4, .5);
            NetworkHooks.openScreen(s.player, r, O);
        });
        scene("07-digestion.png", "Digestion: gut cells between the lumen and the blood", "", 30, s -> {
            for (int x = -3; x <= 3; x++) for (int z = 0; z <= 1; z++) { s.set(x, 0, z, BioBlocks.COLLAGEN_MATRIX.get()); s.cell(x, 1, z, CellKind.ENTEROCYTE); }
            for (int x = -3; x <= 3; x += 2) for (int y = 2; y < 4; y++) s.cell(x, y, 1, CellKind.ENTEROCYTE);
            var gut = (CellBlockEntity) s.level.getBlockEntity(O.offset(0, 1, 0));
            gut.set(Metabolite.GLYCOGEN, 40);
            gut.set(Metabolite.PROTEIN, 40);
            gut.set(Metabolite.TRIGLYCERIDE, 8);
            for (int i = 0; i < 4; i++) gut.cycle();
            note("After four seconds with starch, protein and fat: " + gut.readout());
            s.look(1.5, 1.6, -4.2, .5, 1.4, .5);
        });
        scene("08-infection.png", "Infection: neutrophils close in on dividing bacteria", "Bacteria release peptides that wake resting immune cells. Neutrophils crawl toward them and engulf them.", 20, s -> {
            for (int x = -5; x <= 5; x++) for (int z = -3; z <= 4; z++) s.set(x, -1, z, BioBlocks.cell(CellKind.ENDOTHELIAL_CELL));
            for (int[] p : new int[][]{{-2, 1}, {-2, 2}, {-3, 1}, {-3, 2}, {-2, 0}, {-4, 2}}) s.cell(p[0], 0, p[1], CellKind.BACTERIUM);
            for (int[] p : new int[][]{{1, 2}, {0, 0}, {3, 1}}) s.cell(p[0], 0, p[1], CellKind.NEUTROPHIL);
            s.cell(4, 0, 3, CellKind.MACROPHAGE);
            s.look(.5, 2.2, -4.8, -.2, .2, 1);
        });
        scene("09-antibodies.png", "Adaptive response: antibodies mark the bacteria", "The macrophage (green marks) presents antigen, the helper T cell (gold rim) answers, and the B cell has become a plasma cell. Orange marks on the bacteria are antibodies. Glass only keeps the macrophage in place.", 20, s -> {
            for (int x = -5; x <= 5; x++) for (int z = -3; z <= 4; z++) s.set(x, -1, z, BioBlocks.cell(CellKind.ENDOTHELIAL_CELL));
            var m = s.cell(3, 0, 1, CellKind.MACROPHAGE);
            // Boxed in so that it presents antigen instead of eating the scene.
            for (Direction d : Direction.Plane.HORIZONTAL) s.set(3 + d.getStepX(), 0, 1 + d.getStepZ(), Blocks.LIGHT_GRAY_STAINED_GLASS);
            s.set(3, 1, 1, Blocks.LIGHT_GRAY_STAINED_GLASS);
            m.setActive(true);
            var t = s.cell(1, 0, 2, CellKind.HELPER_T_CELL);
            var b = s.cell(0, 0, 0, CellKind.B_CELL);
            for (int[] p : new int[][]{{-3, 1}, {-3, 2}, {-4, 1}, {-2, 2}}) s.cell(p[0], 0, p[1], CellKind.BACTERIUM).set(Metabolite.GLUCOSE, 0);
            for (int i = 0; i < 13; i++) { t.setAtp(150); b.setAtp(150); t.cycle(); b.cycle(); }
            s.look(0, 1.9, -3.4, 0, .1, 1);
        });
        scene("10-nerve-muscle.png", "Nerve to muscle", "A redstone stimulus travels along the neurons as a spike (yellow). Muscle contracts while it has ATP: its bands are closer together than in the resting fibre on the far right.", 9, s -> {
            for (int i = -3; i < 3; i++) s.cell(3 - i - 1, 0, 0, CellKind.NEURON);
            s.cell(-1, 0, 0, CellKind.MUSCLE_FIBER).setAtp(200);
            s.set(-3, 0, 0, BioBlocks.cell(CellKind.MUSCLE_FIBER));
            s.set(6, 0, 0, Blocks.REDSTONE_BLOCK);
            s.look(2, 1.1, -4.2, 2, .4, 0);
        });
        scene("11-mitosis.png", "Building by mitosis", "Growth factor on one face makes a fed cell divide that way. Stem cells beside bone make red cells, as marrow does.", 30, s -> {
            for (int x = 0; x < 4; x++) for (int y = 0; y < 3; y++) s.cell(x, y, 1, CellKind.ENDOTHELIAL_CELL);
            s.level.removeBlock(O.offset(0, 2, 1), false);
            s.level.removeBlock(O.offset(1, 2, 1), false);
            var stem = s.cell(-3, 0, 1, CellKind.STEM_CELL);
            for (int x = -4; x <= -2; x++) s.set(x, 0, 2, BioBlocks.BONE_MATRIX.get());
            for (Direction d : new Direction[]{Direction.EAST, Direction.WEST}) { stem.setAtp(200); stem.set(Metabolite.GLUCOSE, 20); stem.set(Metabolite.AMINO_ACID, 20); stem.divide(d); }
            s.player.getInventory().add(item("growth_factor").stack(16));
            s.look(.5, 1.4, -3.6, 0, .8, 1);
        });
        scene("12-vessel-build.png", "A blood vessel built by hand", "Collagen outside, smooth muscle, then endothelium around flowing plasma with red cells. Cut open to show the layers.", 60, s -> {
            for (int z = -1; z <= 6; z++) for (int x = -4; x <= 4; x++) for (int y = 0; y <= 8; y++) {
                double r = Math.hypot(x, y - 4);
                if (y > 5 && z < 3) continue;
                if (r < 1.9) s.set(x, y, z, z == -1 ? Blocks.GLASS.defaultBlockState() : BioFluids.PLASMA.block().get().defaultBlockState());
                else if (r < 2.7) s.set(x, y, z, BioBlocks.cell(CellKind.ENDOTHELIAL_CELL));
                else if (r < 3.6) s.set(x, y, z, BioBlocks.cell(CellKind.MUSCLE_FIBER));
                else if (r < 4.4) s.set(x, y, z, BioBlocks.COLLAGEN_MATRIX.get());
            }
            for (int[] p : new int[][]{{0, 4, 0}, {1, 3, 1}, {-1, 5, 2}, {0, 5, 1}, {-1, 3, 0}, {1, 5, 3}, {0, 3, 3}}) s.set(p[0], p[1], p[2], BioBlocks.cell(CellKind.RED_BLOOD_CELL).defaultBlockState().setValue(CellBlock.ACTIVE, true).setValue(CellBlock.IN_PLASMA, true));
            s.look(3.2, 7.4, -5.6, .3, 4, 1);
        });
        scene("13-cell-build.png", "An animal cell built by hand", "Bilayer outside; a nucleus with chromatin, rough ER, Golgi, mitochondria and lysosomes inside. Cut in half.", 60, s -> {
            for (int x = -5; x <= 5; x++) for (int y = 0; y <= 8; y++) for (int z = 0; z <= 5; z++) {
                double r = Math.sqrt(x * x + (y - 4) * (y - 4) * 1.5 + z * z), n = Math.sqrt((x - 1) * (x - 1) + (y - 4) * (y - 4) + z * z);
                if (r > 5.4) continue;
                Block b = r > 4.5 ? BioBlocks.PHOSPHOLIPID_MEMBRANE.get() : n < 1.5 ? BioBlocks.CHROMATIN.get() : n < 2.4 ? BioBlocks.NUCLEAR_ENVELOPE.get()
                        : n < 3.2 && x > 1 ? BioBlocks.ROUGH_ER.get() : BioBlocks.CYTOPLASM.get();
                s.set(x, y, z, b);
            }
            for (int[] p : new int[][]{{-3, 5, 0}, {-2, 2, 0}, {3, 2, 0}}) s.set(p[0], p[1], p[2], BioBlocks.cell(CellKind.MITOCHONDRION));
            for (int[] p : new int[][]{{-3, 3, 0}, {-3, 4, 0}, {-2, 6, 0}}) s.set(p[0], p[1], p[2], BioBlocks.GOLGI_APPARATUS.get());
            for (int[] p : new int[][]{{-4, 4, 0}, {0, 1, 0}}) s.set(p[0], p[1], p[2], BioBlocks.cell(CellKind.LYSOSOME));
            s.look(.5, 3, -7.4, .5, 4.2, 0);
        });
        scene("14-body-world.png", "Inside a Body: a blood vessel", "Fly or swim through vessels lined with endothelium.", 260, s -> visit(s, "biomod:body", "vessel_bed"));
        scene("15-body-lung.png", "Inside a Body: lung", "Alveoli are air pockets with a wall one cell thick.", 260, s -> visit(s, "biomod:body", "lung"));
        scene("16-body-gut.png", "Inside a Body: gut lining", "Villi and gut bacteria.", 260, s -> visit(s, "biomod:body", "gut"));
        scene("17-body-marrow.png", "Inside a Body: bone marrow", "Stem cells and fat cells on bone.", 260, s -> visit(s, "biomod:body", "bone_marrow"));
        scene("18-cell-world.png", "Inside a Cell: cytoplasm", "Mitochondria in clear membranes drift above the cytoplasm.", 260, s -> visit(s, "biomod:cell", "cytoplasm"));
        scene("19-cell-nucleus.png", "Inside a Cell: near the nucleus", "A nucleus with its pore-studded envelope, among mitochondria and lysosomes.", 260, TutorialCapture::nucleus);
        scene("20-leaf-datapack.png", "Leaf World: the example datapack", "Made from JSON files only. Each room is one leaf cell lined with chloroplasts.", 260, s -> visit(s, "leafworld:leaf", "mesophyll"));
        scene("21-plasma.png", "Inside a Body: below the plasma line", "Red cells drift in the blood plasma.", 260, TutorialCapture::submerge);
    }

    private static volatile String note = "";
    private static void note(String text) { note = text; }

    /** Finds the most open view of a biome near the origin and puts the camera there. */
    private static void visit(Stage s, String dimension, String biome) {
        ServerLevel level = s.level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(dimension)));
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        BlockPos best = null;
        double score = -1;
        float yaw = 0;
        int tried = 0;
        for (int i = 0; i < 4000 && tried < 14; i++) {
            int x = (int) (Math.cos(i * 2.4) * i * 1.2), z = (int) (Math.sin(i * 2.4) * i * 1.2);
            var sampler = level.getChunkSource().randomState().sampler();
            if (!source.getNoiseBiome(x >> 2, 20, z >> 2, sampler).is(Biomod.id(biome)) && !biome.equals("mesophyll")) continue;
            // Stay well inside the biome so that the whole view belongs to it.
            boolean inside = true;
            for (int[] d : new int[][]{{32, 0}, {-32, 0}, {0, 32}, {0, -32}}) inside &= biome.equals("mesophyll") || source.getNoiseBiome((x + d[0]) >> 2, 20, (z + d[1]) >> 2, sampler).is(Biomod.id(biome));
            if (!inside || i % 5 != 0) continue;
            tried++;
            for (int y = biome.equals("lung") ? 86 : 58; y < 140; y += 4) {
                BlockPos p = new BlockPos(x, y, z);
                if (!level.getBlockState(p).isAir()) continue;
                for (int a = 0; a < 16; a++) {
                    int run = ray(level, p, a * Math.PI / 8, 0, 40);
                    double value = Math.min(run, 22) + Math.min(ray(level, p, a * Math.PI / 8, -.35, 20), 12) * .5 + Math.min(ray(level, p, a * Math.PI / 8 + .5, 0, 24), 12) * .4 + Math.min(ray(level, p, a * Math.PI / 8 - .5, 0, 24), 12) * .4 - Math.max(0, run - 26);
                    if (value > score) { score = value; best = p; yaw = (float) Math.toDegrees(a * Math.PI / 8) - 90; }
                }
            }
        }
        if (best == null) best = BioTravel.safeSpot(level);
        System.out.println("TUTORIAL_VIEW " + dimension + " " + biome + " " + best.toShortString() + " score " + score);
        s.player.teleportTo(level, best.getX() + .5, best.getY() - 1.1, best.getZ() + .5, yaw, 10);
    }

    /** Finds a nucleus near the origin and looks at it from open space. */
    private static void nucleus(Stage s) {
        ServerLevel level = s.level.getServer().getLevel(BioTravel.CELL);
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        int tried = 0;
        for (int i = 0; i < 4000 && tried < 40; i++) {
            int cx = (int) (Math.cos(i * 2.4) * i * .1), cz = (int) (Math.sin(i * 2.4) * i * .1);
            if (!source.getNoiseBiome(cx * 4 + 2, 20, cz * 4 + 2, sampler).is(Biomod.id("perinuclear"))) continue;
            tried++;
            level.getChunk(cx, cz);
            for (int y = 60; y < 150; y += 2) for (int x = 0; x < 16; x += 3) for (int z = 0; z < 16; z += 3) {
                BlockPos hit = new BlockPos(cx * 16 + x, y, cz * 16 + z);
                if (!level.getBlockState(hit).is(BioBlocks.NUCLEAR_ENVELOPE.get())) continue;
                long n = 0, sx = 0, sy = 0, sz = 0;
                for (BlockPos q : BlockPos.betweenClosed(hit.offset(-28, -4, -28), hit.offset(28, 28, 28)))
                    if (level.getBlockState(q).is(BioBlocks.NUCLEAR_ENVELOPE.get())) { n++; sx += q.getX(); sy += q.getY(); sz += q.getZ(); }
                if (n < 700) continue;
                BlockPos middle = new BlockPos((int) (sx / n), (int) (sy / n), (int) (sz / n));
                for (int a = 0; a < 16; a++) {
                    BlockPos eye = middle.offset((int) (Math.cos(a * Math.PI / 8) * 29), -3, (int) (Math.sin(a * Math.PI / 8) * 29));
                    if (!level.getBlockState(eye).isAir() || ray(level, eye, a * Math.PI / 8 + Math.PI, 0, 14) < 12
                            || ray(level, eye, a * Math.PI / 8 + Math.PI + .4, 0, 14) < 12 || ray(level, eye, a * Math.PI / 8 + Math.PI - .4, 0, 14) < 12) continue;
                    System.out.println("TUTORIAL_VIEW nucleus " + middle.toShortString() + " from " + eye.toShortString());
                    s.player.teleportTo(level, eye.getX() + .5, eye.getY() - 1.1, eye.getZ() + .5, (float) Math.toDegrees(a * Math.PI / 8 + Math.PI) - 90, -6);
                    return;
                }
            }
        }
        visit(s, "biomod:cell", "perinuclear");
    }

    private static int ray(ServerLevel level, BlockPos from, double angle, double rise, int max) {
        for (int i = 1; i < max; i++) if (!level.getBlockState(from.offset((int) Math.round(Math.cos(angle) * i), (int) Math.round(rise * i), (int) Math.round(Math.sin(angle) * i))).isAir()) return i;
        return max;
    }

    private static void submerge(Stage s) {
        ServerLevel level = s.level.getServer().getLevel(BioTravel.BODY);
        BlockPos best = null;
        int most = 0;
        for (int x = -96; x <= 96; x += 12) for (int z = -96; z <= 96; z += 12) for (int y = 20; y < 48; y += 6) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getFluidState(p).isEmpty()) continue;
            int open = 0;
            for (int i = 1; i < 14; i++) { if (level.getFluidState(p.south(i)).isEmpty()) break; open++; }
            if (!level.getBlockState(p).is(BioFluids.PLASMA.block().get()) || !level.getBlockState(p.south()).is(BioFluids.PLASMA.block().get()) || !level.getBlockState(p.south(2)).is(BioFluids.PLASMA.block().get())) continue;
            int cells = 0;
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-4, -3, 2), p.offset(4, 3, 10))) if (level.getBlockState(q).is(BioBlocks.cell(CellKind.RED_BLOOD_CELL))) cells++;
            if (open * 2 + cells > most) { most = open * 2 + cells; best = p; }
        }
        if (best == null) best = BioTravel.safeSpot(level);
        s.player.teleportTo(level, best.getX() + .5, best.getY() - 1, best.getZ() + .5, 0, 0);
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        var mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || !mc.gameDirectory.toPath().toAbsolutePath().normalize().getFileName().toString().equals("tutorial-client")) return;
        if (!launched && mc.getOverlay() == null && mc.screen != null && (mc.screen instanceof TitleScreen || mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))) {
            launched = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.guiScale().set(2);
            mc.options.renderDistance().set(8);
            mc.options.simulationDistance().set(5);
            mc.options.framerateLimit().set(30);
            mc.options.gamma().set(.8);
            mc.resizeDisplay();
            mc.createWorldOpenFlows().createFreshLevel("BiomodTutorial-" + System.currentTimeMillis(),
                    new LevelSettings("Biomod Tutorial", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(4172026L, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        boolean menuScene = index < SCENES.size() && SCENES.get(index).heading.isEmpty();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || mc.screen != null && !(menuScene && mc.screen instanceof BioreactorScreen)) return;
        if (++warmup < 60) return;
        if (index >= SCENES.size()) { if (++wait > 20) mc.stop(); return; }
        if (!queued) {
            queued = true;
            wait = 0;
            var server = mc.getSingleplayerServer();
            server.execute(() -> prepare(server.getPlayerList().getPlayers().get(0), SCENES.get(index)));
        } else if (ready) wait++;
    }

    private static void prepare(ServerPlayer player, Scene scene) {
        ServerLevel level = player.server.overworld();
        level.setDayTime(5000);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, player.server);
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, player.server);
        player.teleportTo(level, .5, 180, -5, 0, 10);
        player.getInventory().clearContent();
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false, false));
        level.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, player.server);
        for (BlockPos p : BlockPos.betweenClosed(O.offset(-12, 0, -8), O.offset(12, 11, 11))) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos p : BlockPos.betweenClosed(O.offset(-12, -1, -8), O.offset(12, -1, 11))) level.setBlock(p, Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(), 2);
        for (BlockPos p : BlockPos.betweenClosed(O.offset(-12, 0, 11), O.offset(12, 11, 11))) level.setBlock(p, Blocks.WHITE_CONCRETE.defaultBlockState(), 2);
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(O).inflate(24)).forEach(net.minecraft.world.entity.Entity::discard);
        note = scene.text;
        Stage stage = new Stage(player, level);
        scene.setup.accept(stage);
        if (scene.file.startsWith("04")) {
            // Give the light engine time before letting the leaf cells work.
            stage.look(.5, 1.2, -4.2, .5, 1.2, .5);
            player.server.tell(new net.minecraft.server.TickTask(player.server.getTickCount() + 15, () -> {
                stage.cycle(4);
                var leaf = (CellBlockEntity) level.getBlockEntity(O.offset(0, 0, 0));
                if (leaf != null) note("Lit by sea lanterns. Bottom middle cell: " + leaf.readout());
            }));
        }
        ready = true;
    }

    @SubscribeEvent public static void overlay(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!ready || mc.player == null || index >= SCENES.size()) return;
        Scene scene = SCENES.get(index);
        if (scene.heading.isEmpty()) return;
        var g = event.getGuiGraphics();
        int width = 440;
        List<FormattedCharSequence> lines = note.isEmpty() ? List.of() : mc.font.split(Component.literal(note), width - 16);
        g.fill(6, 6, width + 6, 26 + lines.size() * 10, 0xD0181020);
        g.drawString(mc.font, com.tantalus.biomod.cell.Formula.pretty(scene.heading), 14, 12, 0xFFFFC9D8, false);
        int y = 24;
        for (var line : lines) { g.drawString(mc.font, line, 14, y, 0xFFF0EAF0, false); y += 10; }
        if (wait < scene.settle) return;
        g.flush();
        capture(mc, scene);
    }

    @SubscribeEvent public static void menu(ScreenEvent.Render.Post event) {
        if (!ready || index >= SCENES.size() || !SCENES.get(index).heading.isEmpty() || wait < SCENES.get(index).settle || !(event.getScreen() instanceof BioreactorScreen)) return;
        event.getGuiGraphics().flush();
        var mc = Minecraft.getInstance();
        capture(mc, SCENES.get(index));
        mc.tell(() -> { if (mc.player != null) mc.player.closeContainer(); });
    }

    @SubscribeEvent public static void hand(net.minecraftforge.client.event.RenderHandEvent event) { event.setCanceled(true); }
    @SubscribeEvent public static void outline(net.minecraftforge.client.event.RenderHighlightEvent.Block event) { event.setCanceled(true); }
    @SubscribeEvent public static void hud(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) { event.setCanceled(true); }

    private static void capture(Minecraft mc, Scene scene) {
        try {
            Path out = Path.of(System.getProperty("biomod.tutorial.output"));
            Files.createDirectories(out);
            try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) { image.writeToFile(out.resolve(scene.file)); }
            System.out.println("TUTORIAL_CAPTURE " + scene.file);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to capture framebuffer", e);
        }
        ready = false;
        queued = false;
        wait = 0;
        index++;
    }

    private TutorialCapture() {}
}
