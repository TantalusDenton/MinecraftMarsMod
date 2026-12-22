package com.tantalus.biomod.content;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tantalus.biomod.Biomod;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import org.joml.Vector3f;

import java.util.function.Consumer;

/** Body fluids: blood plasma, gastric juice and the cytosol. */
public final class BioFluids {
    private BioFluids() {}

    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, Biomod.MODID);
    private static final DeferredRegister<net.minecraft.world.level.material.Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, Biomod.MODID);

    public record Holder(RegistryObject<FluidType> type, RegistryObject<FlowingFluid> source, RegistryObject<FlowingFluid> flowing,
                         RegistryObject<LiquidBlock> block, RegistryObject<Item> bucket) {}

    public static final Holder PLASMA = fluid("blood_plasma", 0xC8E8B85A, 1025, 1500, false);
    public static final Holder GASTRIC_JUICE = fluid("gastric_juice", 0xD0B6C94A, 1010, 1100, true);
    public static final Holder CYTOSOL = fluid("cytosol", 0xB08FD6DC, 1030, 2500, false);

    private static Holder fluid(String name, int tint, int density, int viscosity, boolean acid) {
        RegistryObject<FluidType> type = TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("block.biomod." + name).density(density).viscosity(viscosity).supportsBoating(true)) {
            @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    @Override public ResourceLocation getStillTexture() { return new ResourceLocation("block/water_still"); }
                    @Override public ResourceLocation getFlowingTexture() { return new ResourceLocation("block/water_flow"); }
                    @Override public int getTintColor() { return tint; }
                    @Override public Vector3f modifyFogColor(Camera camera, float partial, ClientLevel level, int distance, float darken, Vector3f color) {
                        return new Vector3f((tint >> 16 & 255) / 330f, (tint >> 8 & 255) / 330f, (tint & 255) / 330f);
                    }
                    @Override public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float distance, float partial, float near, float far, FogShape shape) {
                        RenderSystem.setShaderFogStart(2);
                        RenderSystem.setShaderFogEnd(36);
                    }
                });
            }
        });
        // The four parts refer to each other, so they are looked up late through this array.
        Holder[] self = new Holder[1];
        ForgeFlowingFluid.Properties properties = new ForgeFlowingFluid.Properties(type, () -> self[0].source().get(), () -> self[0].flowing().get())
                .block(() -> self[0].block().get()).bucket(() -> self[0].bucket().get());
        RegistryObject<FlowingFluid> source = FLUIDS.register(name, () -> new ForgeFlowingFluid.Source(properties));
        RegistryObject<FlowingFluid> flowing = FLUIDS.register(name + "_flowing", () -> new ForgeFlowingFluid.Flowing(properties));
        RegistryObject<LiquidBlock> block = Biomod.BLOCKS.register(name, () -> new LiquidBlock(source, BlockBehaviour.Properties.copy(Blocks.WATER).mapColor(MapColor.COLOR_YELLOW)) {
            @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
                super.entityInside(state, level, pos, entity);
                // Hydrochloric acid at about pH 1.5.
                if (acid && !level.isClientSide && entity instanceof LivingEntity) entity.hurt(level.damageSources().generic(), 1);
            }
        });
        RegistryObject<Item> bucket = Biomod.ITEMS.register(name + "_bucket",
                () -> new BucketItem(source, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        return self[0] = new Holder(type, source, flowing, block, bucket);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }
}
