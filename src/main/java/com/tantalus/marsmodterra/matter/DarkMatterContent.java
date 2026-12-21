package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
public final class DarkMatterContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,MarsModTerra.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<EntityType<DarkMatterCloud>> CLOUD=ENTITIES.register("dark_matter_cloud",
        ()->EntityType.Builder.<DarkMatterCloud>of(DarkMatterCloud::new,MobCategory.MISC).sized(.1f,.1f)
            .fireImmune().clientTrackingRange(6).updateInterval(100).build("marsmodterra:dark_matter_cloud"));
    public static final RegistryObject<Block> DETECTOR=MarsModTerra.BLOCKS.register("dark_matter_detector",
        ()->new DarkMatterDetectorBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(4)));
    public static final RegistryObject<Item> DETECTOR_ITEM=MarsModTerra.ITEMS.register("dark_matter_detector",
        ()->new BlockItem(DETECTOR.get(),new Item.Properties()) {
            @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,
                    java.util.List<Component> lines,TooltipFlag flag) {
                lines.add(Component.literal("SPECULATIVE candidate detector; bounded Newtonian demonstration"));
                lines.add(Component.literal("Redstone: charge; empty hand: measure; shift-empty: toggle"));
            }
        });
    public static final RegistryObject<BlockEntityType<DarkMatterDetectorBlockEntity>> DETECTOR_ENTITY=BLOCK_ENTITIES.register(
        "dark_matter_detector",()->BlockEntityType.Builder.of(DarkMatterDetectorBlockEntity::new,DETECTOR.get()).build(null));
    public static final RegistryObject<Item> CALIBRATION_CARD=MarsModTerra.ITEMS.register("dark_matter_calibration_card",
        ()->new Item(new Item.Properties().stacksTo(1)) {
            @Override public InteractionResult useOn(UseOnContext context) {
                if(!(context.getLevel() instanceof net.minecraft.server.level.ServerLevel server)) return InteractionResult.SUCCESS;
                var player=context.getPlayer();
                if(!context.getItemInHand().is(this)) return InteractionResult.FAIL;
                if(player==null || !player.mayBuild()) {
                    return InteractionResult.FAIL;
                }
                var pos=context.getClickedPos().relative(context.getClickedFace());
                if(server.getServer().isUnderSpawnProtection(server,pos,player) || !player.mayUseItemAt(pos,context.getClickedFace(),context.getItemInHand())) return InteractionResult.FAIL;
                if(server.getEntitiesOfClass(DarkMatterCloud.class,new AABB(pos).inflate(8)).size()>=4) return InteractionResult.FAIL;
                var cloud=CLOUD.get().create(server);
                if(cloud==null) return InteractionResult.FAIL;
                cloud.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
                cloud.initialize(DarkMatterConfig.MASS.get(),AntimatterCapsuleItem.clock(server)+DarkMatterConfig.LIFETIME.get());
                server.addFreshEntity(cloud);
                if(!player.isCreative()) context.getItemInHand().shrink(1);
                player.displayClientMessage(Component.literal("SPECULATIVE calibration cloud initialized; invisible, non-colliding, finite lifetime."),false);
                return InteractionResult.CONSUME;
            }
            @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,
                    java.util.List<Component> lines,TooltipFlag flag) {
                lines.add(Component.literal("SPECULATIVE • "+DarkMatterModel.CANDIDATE.id()));
                lines.add(Component.literal("Survival calibration control; consumed on use, not matter in a bottle"));
                lines.add(Component.literal("Neutral, nonluminous, chemically inert; particle mass and density unknown"));
            }
        });
    public static void register(IEventBus bus) {
        ENTITIES.register(bus); BLOCK_ENTITIES.register(bus);
    }
    public static void display(CreativeModeTab.Output out) { out.accept(DETECTOR_ITEM.get()); out.accept(CALIBRATION_CARD.get()); }
    private DarkMatterContent() {}
}
