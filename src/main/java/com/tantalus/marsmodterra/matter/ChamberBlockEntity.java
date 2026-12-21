package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
/** One fixed 1 kg water charge; no global simulation or offline tick debt. */
public final class ChamberBlockEntity extends BlockEntity {
    private boolean loaded;
    private double kelvin = 293.15, pascal = 101325;
    private String phase="liquid_water";
    private WaterPhaseModel.Preparation preparation=WaterPhaseModel.Preparation.EQUILIBRIUM;
    private int preset=-1;
    private static final double[][] PRESETS={{220,300e6},{250,300e6},{140,300e6},{250,500e6},
        {270,1.1e9},{300,3e9},{240,3e9},{60,101325},{150,101325},{80,101325},{2500,150e9}};
    public void nextPreset() {
        preset=(preset+1)%PRESETS.length;
        preparation=switch(preset) {
            case 7 -> WaterPhaseModel.Preparation.ORDERED;
            case 8 -> WaterPhaseModel.Preparation.CUBIC;
            case 9 -> WaterPhaseModel.Preparation.QUENCHED;
            default -> WaterPhaseModel.Preparation.EQUILIBRIUM;
        };
        conditions(PRESETS[preset][0],PRESETS[preset][1]);
    }
    public ChamberBlockEntity(BlockPos pos,BlockState state) { super(MatterContent.CHAMBER_ENTITY.get(),pos,state); }
    public boolean hasSample() { return loaded; }
    public double kelvin() { return kelvin; }
    public double pascal() { return pascal; }
    public String phase() { return phase; }
    public double conductivity() { return loaded && phase.equals("superionic_ice") ? 10000 : 0; }
    public void conditions(double k,double p) {
        WaterPhaseModel.validate(k,p); kelvin=k; pascal=p;
        phase=WaterPhaseModel.phase(k,p,phase,preparation); setChanged();
        if (level!=null) level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
    }
    public void insert() {
        if (loaded) throw new IllegalStateException("Chamber occupied");
        loaded=true; setChanged(); notifyOutput();
    }
    public ItemStack extract() {
        if (!loaded) return ItemStack.EMPTY;
        String ambient=WaterPhaseModel.phase(kelvin,101325,phase,preparation);
        loaded=false; setChanged(); notifyOutput();
        return new ItemStack(MatterContent.SAMPLES.get(ambient).get());
    }
    public ItemStack displaySample() {
        return loaded ? new ItemStack(MatterContent.SAMPLES.get(phase()).get()) : ItemStack.EMPTY;
    }
    private void notifyOutput() {
        if(level!=null) level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putBoolean("Loaded",loaded); tag.putDouble("Kelvin",kelvin);
        tag.putDouble("Pascal",pascal); tag.putInt("MatterSchema",1);
        tag.putString("Phase",phase); tag.putString("Preparation",preparation.name()); tag.putInt("Preset",preset);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag); loaded=tag.getBoolean("Loaded");
        try {
            WaterPhaseModel.validate(tag.getDouble("Kelvin"),tag.getDouble("Pascal"));
            kelvin=tag.getDouble("Kelvin"); pascal=tag.getDouble("Pascal");
        } catch (IllegalArgumentException e) { kelvin=293.15; pascal=101325; }
        try { preparation=WaterPhaseModel.Preparation.valueOf(tag.getString("Preparation")); }
        catch(IllegalArgumentException e) { preparation=WaterPhaseModel.Preparation.EQUILIBRIUM; }
        preset=Math.max(-1,Math.min(PRESETS.length-1,tag.getInt("Preset")));
        String old=tag.contains("Phase")?tag.getString("Phase"):"ice_ih";
        phase=WaterPhaseModel.phase(kelvin,pascal,old,preparation);
    }
}
