package com.tantalus.marsmodterra.matter;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import java.util.List;
/** The item is a powered vacuum transfer vessel, never freely exposed solid antimatter. */
public final class AntimatterCapsuleItem extends Item {
    private final AntimatterPhysics.Species species;
    public AntimatterCapsuleItem(AntimatterPhysics.Species species) {
        super(new Properties().stacksTo(1)); this.species=species;
    }
    public AntimatterPhysics.Species species() { return species; }
    public long particles(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains("Particles")
                ? AntimatterPhysics.count(stack.getTag().getLong("Particles")) : AntimatterConfig.DEFAULT_PARTICLES.get();
    }
    public static long clock(ServerLevel level) { return level.getServer().overworld().getGameTime(); }
    /** Returns false after support expires. Clear the charge BEFORE any effects. */
    public boolean settle(ItemStack stack,ServerLevel level,net.minecraft.core.BlockPos pos) {
        if(particles(stack)==0) return false;
        var tag=stack.getOrCreateTag(); long now=clock(level);
        if(!tag.contains("SupportUntil")) {
            tag.putLong("SupportUntil",now+AntimatterConfig.CAPSULE_TICKS.get());
            tag.putLong("Particles",particles(stack));
        }
        if(now>=tag.getLong("SupportUntil")) {
            wallContact(stack,level,pos,false); return false;
        }
        return true;
    }
    public void wallContact(ItemStack stack,ServerLevel level,net.minecraft.core.BlockPos pos,boolean contactBlock) {
        long n=particles(stack); stack.getOrCreateTag().putLong("Particles",0);
        var result=AntimatterPhysics.contact(species,n,species.counterpart,n);
        var tag=stack.getOrCreateTag();
        tag.putDouble("ReleasedJ",result.releasedJ()); tag.putDouble("ConsumedOrdinaryKg",result.ordinaryMatterKg());
        AntimatterEffects.apply(level,pos,result,contactBlock);
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity holder,int slot,boolean selected) {
        if(level instanceof ServerLevel server && level.getGameTime()%20==0) settle(stack,server,holder.blockPosition());
    }
    @Override public boolean onEntityItemUpdate(ItemStack stack,ItemEntity entity) {
        if(entity.level() instanceof ServerLevel server && server.getGameTime()%20==0)
            settle(stack,server,entity.blockPosition());
        return false;
    }
    @Override public void onDestroyed(ItemEntity entity,net.minecraft.world.damagesource.DamageSource source) {
        if(entity.level() instanceof ServerLevel server) wallContact(entity.getItem(),server,entity.blockPosition(),false);
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if(!(context.getLevel() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        var pos=context.getClickedPos(); var stack=context.getItemInHand();
        if(!settle(stack,server,pos)) return InteractionResult.CONSUME;
        if(server.getBlockEntity(pos) instanceof AntimatterTrapBlockEntity trap) {
            if(trap.insert(species,particles(stack))) stack.getOrCreateTag().putLong("Particles",0);
        } else if(context.getPlayer()!=null && context.getPlayer().isShiftKeyDown()
                && server.getBlockState(pos).isSolid()) {
            var player=context.getPlayer();
            boolean permitted=AntimatterConfig.BLOCK_DAMAGE.get() && player.mayBuild()
                    && !server.getServer().isUnderSpawnProtection(server,pos,player)
                    && !net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                        new net.minecraftforge.event.level.BlockEvent.BreakEvent(server,pos,server.getBlockState(pos),player));
            wallContact(stack,server,pos,permitted);
        }
        if(context.getPlayer()!=null) context.getPlayer().displayClientMessage(Component.literal(
                "Capsule charge: "+particles(stack)+"; shift-use on a solid block exposes charge to contact."),false);
        return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag) {
        lines.add(Component.literal("EXPERIMENTALLY_ESTABLISHED • "+species));
        lines.add(Component.literal("Positive mass: "+species.massKg+" kg/particle; charge "+species.chargeE+" e"));
        lines.add(Component.literal("Finite supported vacuum capsule; "+particles(stack)+" antiparticles"));
        lines.add(Component.literal(species==AntimatterPhysics.Species.ANTIHYDROGEN
                ?"Neutral magnetic-minimum trap and ≤0.5 K required":"Charged-particle electromagnetic trap required"));
        lines.add(Component.literal("Support expires after "+AntimatterConfig.CAPSULE_TICKS.get()+" server ticks; no material contact while contained"));
        if(stack.hasTag()) lines.add(Component.literal("Recorded release: "+stack.getTag().getDouble("ReleasedJ")+" J"));
    }
}
