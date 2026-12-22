package com.tantalus.biomod.cell;

import com.tantalus.biomod.BioConfig;
import com.tantalus.biomod.content.BioBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Innate response: neutrophils and macrophages follow a chemical trail, engulf bacteria and burn them with
 * reactive oxygen. Adaptive response: a macrophage shows antigen, a helper T cell answers, a B cell becomes an
 * antibody-secreting plasma cell and later a memory cell that reacts much faster.
 */
public final class ImmuneBehavior {
    private ImmuneBehavior() {}

    public static final int NAIVE = 0, PLASMA_CELL = 1, MEMORY = 2;
    static final int RADIUS = 8, MAX_KILLS = 10, PRIMARY_CYCLES = 10, MEMORY_CYCLES = 2, SECRETION_CYCLES = 30;

    static void act(CellBlockEntity cell, ServerLevel level) {
        switch (cell.kind()) {
            case BACTERIUM -> bacterium(cell, level);
            case NEUTROPHIL, MACROPHAGE -> phagocyte(cell, level);
            case HELPER_T_CELL -> {
                boolean antigen = find(level, cell.getBlockPos(), s -> is(s, CellKind.MACROPHAGE, true)) != null;
                cell.setActive(antigen && cell.atp() > 0);
            }
            case B_CELL -> bCell(cell, level);
            default -> {}
        }
    }

    static boolean is(BlockState state, CellKind kind, boolean active) {
        return state.getBlock() instanceof CellBlock cell && cell.kind == kind && state.getValue(CellBlock.ACTIVE) == active;
    }

    private static boolean is(BlockState state, CellKind kind) {
        return state.getBlock() instanceof CellBlock cell && cell.kind == kind;
    }

    private static BlockPos find(ServerLevel level, BlockPos center, Predicate<BlockState> test) {
        for (BlockPos p : BlockPos.withinManhattan(center, RADIUS, RADIUS, RADIUS))
            if (level.hasChunkAt(p) && test.test(level.getBlockState(p))) return p.immutable();
        return null;
    }

    private static void bacterium(CellBlockEntity cell, ServerLevel level) {
        BlockPos pos = cell.getBlockPos();
        if (level.random.nextInt(3) == 0) {
            // Formylated bacterial peptides leak out and wake resting immune cells nearby.
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-RADIUS, -RADIUS, -RADIUS), pos.offset(RADIUS, RADIUS, RADIUS)))
                if (level.hasChunkAt(p) && level.getBlockState(p).getBlock() instanceof CellBlock c && c.kind.immune()) CellBlock.wake(level, p);
        }
        // Binary fission. Growth is bounded by food, by crowding and by a configurable generation limit.
        if (cell.generation >= BioConfig.BACTERIAL_GENERATIONS.get() || cell.atp() < 30 || cell.get(Metabolite.GLUCOSE) < 2) return;
        int crowd = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2)))
            if (is(level.getBlockState(p), CellKind.BACTERIUM)) crowd++;
        if (crowd > 12) return;
        Direction d = Direction.getRandom(level.random);
        BlockPos target = pos.relative(d);
        if (!level.hasChunkAt(target) || !CellBlockEntity.passable(level.getBlockState(target))) return;
        // A daughter needs a surface to stick to, which gives colonies their film-like shape.
        boolean surface = !level.getBlockState(target).getFluidState().isEmpty();
        for (Direction side : Direction.values()) {
            BlockPos n = target.relative(side);
            surface |= !n.equals(pos) && level.getBlockState(n).isFaceSturdy(level, n, side.getOpposite());
        }
        if (surface && cell.spendAtp(10)) cell.split(level, target, BioBlocks.cell(CellKind.BACTERIUM));
    }

    private static void phagocyte(CellBlockEntity cell, ServerLevel level) {
        BlockPos start = cell.getBlockPos();
        // Breadth-first search through open space is the shortest route up the chemical gradient.
        Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        cameFrom.put(start, start);
        BlockPos prey = null;
        while (prey == null && !queue.isEmpty() && cameFrom.size() < 1500) {
            BlockPos at = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos next = at.relative(d);
                if (cameFrom.containsKey(next) || next.distManhattan(start) > RADIUS * 2 || !level.hasChunkAt(next)) continue;
                BlockState state = level.getBlockState(next);
                if (is(state, CellKind.BACTERIUM)) { cameFrom.put(next, at); prey = next; break; }
                if (CellBlockEntity.passable(state)) { cameFrom.put(next, at); queue.add(next); }
            }
        }
        if (prey == null) return;
        BlockPos step = prey;
        while (!cameFrom.get(step).equals(start)) step = cameFrom.get(step);
        if (step.equals(prey)) engulf(cell, level, prey);
        else if (cell.spendAtp(1)) crawl(cell, level, step);
    }

    private static void crawl(CellBlockEntity cell, ServerLevel level, BlockPos to) {
        BlockPos from = cell.getBlockPos();
        BlockState body = cell.getBlockState(), next = level.getBlockState(to), behind = cell.under;
        if (behind.isAir()) behind = body.getFluidState().createLegacyBlock();
        level.setBlock(to, CellBlock.suspendedIn(body, next), 3);
        if (!(level.getBlockEntity(to) instanceof CellBlockEntity moved)) return;
        moved.copyStateFrom(cell);
        moved.under = next;
        level.setBlock(from, behind, 3);
    }

    private static void engulf(CellBlockEntity cell, ServerLevel level, BlockPos prey) {
        // Antibody-coated (opsonized) bacteria are gripped by Fc receptors; bare ones often slip away.
        boolean coated = level.getBlockState(prey).getValue(CellBlock.ACTIVE);
        if (!coated && level.random.nextInt(3) != 0 || !cell.spendAtp(2)) return;
        level.setBlock(prey, level.getFluidState(prey).createLegacyBlock(), 3);
        cell.kills++;
        cell.run(CellReaction.get("respiratory_burst"), 1);
        if (cell.kind() == CellKind.NEUTROPHIL) cell.run(CellReaction.get("myeloperoxidase"), 8);
        level.sendParticles(ParticleTypes.CRIT, prey.getX() + .5, prey.getY() + .5, prey.getZ() + .5, 12, .3, .3, .3, .1);
        level.playSound(null, prey, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, .7f, 1.4f);
        if (cell.kind() == CellKind.MACROPHAGE) cell.setActive(true); // peptide now on MHC class II
        else if (cell.kills >= MAX_KILLS) level.destroyBlock(cell.getBlockPos(), false); // neutrophils are short-lived
    }

    private static void bCell(CellBlockEntity cell, ServerLevel level) {
        if (cell.stage == PLASMA_CELL) {
            if (++cell.timer > SECRETION_CYCLES) {
                cell.stage = MEMORY;
                cell.timer = 0;
                cell.setActive(false);
                return;
            }
            int coated = 0;
            for (BlockPos p : BlockPos.withinManhattan(cell.getBlockPos(), RADIUS, RADIUS, RADIUS)) {
                if (coated == 3 || cell.get(Metabolite.AMINO_ACID) < 1) break;
                if (!level.hasChunkAt(p) || !is(level.getBlockState(p), CellKind.BACTERIUM, false) || !cell.spendAtp(2)) continue;
                cell.set(Metabolite.AMINO_ACID, cell.get(Metabolite.AMINO_ACID) - 1);
                level.setBlock(p, level.getBlockState(p).setValue(CellBlock.ACTIVE, true), 3);
                coated++;
            }
            return;
        }
        boolean help = find(level, cell.getBlockPos(), s -> is(s, CellKind.HELPER_T_CELL, true)) != null;
        boolean threat = find(level, cell.getBlockPos(), s -> is(s, CellKind.BACTERIUM)) != null;
        cell.timer = help && threat ? cell.timer + 1 : 0;
        if (cell.timer >= (cell.stage == MEMORY ? MEMORY_CYCLES : PRIMARY_CYCLES)) {
            cell.stage = PLASMA_CELL;
            cell.timer = 0;
            cell.setActive(true);
        }
    }

    /** Ca2+ lets thrombin turn soluble fibrinogen into a fibrin mesh, which seals up to nine nearby fluid blocks. */
    static int clot(ServerLevel level, BlockPos pos) {
        BlockState fibrin = BioBlocks.FIBRIN_CLOT.get().defaultBlockState();
        level.setBlock(pos, fibrin, 3);
        int sealed = 0;
        for (BlockPos p : BlockPos.withinManhattan(pos, 2, 2, 2)) {
            if (sealed == 9) break;
            if (level.getBlockState(p).getBlock() instanceof LiquidBlock && CellBlock.isPlasma(level.getBlockState(p))) { level.setBlock(p.immutable(), fibrin, 3); sealed++; }
        }
        return sealed;
    }
}
