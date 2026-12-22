package com.tantalus.biomod.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tantalus.biomod.cell.CellBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.util.Optional;

/**
 * A membrane-bound body: an ellipsoid with a shell, a filling and an optional core. Nuclei, organelles, alveoli
 * and giant cells are all configurations of this one feature.
 */
public final class EllipsoidFeature extends Feature<EllipsoidFeature.Config> {
    /** Radii stay within the 3x3 chunks a feature may write to. */
    public record Config(BlockStateProvider shell, BlockStateProvider filling, Optional<BlockStateProvider> core, float coreSize,
                         IntProvider radius, IntProvider height, int shellThickness, HolderSet<Block> replaceable) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("shell").forGetter(Config::shell),
                BlockStateProvider.CODEC.fieldOf("filling").forGetter(Config::filling),
                BlockStateProvider.CODEC.optionalFieldOf("core").forGetter(Config::core),
                Codec.floatRange(0, 1).optionalFieldOf("core_size", .4f).forGetter(Config::coreSize),
                IntProvider.codec(1, 15).fieldOf("radius").forGetter(Config::radius),
                IntProvider.codec(1, 24).fieldOf("height").forGetter(Config::height),
                Codec.intRange(1, 4).optionalFieldOf("shell_thickness", 1).forGetter(Config::shellThickness),
                RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("replaceable").forGetter(Config::replaceable)
        ).apply(i, Config::new));
    }

    public EllipsoidFeature() { super(Config.CODEC); }

    @Override public boolean place(FeaturePlaceContext<Config> context) {
        Config c = context.config();
        WorldGenLevel level = context.level();
        var random = context.random();
        // Radii are half-widths. Two horizontal samples let long organelles point either way.
        int rx = c.radius.sample(random), rz = c.radius.sample(random), ry = c.height.sample(random);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int x = -rx; x <= rx; x++) for (int y = -ry; y <= ry; y++) for (int z = -rz; z <= rz; z++) {
            double d = distance(x, y, z, rx, ry, rz);
            if (d > 1) continue;
            p.setWithOffset(context.origin(), x, y, z);
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).is(c.replaceable)) continue;
            int t = c.shellThickness;
            boolean shell = rx <= t || ry <= t || rz <= t || distance(x, y, z, rx - t, ry - t, rz - t) > 1;
            BlockStateProvider part = shell ? c.shell : c.core.isPresent() && d < c.coreSize ? c.core.get() : c.filling;
            put(level, p, part.getState(random, p));
            placed++;
        }
        return placed > 0;
    }

    private static double distance(int x, int y, int z, double rx, double ry, double rz) {
        return Math.sqrt(x * x / ((rx + .3) * (rx + .3)) + y * y / ((ry + .3) * (ry + .3)) + z * z / ((rz + .3) * (rz + .3)));
    }

    static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
        // Dormant cells have no block entity, so drop the placeholder that world generation queues for them.
        if (state.getBlock() instanceof CellBlock && !state.getValue(CellBlock.METABOLIZING)) level.getChunk(pos).removeBlockEntity(pos);
    }
}
