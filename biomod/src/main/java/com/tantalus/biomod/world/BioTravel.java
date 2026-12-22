package com.tantalus.biomod.world;

import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.content.BioBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Moving players between normal size and the microscopic worlds, and keeping those worlds free of vanilla mobs. */
public final class BioTravel {
    public static final ResourceKey<Level> BODY = ResourceKey.create(Registries.DIMENSION, Biomod.id("body"));
    public static final ResourceKey<Level> CELL = ResourceKey.create(Registries.DIMENSION, Biomod.id("cell"));
    /** Biomes at body temperature and without vanilla mob spawns. Datapack worlds join by adding their biomes. */
    public static final TagKey<Biome> MICROSCOPIC = TagKey.create(Registries.BIOME, Biomod.id("microscopic"));
    public static final TagKey<Item> BODY_SAMPLES = TagKey.create(Registries.ITEM, Biomod.id("body_samples"));
    public static final TagKey<Item> CELL_SAMPLES = TagKey.create(Registries.ITEM, Biomod.id("cell_samples"));
    private static final String RETURN = "BiomodReturn", ARRIVED = "BiomodArrived";

    private BioTravel() {}

    public static void register() { MinecraftForge.EVENT_BUS.register(BioTravel.class); }

    public static boolean isBiomodWorld(Level level, BlockPos pos) { return level.getBiome(pos).is(MICROSCOPIC); }

    static boolean isMicroscopicDimension(Level level) {
        return level.dimension() != Level.OVERWORLD && isBiomodWorld(level, BlockPos.containing(0, 80, 0));
    }

    public static boolean enter(ServerPlayer player, ResourceKey<Level> key) {
        ServerLevel level = player.server.getLevel(key);
        if (level == null) return false;
        if (!isMicroscopicDimension(player.level())) {
            CompoundTag from = new CompoundTag();
            from.putString("Level", player.level().dimension().location().toString());
            from.putDouble("X", player.getX());
            from.putDouble("Y", player.getY());
            from.putDouble("Z", player.getZ());
            persisted(player).put(RETURN, from);
        }
        arrive(player, level);
        return true;
    }

    public static void home(ServerPlayer player) {
        CompoundTag from = persisted(player).getCompound(RETURN);
        ServerLevel level = from.isEmpty() ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(from.getString("Level"))));
        if (level != null) {
            player.teleportTo(level, from.getDouble("X"), from.getDouble("Y"), from.getDouble("Z"), player.getYRot(), player.getXRot());
        } else {
            BlockPos spawn = player.server.overworld().getSharedSpawnPos();
            player.teleportTo(player.server.overworld(), spawn.getX() + .5, spawn.getY(), spawn.getZ() + .5, 0, 0);
        }
    }

    /** Persistent player data survives death, so nobody is stranded. */
    private static CompoundTag persisted(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static void arrive(ServerPlayer player, ServerLevel level) {
        BlockPos at = safeSpot(level);
        player.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, player.getYRot(), 0);
    }

    /** Looks for an open, dry place with a floor near the origin, and hollows one out when there is none. */
    public static BlockPos safeSpot(ServerLevel level) {
        int top = Math.min(level.getMaxBuildHeight() - 10, 140), bottom = level.getMinBuildHeight() + 8;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int ring = 0; ring <= 5; ring++) for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
            int air = 0;
            for (int y = top; y > bottom; y--) {
                BlockState state = level.getBlockState(p.set(x * 8, y, z * 8));
                if (state.isAir()) { air++; continue; }
                if (air >= 3 && air < 60 && state.isFaceSturdy(level, p, Direction.UP)) return p.above().immutable();
                air = 0;
            }
        }
        BlockPos center = new BlockPos(0, 80, 0);
        for (BlockPos q : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 3, 3)))
            level.setBlock(q, (q.getY() < 80 ? BioBlocks.COLLAGEN_MATRIX.get() : Blocks.AIR).defaultBlockState(), 2);
        return center;
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == Level.OVERWORLD
                && isBiomodWorld(player.level(), player.blockPosition()) && !persisted(player).getBoolean(ARRIVED)) {
            persisted(player).putBoolean(ARRIVED, true);
            arrive(player, player.serverLevel());
        }
    }

    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getRespawnPosition() == null
                && player.level().dimension() == Level.OVERWORLD && isBiomodWorld(player.level(), player.blockPosition()))
            arrive(player, player.serverLevel());
    }

    @SubscribeEvent public static void spawn(MobSpawnEvent.SpawnPlacementCheck event) {
        if (isBiomodWorld(event.getLevel().getLevel(), event.getPos())) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent public static void finalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Mob mob = event.getEntity();
        // Mobs a player deliberately brings along stay; natural and spawner mobs do not belong at this scale.
        switch (event.getSpawnType()) {
            case NATURAL, CHUNK_GENERATION, PATROL, STRUCTURE, SPAWNER -> {
                if (event.getLevel().getBiome(mob.blockPosition()).is(MICROSCOPIC)) event.setSpawnCancelled(true);
            }
            default -> {}
        }
    }

    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("biomod").requires(s -> s.hasPermission(2))
                .then(Commands.literal("body").executes(c -> go(c.getSource(), BODY)))
                .then(Commands.literal("cell").executes(c -> go(c.getSource(), CELL)))
                .then(Commands.literal("home").executes(c -> { home(c.getSource().getPlayerOrException()); return 1; })));
    }

    private static int go(CommandSourceStack source, ResourceKey<Level> key) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return enter(source.getPlayerOrException(), key) ? 1 : 0;
    }
}
