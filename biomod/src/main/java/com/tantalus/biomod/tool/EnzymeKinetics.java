package com.tantalus.biomod.tool;

import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.cell.Physiology;
import com.tantalus.biomod.content.BioFluids;
import com.tantalus.biomod.world.BioTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Temperature and acidity change how fast enzyme tools dig, the same way they change enzyme rates. */
@Mod.EventBusSubscriber(modid = Biomod.MODID)
public final class EnzymeKinetics {
    private EnzymeKinetics() {}

    @SubscribeEvent public static void breakSpeed(PlayerEvent.BreakSpeed event) {
        if (!(event.getEntity().getMainHandItem().getItem() instanceof EnzymeItem item) || !event.getState().is(item.enzyme.substrate)) return;
        BlockPos pos = event.getPosition().orElse(event.getEntity().blockPosition());
        event.setNewSpeed(event.getNewSpeed() * (float) factor(item.enzyme, event.getEntity().level(), pos));
    }

    public static double factor(Enzyme enzyme, Level level, BlockPos pos) {
        if (!enzyme.isProtein()) return 1;
        double celsius = BioTravel.isBiomodWorld(level, pos) ? Physiology.BODY_TEMPERATURE
                : level.dimensionType().ultraWarm() ? 90 : Physiology.biomeCelsius(level.getBiome(pos).value().getBaseTemperature());
        boolean acid = false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)))
            acid |= level.getFluidState(p).getFluidType() == BioFluids.GASTRIC_JUICE.type().get();
        // Pepsin needs the acid of the stomach. The others work near neutral pH and stall in it.
        double acidity = enzyme == Enzyme.PEPSIN ? (acid ? 1.5 : 0.25) : acid ? 0.15 : 1;
        return Physiology.enzymeTemperatureFactor(celsius) * acidity;
    }
}
