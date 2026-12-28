package com.huwng.alterna.entity.crab;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.entity.ModEntities;
import com.huwng.alterna.worldgen.FungiteBay;
import com.huwng.alterna.worldgen.LichenSavanna;
import com.huwng.alterna.worldgen.RimstoneGrove;
import com.huwng.alterna.worldgen.sea.SeaZone;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Puts the crabs where they belong. The game's own spawning looks for the surface or for fish in open water, so it never
 * finds the floor of a flooded cave a thousand blocks down; this looks for ground around each player instead.
 */
@EventBusSubscriber(modid = Alterna.MODID)
public final class CrabSpawner {
    private static final int EVERY = 80, NEAREST = 26, FARTHEST = 62;

    /** The other animals of the rift that live on some particular ground are in here as well.
     *  @param chance for each spot looked at; there are some 150 of those a minute, so a killed Rimeclaw is replaced after a few minutes
     *  @param most of its kind at a time within 72 blocks, in every one of the places  @param wet how deep the water over it has to be; 0: dry ground, -1: on the surface */
    private record Home(Supplier<? extends EntityType<? extends Mob>> crab, float chance, int most, int group, int wet, List<ResourceKey<Biome>> places) {}

    /** The open floor of the deep sea, and the caves with fire in them. */
    private static final List<ResourceKey<Biome>> FLOOR = List.of(SeaZone.KELP_FOREST.biome, SeaZone.SEAGRASS_MEADOW.biome, SeaZone.PLATE_REEF.biome, SeaZone.TUBE_FLATS.biome, SeaZone.CANOPRA_FOREST.biome),
            HOT_CAVES = List.of(SeaZone.EMBER_RIFT.biome, SeaZone.SMOKER_FIELDS.biome);

    /** Marblebacks and Stiltcrabs are few all over the sea floor and many in the one place they like best. */
    private static final List<Home> HOMES = List.of(
            new Home(ModEntities.MARBLEBACK, 0.035F, 4, 1, 3, List.of(SeaZone.PLATE_REEF.biome)),
            new Home(ModEntities.STILTCRAB, 0.05F, 5, 2, 8, List.of(SeaZone.SEAGRASS_MEADOW.biome)),
            new Home(ModEntities.RIMECLAW, 0.006F, 1, 1, 6, FLOOR),
            new Home(ModEntities.RIMECLAW, 0.008F, 1, 1, 6, List.of(SeaZone.LEVIATHAN_GRAVE.biome)),
            new Home(ModEntities.MARBLEBACK, 0.004F, 1, 1, 3, List.of(SeaZone.KELP_FOREST.biome, SeaZone.SEAGRASS_MEADOW.biome, SeaZone.TUBE_FLATS.biome, SeaZone.CANOPRA_FOREST.biome)),
            new Home(ModEntities.STILTCRAB, 0.012F, 2, 1, 8, List.of(SeaZone.KELP_FOREST.biome, SeaZone.PLATE_REEF.biome, SeaZone.TUBE_FLATS.biome, SeaZone.CANOPRA_FOREST.biome)),
            new Home(ModEntities.SILKMAW, 0.02F, 2, 1, 6, FLOOR),
            new Home(ModEntities.STONELODGER, 0.02F, 2, 1, 4, HOT_CAVES),
            new Home(ModEntities.CINDERHUSK, 0.03F, 3, 2, 3, HOT_CAVES),
            new Home(ModEntities.FRONDLING, 0.04F, 3, 2, 5, List.of(SeaZone.JADE_GROTTO.biome)),
            new Home(ModEntities.HERMIT_CRAB, 0.05F, 6, 3, 0, List.of(FungiteBay.BIOME, RimstoneGrove.BIOME)),
            new Home(ModEntities.RIMECLAW, 0.015F, 2, 1, 4, List.of(com.huwng.alterna.worldgen.FrostlaceShelf.BIOME)),
            new Home(ModEntities.GRASSHOPPER, 0.08F, 9, 4, 0, List.of(LichenSavanna.BIOME, RimstoneGrove.BIOME, FungiteBay.BIOME)),
            new Home(ModEntities.GIANT_GRASSHOPPER, 0.03F, 3, 2, 0, List.of(LichenSavanna.BIOME, RimstoneGrove.BIOME)),
            new Home(ModEntities.WATER_STRIDER, 0.05F, 4, 2, -1, List.of(RimstoneGrove.BIOME, FungiteBay.BIOME)),
            new Home(ModEntities.LOBSTER, 0.05F, 5, 2, 3, List.of(FungiteBay.BIOME, SeaZone.KELP_FOREST.biome)));

    private CrabSpawner() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % EVERY != 41) return;
        if (!level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        RandomSource r = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.getY() > FungiteBay.WATER_Y + 160) continue;
            for (int tries = 0; tries < 10; tries++) {
                BlockPos at = ground(level, player.position(), r);
                if (at != null && settle(level, at, r)) break;
            }
        }
    }

    /** Free block over solid ground somewhere around, roughly at the same height. */
    private static @Nullable BlockPos ground(ServerLevel level, Vec3 player, RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2.0, d = Mth.lerp(r.nextDouble(), NEAREST, FARTHEST);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(player.x + Math.sin(a) * d, player.y + 24 - r.nextInt(20), player.z + Math.cos(a) * d);
        if (!level.isPositionEntityTicking(p)) return null;
        boolean open = false;
        for (int i = 0; i < 64; i++, p.move(Direction.DOWN)) {
            BlockState s = level.getBlockState(p);
            boolean free = s.getCollisionShape(level, p).isEmpty();
            if (open && !free) return s.isFaceSturdy(level, p, Direction.UP) ? p.above() : null;
            open = free;
        }
        return null;
    }

    /** The air right over the water that stands on this ground, or null. */
    private static @Nullable BlockPos surface(ServerLevel level, BlockPos floor) {
        BlockPos.MutableBlockPos p = floor.mutable();
        for (int i = 0; i < 24 && level.getFluidState(p).is(FluidTags.WATER); i++) p.move(Direction.UP);
        return p.getY() > floor.getY() && level.getBlockState(p).isAir() ? p.immutable() : null;
    }

    /** One or two little ones beside it. */
    private static void bringYoung(ServerLevel level, CrabEntity parent, EntityType<? extends Mob> type, RandomSource r) {
        for (int i = 1 + r.nextInt(2); i > 0; i--) {
            double a = r.nextDouble() * Math.PI * 2.0, d = parent.getBbWidth() * 0.5 + 1.2;
            if (!(type.create(level, EntitySpawnReason.NATURAL) instanceof CrabEntity child)) return;
            child.setBaby(true);
            child.snapTo(parent.getX() + Math.sin(a) * d, parent.getY() + 0.1, parent.getZ() + Math.cos(a) * d, r.nextFloat() * 360.0F, 0.0F);
            if (level.noCollision(child)) level.addFreshEntity(child);
        }
    }

    private static boolean settle(ServerLevel level, BlockPos floor, RandomSource r) {
        for (Home home : HOMES) {
            BlockPos at = home.wet < 0 ? surface(level, floor) : floor;
            if (at == null) continue;
            Holder<Biome> biome = level.getBiome(at);
            if (home.places.stream().noneMatch(biome::is) || r.nextFloat() >= home.chance) continue;
            EntityType<? extends Mob> type = home.crab.get();
            if (level.getDifficulty() == Difficulty.PEACEFUL && !type.isAllowedInPeaceful()) continue;
            if (home.wet >= 0 && (home.wet == 0 ? !level.getFluidState(at).isEmpty() : !level.getFluidState(at).is(FluidTags.WATER) || !level.getFluidState(at.above(home.wet)).is(FluidTags.WATER))) continue;
            // by class, not by type: by type the extra hitboxes of a crab are handed over too, and those are no crabs
            if (level.getEntitiesOfClass(Mob.class, new AABB(at).inflate(72.0, 40.0, 72.0), e -> e.getType() == type && !e.isBaby()).size() >= home.most) continue;
            boolean any = false;
            for (int i = home.group > 1 ? 1 + r.nextInt(home.group) : 1; i > 0; i--) {
                BlockPos p = i == 1 ? at : at.offset(r.nextInt(7) - 3, 0, r.nextInt(7) - 3);
                double x = p.getX() + 0.5, z = p.getZ() + 0.5;
                if (home.wet < 0 ? !level.getFluidState(p.below()).is(FluidTags.WATER) : level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) continue;
                // on rough ground there is seldom room right down there: it may come in a little higher and sink
                int up = 0;
                while (up < 3 && !level.noCollision(type.getSpawnAABB(x, p.getY() + up + 0.01, z))) up++;
                if (up == 3 || home.wet <= 0 && up > 0) continue;
                Mob crab = type.create(level, EntitySpawnReason.NATURAL);
                if (crab == null) return any;
                crab.snapTo(x, p.getY() + up, z, r.nextFloat() * 360.0F, 0.0F);
                crab.finalizeSpawn(level, level.getCurrentDifficultyAt(p), EntitySpawnReason.NATURAL, null);
                if (crab instanceof RimeclawEntity || crab instanceof StonelodgerEntity) ((CrabEntity) crab).setHidden(true);
                any |= level.addFreshEntity(crab);
                if (crab instanceof CrabEntity parent && parent.young() != null && r.nextFloat() < 0.4F) bringYoung(level, parent, type, r);
            }
            return any;
        }
        return false;
    }
}
