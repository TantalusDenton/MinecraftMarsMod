package com.tantalus.marsmodterra.matter;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import java.util.List;
public final class IsotopeSampleItem extends Item {
    public static final long DEFAULT_ATOMS=1_000_000_000_000L;
    public static final double TICKS_PER_YEAR=24000;
    private final IsotopeDefinition isotope;
    public IsotopeSampleItem(IsotopeDefinition isotope) { super(new Properties().stacksTo(1)); this.isotope=isotope; }
    public IsotopeDefinition definition() { return isotope; }
    public static long atoms(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains("Atoms")
            ? Math.max(0,Math.min(DEFAULT_ATOMS,stack.getTag().getLong("Atoms"))) : DEFAULT_ATOMS;
    }
    public static double age(ItemStack stack) {
        double a=stack.hasTag()?stack.getTag().getDouble("AgeYears"):0;
        return Double.isFinite(a)?Math.max(0,a):0;
    }
    public static void update(ItemStack stack,long now) {
        var tag=stack.getOrCreateTag();
        if(tag.contains("LastTick")) {
            long elapsed=now>=tag.getLong("LastTick")?now-tag.getLong("LastTick"):0;
            if(elapsed>0) tag.putDouble("AgeYears",age(stack)+elapsed/TICKS_PER_YEAR);
        }
        tag.putLong("LastTick",now);
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity entity,int slot,boolean selected) {
        if(!level.isClientSide && level.getGameTime()%20==0)
            update(stack,level.getServer().overworld().getGameTime());
    }
    public Component analysis(ItemStack stack) {
        double fraction=isotope.remaining(age(stack));
        return Component.literal(String.format(java.util.Locale.ROOT,
            "%s | Z=%d N=%d | %.9f Da | parent %.9g atoms | daughter %s: %.9g | %s",
            isotope.id(),isotope.protons(),isotope.neutrons(),isotope.atomicMassDa(),
            atoms(stack)*fraction,isotope.stable()?"none":isotope.daughter(),atoms(stack)*(1-fraction),
            isotope.stable()?"stable/nonradioactive":isotope.radiation()));
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        lines.add(Component.literal("EXPERIMENTALLY_ESTABLISHED • "+isotope.element()));
        lines.add(Component.literal(isotope.protons()+" protons, "+isotope.neutrons()+" neutrons; "+isotope.atomicMassDa()+" Da (atomic mass)"));
        lines.add(Component.literal(isotope.stable()?"Stable, nonradioactive":"Half-life: "+isotope.halfLifeYears()+" real years; "+isotope.radiation()+" → "+isotope.daughter()));
        lines.add(Component.literal("Sealed "+atoms(stack)+"-atom cell; simulated age "+age(stack)+" years"));
        lines.add(Component.literal("Scaling: 24000 game ticks = 1 simulated year; use analyzer for composition"));
    }
}
