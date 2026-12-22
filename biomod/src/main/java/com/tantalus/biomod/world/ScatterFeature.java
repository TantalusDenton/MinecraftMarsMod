package com.tantalus.biomod.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tantalus.biomod.cell.CellBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** Loose single cells, for example red cells drifting in plasma. */
public final class ScatterFeature extends Feature<ScatterFeature.Config> {
    public record Config(BlockStateProvider cells, int tries, int spread, HolderSet<Block> replaceable) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("cells").forGetter(Config::cells),
                Codec.intRange(1, 256).fieldOf("tries").forGetter(Config::tries),
                Codec.intRange(0, 15).fieldOf("spread").forGetter(Config::spread),
                RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("replaceable").forGetter(Config::replaceable)
        ).apply(i, Config::new));
    }

    public ScatterFeature() { super(Config.CODEC); }

    @Override public boolean place(FeaturePlaceContext<Config> context) {
        Config c = context.config();
        var random = context.random();
        int placed = 0;
        for (int i = 0; i < c.tries; i++) {
            BlockPos p = context.origin().offset(random.nextIntBetweenInclusive(-c.spread, c.spread),
                    random.nextIntBetweenInclusive(-c.spread, c.spread), random.nextIntBetweenInclusive(-c.spread, c.spread));
            if (context.level().isOutsideBuildHeight(p) || !context.level().getBlockState(p).is(c.replaceable)) continue;
            EllipsoidFeature.put(context.level(), p, CellBlock.suspendedIn(c.cells.getState(random, p), context.level().getBlockState(p)));
            placed++;
        }
        return placed > 0;
    }
}
