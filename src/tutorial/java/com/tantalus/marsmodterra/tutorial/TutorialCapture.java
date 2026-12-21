package com.tantalus.marsmodterra.tutorial;
import com.tantalus.marsmodterra.MarsModTerra;
import com.tantalus.marsmodterra.matter.*;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.resources.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.nio.file.*;
import java.util.*;
/**
 * Opt-in development scene runner. Captures Minecraft's actual rendered framebuffer.
 * No desktop capture, existing player worlds, production commands or release-jar changes.
 */
@Mod.EventBusSubscriber(modid=MarsModTerra.MODID,value=Dist.CLIENT)
public final class TutorialCapture {
    private static final BlockPos ANCHOR=new BlockPos(0,180,0);
    private static final String WORLD="MarsModTerra Tutorial";
    private static final String[] FILES={"01-laboratory.png","02-ice-ii.png","03-ice-iii.png",
        "04-helium-3.png","05-condensate.png","06-superconductor.png","07-metallic-hydrogen.png",
        "08-electron-degenerate.png","09-nuclear-matter.png","10-nuclear-outcome.png","11-isotope-analysis.png","12-survival-fabricator.png"};
    private static boolean launched,queued;
    private static volatile boolean ready;
    private static int scene=Boolean.getBoolean("marsmodterra.research.capture")?11:0,waitTicks,warmup,startupTicks;
    private static volatile String heading="";
    private static volatile List<String> readout=List.of();
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        if(!mc.gameDirectory.toPath().toAbsolutePath().normalize().getFileName().toString().equals("tutorial-client")) return;
        if(!launched && ++startupTicks%200==0) System.out.println("TUTORIAL_WAIT screen="+(mc.screen==null?"none":mc.screen.getClass().getSimpleName()));
        if(!launched && mc.screen!=null && (mc.screen instanceof TitleScreen
                || mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen")) && mc.getOverlay()==null) {
            launched=true; mc.options.pauseOnLostFocus=false; mc.options.hideGui=false; mc.options.guiScale().set(2);
            mc.resizeDisplay();
            mc.options.renderDistance().set(4); mc.options.simulationDistance().set(4); mc.options.framerateLimit().set(30);
            var flows=mc.createWorldOpenFlows();
            // Fresh, uniquely named saves avoid modifying prior captures or opening backup prompts.
            flows.createFreshLevel(WORLD+"-"+System.currentTimeMillis(),new LevelSettings(WORLD,GameType.CREATIVE,false,Difficulty.PEACEFUL,true,
                new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(4172026L,false,false),access->
                    access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(ResourceKey.create(Registries.WORLD_PRESET,
                        new ResourceLocation(MarsModTerra.MODID,"mars"))).value().createWorldDimensions());
        }
        if(mc.player==null || mc.level==null || mc.getSingleplayerServer()==null
                || mc.screen!=null && !(scene>=11 && mc.screen instanceof com.tantalus.marsmodterra.client.ResearchScreen)) return;
        if(++warmup<60) return;
        if(scene>=FILES.length) { if(++waitTicks>30) mc.stop(); return; }
        if(!queued) {
            queued=true; waitTicks=0;
            mc.getSingleplayerServer().execute(()->setup(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0),scene));
        } else if(ready) waitTicks++;
    }
    private static void setup(ServerPlayer player,int which) {
        var level=player.serverLevel();
        level.setDayTime(3000); level.setWeatherParameters(0,12000,false,false);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(false,level.getServer());
        player.setGameMode(GameType.CREATIVE); player.getInventory().clearContent();
        for(int x=-12;x<=12;x++) for(int z=-14;z<=6;z++)
            level.setBlockAndUpdate(new BlockPos(x,179,z),(Math.abs(x)==12||z==-14||z==6?Blocks.POLISHED_GRANITE:Blocks.RED_TERRACOTTA).defaultBlockState());
        for(int x=-7;x<=7;x++) for(int y=180;y<=182;y++) for(int z=-1;z<=1;z++)
            level.setBlockAndUpdate(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(-15,175,-15,15,190,10)).forEach(net.minecraft.world.entity.Entity::discard);
        player.teleportTo(level,.5,180,-4.7,0,13);
        heading=""; readout=List.of();
        switch(which) {
            case 0 -> {
                Block[] machines={MatterContent.CHAMBER.get(),AntimatterContent.TRAP.get(),DarkMatterContent.DETECTOR.get(),
                    QuarkMatterContent.CHAMBER.get(),MuonContent.CHAMBER.get(),QuantumContent.BENCH.get(),DenseMatterContent.CHAMBER.get()};
                for(int i=0;i<machines.length;i++) level.setBlockAndUpdate(new BlockPos(6-2*i,180,0),machines[i].defaultBlockState());
                player.teleportTo(level,.5,180,-11.0,0,6);
                heading="MarsModTerra | Creative laboratory";
                readout=List.of("Left to right: pressure, antimatter, dark matter, quark, muon, quantum, stellar.",
                    "Use a separate creative test world. Right-click instruments to operate them.",
                    "Finite samples and laboratory presets; science labels distinguish evidence and hypotheses.");
            }
            case 1,2 -> {
                level.setBlockAndUpdate(ANCHOR,MatterContent.CHAMBER.get().defaultBlockState());
                var c=(ChamberBlockEntity)level.getBlockEntity(ANCHOR); c.insert(); c.nextPreset(); if(which==2)c.nextPreset();
                heading=which==1?"Ice II | 220 K, 0.3 GPa":"Ice III | 250 K, 0.3 GPa";
                readout=List.of("Actual chamber phase: "+c.phase(),"Load water, then right-click redstone to advance laboratory presets.",
                    "These phases remain inside the chamber; extraction decompresses the finite charge.");
            }
            case 3,4,5 -> {
                level.setBlockAndUpdate(ANCHOR,QuantumContent.BENCH.get().defaultBlockState());
                var b=(QuantumBenchBlockEntity)level.getBlockEntity(ANCHOR); b.charge(2000);
                if(which==3) {
                    b.insert(IsotopeContent.cell("helium_3",10000)); b.cool(); b.pulse(false);
                    heading="Superfluid helium-3 | 0.0005 K";
                } else if(which==4) {
                    b.insert(new ItemStack(QuantumContent.REFERENCES.get(QuantumModel.Kind.RUBIDIUM_87_BEC).get()));
                    b.cool(); b.toggleTrap(); heading="Rubidium-87 Bose-Einstein condensate | 50 nK";
                } else {
                    b.insert(new ItemStack(QuantumContent.REFERENCES.get(QuantumModel.Kind.LEAD_SUPERCONDUCTOR).get()));
                    b.cool(); b.pulse(false); b.cycleField(); heading="Lead superconducting loop | 4 K";
                }
                readout=List.of(b.readout(),"Readout sampled from the running instrument. Comparator output is a measurement, not free power.");
            }
            case 6,7,8,9 -> {
                level.setBlockAndUpdate(ANCHOR,DenseMatterContent.CHAMBER.get().defaultBlockState());
                var c=(DenseChamberBlockEntity)level.getBlockEntity(ANCHOR); c.charge(20000);
                if(which==6 || which==7) {
                    c.insert(IsotopeContent.cell(which==6?"protium":"carbon_12",1000000000000L)); c.runPreset();
                    heading=which==6?"Metallic fluid hydrogen | high-pressure conducting state":"Electron-degenerate carbon | white-dwarf-like reference";
                } else {
                    c.select(DenseMatterModel.Kind.NEUTRON_STAR_MATTER); c.runPreset();
                    c.insert(new ItemStack(DenseMatterContent.NUCLEAR_REFERENCE.get()));
                    heading="Neutron-rich nuclear profile | speculative containment";
                    if(which==9) { c.vent(); heading="Nuclear decompression | finite inert outcome"; }
                }
                readout=List.of(c.readout(),"Confined microscopic sample. No stellar-density cube or environmental damage.");
            }
            case 11 -> {
                level.setBlockAndUpdate(ANCHOR,ResearchContent.FABRICATOR.get().defaultBlockState());
                var source=(ResearchBlockEntity)level.getBlockEntity(ANCHOR);
                source.charge(180000); source.seal(true);
                source.inventory().insertItem(0,new ItemStack(ResearchContent.VIAL.get()),false);
                source.inventory().insertItem(1,new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET),false);
                net.minecraftforge.network.NetworkHooks.openScreen(player,source,ANCHOR);
            }
            default -> {
                level.setBlockAndUpdate(ANCHOR,MatterContent.CHAMBER.get().defaultBlockState());
                var cell=IsotopeContent.cell("helium_3",1370000);
                heading="Helium-3 | stable isotope analysis";
                readout=List.of(((IsotopeSampleItem)cell.getItem()).analysis(cell).getString(),
                    "Offhand: isotope cell. Main hand: isotope analyzer. Right-click to analyze.",
                    "Helium-3 and helium-4 keep distinct nuclear metadata and exact finite atom counts.");
            }
        }
        ready=true;
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(!ready || mc.player==null || scene>=FILES.length || scene==11) return;
        var graphics=event.getGuiGraphics(); int width=Math.min(590,graphics.guiWidth()-20);
        var lines=new ArrayList<net.minecraft.util.FormattedCharSequence>();
        for(String text:readout) lines.addAll(mc.font.split(Component.literal(text),width-18));
        graphics.fill(8,8,width+8,43+lines.size()*11,0xDD101820);
        graphics.drawString(mc.font,heading,16,16,0xFFF1C76A,false);
        int y=34; for(var line:lines) { graphics.drawString(mc.font,line,16,y,0xFFE7EDF3,false); y+=11; }
        if(waitTicks<65) return;
        graphics.flush();
        capture(mc);
    }
    @SubscribeEvent public static void screen(net.minecraftforge.client.event.ScreenEvent.Render.Post event) {
        if(scene!=11 || !ready || waitTicks<65 || !(event.getScreen() instanceof com.tantalus.marsmodterra.client.ResearchScreen)) return;
        event.getGuiGraphics().flush(); capture(Minecraft.getInstance());
    }
    private static void capture(Minecraft mc) {
        try {
            Path output=Path.of(System.getProperty("marsmodterra.tutorial.output"));
            Files.createDirectories(output);
            try(NativeImage image=Screenshot.takeScreenshot(mc.getMainRenderTarget())) { image.writeToFile(output.resolve(FILES[scene])); }
            System.out.println("TUTORIAL_CAPTURE "+FILES[scene]);
        } catch(java.io.IOException e) { throw new IllegalStateException("Unable to capture tutorial framebuffer",e); }
        ready=false; queued=false; waitTicks=0; scene++;
    }
    private TutorialCapture() {}
}
