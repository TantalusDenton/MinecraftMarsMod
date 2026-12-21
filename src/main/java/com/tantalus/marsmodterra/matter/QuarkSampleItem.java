package com.tantalus.marsmodterra.matter;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import java.util.List;
/** A time-expanded supported experimental charge, not a stable free-standing substance. */
public final class QuarkSampleItem extends Item {
    private final QuarkMatterModel.Kind kind;
    public QuarkSampleItem(QuarkMatterModel.Kind kind) { super(new Properties().stacksTo(1)); this.kind=kind; }
    public QuarkMatterModel.Kind kind() { return kind; }
    public long baryons(ItemStack stack) {
        return QuarkMatterModel.baryons(kind,stack.hasTag() && stack.getTag().contains("Baryons")
            ?stack.getTag().getLong("Baryons"):QuarkMatterModel.get(kind).maximumBaryons());
    }
    public boolean hadronized(ItemStack stack) { return stack.hasTag() && stack.getTag().getBoolean("Hadronized"); }
    public boolean settle(ItemStack stack,ServerLevel level) {
        var tag=stack.getOrCreateTag();
        if(!tag.contains("Deadline")) {
            tag.putLong("Baryons",baryons(stack));
            tag.putLong("Deadline",AntimatterCapsuleItem.clock(level)+QuarkMatterConfig.lifetime(kind));
        }
        if(baryons(stack)==0 || hadronized(stack)) return false;
        if(AntimatterCapsuleItem.clock(level)>=tag.getLong("Deadline")) {
            tag.putBoolean("Hadronized",true);
            tag.putString("Outcome","Finite hadronic residue; no world conversion");
            return false;
        }
        return true;
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity entity,int slot,boolean selected) {
        if(level instanceof ServerLevel server) settle(stack,server);
    }
    @Override public boolean onEntityItemUpdate(ItemStack stack,ItemEntity entity) {
        if(entity.level() instanceof ServerLevel server) settle(stack,server);
        return false;
    }
    @Override public void onDestroyed(ItemEntity entity,net.minecraft.world.damagesource.DamageSource source) {
        entity.getItem().getOrCreateTag().putBoolean("Hadronized",true);
    }
    @Override public Component getName(ItemStack stack) {
        return hadronized(stack)?Component.translatable("item.marsmodterra.hadronic_residue"):super.getName(stack);
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if(!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var stack=context.getItemInHand(); boolean active=settle(stack,level);
        if(level.getBlockEntity(context.getClickedPos()) instanceof QuarkChamberBlockEntity chamber) {
            if(active && chamber.insert(kind,baryons(stack),stack.getTag().getLong("Deadline")))
                stack.getOrCreateTag().putLong("Baryons",0);
        } else if(context.getPlayer()!=null && context.getPlayer().isShiftKeyDown()) {
            // Deliberate loss of specialized containment: no block transformations.
            stack.getOrCreateTag().putBoolean("Hadronized",true);
        }
        if(context.getPlayer()!=null) context.getPlayer().displayClientMessage(Component.literal(
                baryons(stack)+" baryon equivalents | "+(hadronized(stack)?"hadronic residue":"supported transient "+kind)),false);
        return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        var d=QuarkMatterModel.get(kind);
        lines.add(Component.literal(d.evidence()+" • "+kind));
        lines.add(Component.literal(d.composition()));
        lines.add(Component.literal("Baryon budget: "+baryons(stack)+"; mass proxy "+QuarkMatterModel.massKg(baryons(stack))+" kg"));
        lines.add(Component.literal("Measured density and half-life unknown; see science ledger"));
        lines.add(Component.literal("Support/model lifetime "+QuarkMatterConfig.lifetime(kind)+" ticks; deadline never resets on transfer"));
        lines.add(Component.literal(kind==QuarkMatterModel.Kind.QUARK_GLUON_PLASMA
                ?"Real collision QGP: order 10^-23 s; sample is time-expanded"
                :"Strange-matter absolute stability is an open hypothesis"));
    }
}
