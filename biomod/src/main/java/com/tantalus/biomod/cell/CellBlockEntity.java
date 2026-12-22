package com.tantalus.biomod.cell;

import com.tantalus.biomod.BioConfig;
import com.tantalus.biomod.content.BioBlocks;
import com.tantalus.biomod.content.BioFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.StringJoiner;

/**
 * Metabolism of one cell. Once a second it exchanges gases and nutrients with its surroundings, diffuses
 * small molecules to neighbouring cells, runs its reactions and pays its running costs in ATP.
 */
public final class CellBlockEntity extends BlockEntity {
    public static final int ATP_MAX = 200, POOL_MAX = 512, CYCLE_TICKS = 20;
    public static final int HEME_SITES = 64;
    private static final int MITOSIS_ATP = 20, MITOSIS_GLUCOSE = 4, MITOSIS_AMINO_ACID = 4;
    private static final Metabolite[] METABOLITES = Metabolite.values();

    public enum Division { DIVIDED, DIFFERENTIATED_CELL, CONTACT_INHIBITED, STARVED }

    private final int[] pools = new int[METABOLITES.length];
    private int atp = 60;
    private int boundOxygen, starving;
    private long refractoryUntil;
    // Immune bookkeeping, used by ImmuneBehavior.
    int stage, timer, kills, generation;
    /** What an immune cell is crawling through, put back when it moves on. */
    BlockState under = Blocks.AIR.defaultBlockState();

    public CellBlockEntity(BlockPos pos, BlockState state) {
        super(BioBlocks.CELL_ENTITY.get(), pos, state);
        set(Metabolite.GLUCOSE, 8);
        set(Metabolite.OXYGEN, 20);
        set(Metabolite.WATER, 100);
        set(Metabolite.AMINO_ACID, 16);
        switch (kind()) {
            case ADIPOCYTE -> set(Metabolite.TRIGLYCERIDE, 32);
            case GASTRIC_PARIETAL_CELL -> set(Metabolite.SALT, 64);
            case NEUTROPHIL -> { set(Metabolite.HYDROCHLORIC_ACID, 32); set(Metabolite.GLUCOSE, 24); }
            case MITOCHONDRION -> { set(Metabolite.PYRUVATE, 16); set(Metabolite.GLUCOSE, 0); }
            case B_CELL -> set(Metabolite.AMINO_ACID, 128);
            case BACTERIUM -> set(Metabolite.GLUCOSE, 24);
            default -> {}
        }
    }

    public CellKind kind() { return ((CellBlock) getBlockState().getBlock()).kind; }
    public int atp() { return atp; }
    public int get(Metabolite m) { return pools[m.ordinal()]; }
    public void set(Metabolite m, int n) { pools[m.ordinal()] = Math.max(0, Math.min(POOL_MAX, n)); }
    public void setAtp(int n) { atp = Math.max(0, Math.min(ATP_MAX, n)); setChanged(); }
    public int boundOxygen() { return boundOxygen; }
    public int kills() { return kills; }
    public int stage() { return stage; }

    /** Adds up to n units and returns how many fitted. */
    public int add(Metabolite m, int n) {
        int accepted = Math.min(n, POOL_MAX - get(m));
        set(m, get(m) + accepted);
        setChanged();
        return accepted;
    }

    public boolean spendAtp(int n) {
        if (atp < n) return false;
        setAtp(atp - n);
        return true;
    }

    public boolean isActive() { return getBlockState().getValue(CellBlock.ACTIVE); }

    public void setActive(boolean value) {
        if (level != null && isActive() != value) level.setBlock(worldPosition, getBlockState().setValue(CellBlock.ACTIVE, value), 3);
    }

    void tick() {
        // Staggered by position so large tissues do not all work on the same tick.
        if (level != null && Math.floorMod(level.getGameTime() + worldPosition.hashCode(), CYCLE_TICKS) == 0) cycle();
    }

    /** One second of cell life. Public so that tests can run it deterministically. */
    public void cycle() {
        if (!(level instanceof ServerLevel server)) return;
        exchangeWithSurroundings();
        diffuse();
        for (CellReaction r : kind().reactions()) if (!eventDriven(r)) run(r, 2);
        if (atp > 0) { atp--; starving = 0; } else starving++;
        if (starving > 60 && BioConfig.STARVATION_KILLS.get()) {
            server.destroyBlock(worldPosition, false);
            return;
        }
        setChanged();
        switch (kind()) {
            case RED_BLOOD_CELL -> loadHemoglobin();
            case GASTRIC_PARIETAL_CELL -> secreteAcid(server);
            case NEUTROPHIL, MACROPHAGE, HELPER_T_CELL, B_CELL, BACTERIUM -> ImmuneBehavior.act(this, server);
            default -> {}
        }
    }

    /** Phagocytes keep these reactions for the moment they engulf something. */
    private static boolean eventDriven(CellReaction r) {
        return r.id().equals("respiratory_burst") || r.id().equals("myeloperoxidase");
    }

    /** Runs a reaction up to max times and returns how often it ran. Never creates or loses molecules. */
    public int run(CellReaction r, int max) {
        int done = 0;
        while (done < max && allowed(r)) {
            r.in().forEach((m, n) -> set(m, get(m) - n));
            r.out().forEach((m, n) -> set(m, get(m) + n));
            atp += r.atp();
            done++;
        }
        if (done > 0) setChanged();
        return done;
    }

    private boolean allowed(CellReaction r) {
        // Red cells ferment even when oxygen is plentiful, because they have nothing else.
        if (r.anaerobic() && get(Metabolite.OXYGEN) >= 6) return false;
        // ATP switches its own production off (feedback inhibition of phosphofructokinase).
        if (r.atp() > 0 && atp + r.atp() > ATP_MAX || r.atp() < 0 && atp + r.atp() < 0 || atp < r.atpFloor()) return false;
        if (r.light() > 0 && light() < r.light()) return false;
        for (var e : r.onlyBelow().entrySet()) if (get(e.getKey()) >= e.getValue()) return false;
        for (var e : r.onlyAbove().entrySet()) if (get(e.getKey()) <= e.getValue()) return false;
        for (var e : r.in().entrySet()) if (get(e.getKey()) < e.getValue()) return false;
        for (var e : r.out().entrySet())
            if (get(e.getKey()) - r.in().getOrDefault(e.getKey(), 0) + e.getValue() > POOL_MAX) return false;
        return true;
    }

    private int light() {
        int best = 0;
        if (level != null) for (Direction d : Direction.values()) best = Math.max(best, level.getMaxLocalRawBrightness(worldPosition.relative(d)));
        return best;
    }

    private void exchangeWithSurroundings() {
        for (Direction d : Direction.values()) {
            BlockPos side = worldPosition.relative(d);
            if (level == null || !level.hasChunkAt(side)) continue;
            BlockState state = level.getBlockState(side);
            if (state.isAir()) {
                approach(Metabolite.OXYGEN, Physiology.AIR_OXYGEN, 4);
                // Waste CO2 leaves until it matches the air; a leaf that has used its CO2 up takes some back in.
                approach(Metabolite.CARBON_DIOXIDE, 8, 4);
            } else if (CellBlock.isPlasma(state)) {
                approach(Metabolite.GLUCOSE, 5, 1);      // blood glucose is about 5 mmol per litre
                approach(Metabolite.SALT, 32, 2);        // plasma is a dilute salt solution
                approach(Metabolite.WATER, 100, 8);
                approachDown(Metabolite.CARBON_DIOXIDE, 4, 2);
                approachDown(Metabolite.LACTATE, 1, 2);
                approachDown(Metabolite.UREA, 2, 2);
                // Little oxygen dissolves in plasma, which is why blood needs haemoglobin.
                if (get(Metabolite.OXYGEN) < 2) add(Metabolite.OXYGEN, 1);
            } else if (!state.getFluidState().isEmpty()) {
                approach(Metabolite.WATER, 100, 8);
            }
        }
    }

    private void approach(Metabolite m, int target, int step) {
        int gap = target - get(m);
        set(m, get(m) + Math.max(-step, Math.min(step, gap)));
    }

    private void approachDown(Metabolite m, int target, int step) { if (get(m) > target) approach(m, target, step); }

    /** Fick diffusion: a quarter of the difference moves down each gradient, conserving molecules. */
    private void diffuse() {
        for (Direction d : Direction.values()) {
            BlockPos side = worldPosition.relative(d);
            if (level == null || !level.hasChunkAt(side) || !(level.getBlockEntity(side) instanceof CellBlockEntity other)) continue;
            for (Metabolite m : METABOLITES) {
                int flow = m.diffuses ? (get(m) - other.get(m)) / 4 : 0;
                if (flow <= 0) continue;
                set(m, get(m) - other.add(m, flow));
            }
        }
    }

    /** Haemoglobin takes up or releases oxygen until it matches the saturation curve at the local pressure. */
    private void loadHemoglobin() {
        for (int i = 0; i < 24; i++) {
            int target = (int) Math.round(HEME_SITES * Physiology.hemoglobinSaturation(
                    Physiology.oxygenMmHg(get(Metabolite.OXYGEN)), get(Metabolite.CARBON_DIOXIDE)));
            if (boundOxygen < target && get(Metabolite.OXYGEN) > 0) { boundOxygen++; set(Metabolite.OXYGEN, get(Metabolite.OXYGEN) - 1); }
            else if (boundOxygen > target) { boundOxygen--; set(Metabolite.OXYGEN, get(Metabolite.OXYGEN) + 1); }
            else break;
        }
        setActive(boundOxygen * 2 >= HEME_SITES);
    }

    private void secreteAcid(ServerLevel server) {
        setActive(get(Metabolite.HYDROCHLORIC_ACID) > 0);
        if (get(Metabolite.HYDROCHLORIC_ACID) < 32) return;
        for (Direction d : Direction.values()) {
            BlockPos side = worldPosition.relative(d);
            if (d != Direction.UP && server.getBlockState(side).isAir()) {
                set(Metabolite.HYDROCHLORIC_ACID, get(Metabolite.HYDROCHLORIC_ACID) - 32);
                server.setBlock(side, BioFluids.GASTRIC_JUICE.block().get().defaultBlockState(), 3);
                return;
            }
        }
    }

    /** Scheduled tick of excitable cells: neurons fire and recover, muscle contracts while ATP lasts. */
    void stimulated() {
        if (!(level instanceof ServerLevel server)) return;
        Block block = getBlockState().getBlock();
        boolean signal = server.hasNeighborSignal(worldPosition);
        if (kind() == CellKind.MUSCLE_FIBER) {
            boolean contract = signal && spendAtp(2);
            setActive(contract);
            if (signal) server.scheduleTick(worldPosition, block, 10);
            return;
        }
        if (isActive()) {
            refractoryUntil = server.getGameTime() + 6;
            setActive(false);
            server.scheduleTick(worldPosition, block, 6);
        } else if (signal && server.getGameTime() >= refractoryUntil && spendAtp(1)) { // Na+/K+ pump cost of one spike
            setActive(true);
            server.scheduleTick(worldPosition, block, 4);
        } else if (signal) {
            server.scheduleTick(worldPosition, block, 20);
        }
    }

    /** Mitosis into the block next to the given face. Both daughters share the parent's molecules. */
    public Division divide(Direction direction) {
        CellKind kind = kind();
        if (!(level instanceof ServerLevel server) || !kind.divides || kind == CellKind.B_CELL && isActive()) return Division.DIFFERENTIATED_CELL;
        BlockPos target = worldPosition.relative(direction);
        if (!passable(server.getBlockState(target))) return Division.CONTACT_INHIBITED;
        if (atp < MITOSIS_ATP || get(Metabolite.GLUCOSE) < MITOSIS_GLUCOSE || get(Metabolite.AMINO_ACID) < MITOSIS_AMINO_ACID)
            return Division.STARVED;
        setAtp(atp - MITOSIS_ATP);
        Block daughter = kind == CellKind.STEM_CELL ? nicheFate(server, target) : getBlockState().getBlock();
        split(server, target, daughter);
        return Division.DIVIDED;
    }

    CellBlockEntity split(ServerLevel server, BlockPos target, Block daughter) {
        server.setBlock(target, CellBlock.suspendedIn(daughter.defaultBlockState().setValue(CellBlock.METABOLIZING, true), server.getBlockState(target)), 3);
        if (!(server.getBlockEntity(target) instanceof CellBlockEntity child)) return null;
        for (int i = 0; i < pools.length; i++) {
            child.pools[i] = pools[i] / 2;
            pools[i] -= child.pools[i];
        }
        child.atp = atp / 2;
        atp -= child.atp;
        child.generation = ++generation;
        child.setChanged();
        setChanged();
        return child;
    }

    /** Stem cells read their niche: the daughter takes on the tissue it touches, and marrow makes red cells. */
    private Block nicheFate(ServerLevel server, BlockPos target) {
        for (Direction d : Direction.values()) {
            BlockPos side = target.relative(d);
            if (side.equals(worldPosition)) continue;
            Block block = server.getBlockState(side).getBlock();
            if (block == BioBlocks.BONE_MATRIX.get()) return BioBlocks.cell(CellKind.RED_BLOOD_CELL);
            if (block instanceof CellBlock cell && cell.kind != CellKind.STEM_CELL && !cell.kind.organelle()
                    && cell.kind != CellKind.BACTERIUM && cell.kind != CellKind.YEAST_CELL && cell.kind != CellKind.PLANT_CELL)
                return block;
        }
        return getBlockState().getBlock();
    }

    static boolean passable(BlockState state) {
        return state.isAir() || state.getBlock() instanceof LiquidBlock || state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    /** Text for the metabolic probe. */
    public String readout() {
        StringJoiner text = new StringJoiner(", ");
        for (Metabolite m : METABOLITES) if (get(m) > 0) text.add(Formula.pretty(m.formula) + " " + get(m));
        return text.toString();
    }

    void copyStateFrom(CellBlockEntity other) {
        CompoundTag tag = new CompoundTag();
        other.saveAdditional(tag);
        load(tag);
        setChanged();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag stored = new CompoundTag();
        for (Metabolite m : METABOLITES) stored.putInt(m.id(), get(m));
        tag.put("Pools", stored);
        tag.putInt("ATP", atp);
        tag.putInt("BoundOxygen", boundOxygen);
        tag.putInt("Starving", starving);
        tag.putLong("RefractoryUntil", refractoryUntil);
        tag.putInt("Stage", stage);
        tag.putInt("Timer", timer);
        tag.putInt("Kills", kills);
        tag.putInt("Generation", generation);
        tag.put("Under", NbtUtils.writeBlockState(under));
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        CompoundTag stored = tag.getCompound("Pools");
        for (Metabolite m : METABOLITES) set(m, stored.getInt(m.id()));
        atp = Math.max(0, Math.min(ATP_MAX, tag.getInt("ATP")));
        boundOxygen = Math.max(0, Math.min(HEME_SITES, tag.getInt("BoundOxygen")));
        starving = tag.getInt("Starving");
        refractoryUntil = tag.getLong("RefractoryUntil");
        stage = tag.getInt("Stage");
        timer = tag.getInt("Timer");
        kills = tag.getInt("Kills");
        generation = tag.getInt("Generation");
        under = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("Under"));
    }
}
