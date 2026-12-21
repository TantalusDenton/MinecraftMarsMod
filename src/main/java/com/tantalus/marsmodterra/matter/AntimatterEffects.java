package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
/** One finite event: no explosion, fire, tick debt, or secondary-reaction scheduling. */
public final class AntimatterEffects {
    public static void apply(ServerLevel level,BlockPos pos,AntimatterPhysics.Reaction reaction,boolean contactBlock) {
        if(reaction.pairs()==0) return;
        int particles=Math.min(24,Math.max(1,(int)Math.ceil(Math.log1p(reaction.releasedJ()))));
        level.sendParticles(ParticleTypes.FLASH,pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5,1,0,0,0,0);
        level.sendParticles(ParticleTypes.SMOKE,pos.getX()+0.5,pos.getY()+0.7,pos.getZ()+0.5,particles,.3,.3,.3,.01);
        if(AntimatterConfig.ENTITY_DAMAGE.get()) {
            float damage=(float)Math.min(AntimatterConfig.MAX_DAMAGE.get(),reaction.depositedJ()/1000);
            if(damage>0) {
                int affected=0;
                for(var entity:level.getEntitiesOfClass(LivingEntity.class,new AABB(pos).inflate(3))) {
                    if(affected++>=16) break;
                    entity.hurt(level.damageSources().magic(),damage);
                }
            }
        }
        if(contactBlock && AntimatterConfig.BLOCK_DAMAGE.get() && reaction.depositedJ()>=1000
                && level.getBlockEntity(pos)==null
                && level.getBlockState(pos).getDestroySpeed(level,pos)>=0
                && level.getBlockState(pos).isSolid())
            level.destroyBlock(pos,false);
    }
    private AntimatterEffects() {}
}
