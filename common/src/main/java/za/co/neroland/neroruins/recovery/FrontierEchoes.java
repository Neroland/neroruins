package za.co.neroland.neroruins.recovery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import za.co.neroland.neroruins.expedition.Bearing;
import za.co.neroland.neroruins.registry.ModItems;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity;
import za.co.neroland.neroruins.vault.VaultCacheBlockEntity.GalleryRole;
import za.co.neroland.neroruins.vault.VaultInventoryPlan;

/** A bounded, server-driven scene. It neither places blocks nor spawns persistent entities. */
public final class FrontierEchoes {
    private static final String KEY = "message.neroruins.echo.";
    private static final int STEP_TICKS = 8;
    private static final int IDLE_TICKS = 20 * 90;
    private static final int[] FEET = {-1, 1};
    private static final int VIEW_RADIUS = EchoSequence.MAX_STEPS + 3;

    private FrontierEchoes() { }

    /** Session belongs to the loaded vault, never NBT; the only saved field is the site's claimed flag. */
    public static final class Session {
        private final List<EchoSequence.Tile> route;
        private final long start;
        private long lastAdvance;
        private int subtitle = -1;
        private int nextPrint;
        private int extraction;
        private boolean trail;

        private Session(List<EchoSequence.Tile> route, long start) {
            this.route = route;
            this.start = start;
            this.lastAdvance = start;
        }
    }

    public static void start(ServerPlayer player, ServerLevel level, VaultCacheBlockEntity cache) {
        if (cache.echoSession() != null) {
            show(player, "running");
            return;
        }
        BlockPos origin = cache.getBlockPos();
        var path = EchoSequence.route(tile -> floor(level, at(origin, tile)));
        if (path.isEmpty()) {
            show(player, "blocked");
            return;
        }
        cache.echoSession(new Session(path, level.getGameTime()));
        level.playSound(null, origin, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.55F, 1.35F);
        show(player, "start");
    }

    public static void tick(ServerLevel level, BlockPos origin, VaultCacheBlockEntity cache) {
        Session scene = cache.echoSession();
        if (scene == null) return;
        long now = level.getGameTime();
        if (Math.floorMod(now - scene.start, STEP_TICKS) != 0) return;
        // Read only already-loaded floor cells. A removed or sealed path can be recalculated by restarting.
        if (now - scene.lastAdvance > IDLE_TICKS || scene.route.stream().anyMatch(tile -> !floor(level, at(origin, tile)))) {
            cancel(level, origin, cache);
            return;
        }
        var viewers = level.players().stream().filter(player -> !player.isSpectator()
                && (cache.galleryRole() != GalleryRole.LAB || player.getAbilities().instabuild)
                && player.distanceToSqr(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5)
                    <= VIEW_RADIUS * VIEW_RADIUS).toList();
        if (viewers.isEmpty()) return;
        if (now - scene.start < EchoSequence.RECORDING_TICKS) {
            recording(level, origin, scene, viewers, (int) (now - scene.start));
            return;
        }
        if (!scene.trail) {
            scene.trail = true;
            scene.lastAdvance = now;
            viewers.forEach(player -> show(player, "spoor"));
        }
        follow(level, origin, cache, scene, viewers, now);
    }

    public static void cancel(ServerLevel level, BlockPos origin, VaultCacheBlockEntity cache) {
        if (cache.echoSession() == null) return;
        cache.echoSession(null);
        level.players().stream().filter(player -> player.distanceToSqr(origin.getX() + 0.5,
                origin.getY() + 0.5, origin.getZ() + 0.5) <= VIEW_RADIUS * VIEW_RADIUS)
                .forEach(player -> show(player, "interrupted"));
    }

    private static void recording(ServerLevel level, BlockPos origin, Session scene, List<ServerPlayer> viewers,
            int elapsed) {
        double step = EchoSequence.recordingStep(elapsed, scene.route.size());
        int index = (int) step;
        BlockPos first = at(origin, scene.route.get(index));
        BlockPos second = at(origin, scene.route.get(Math.min(index + 1, scene.route.size() - 1)));
        Vec3 actor = Vec3.atBottomCenterOf(first).lerp(Vec3.atBottomCenterOf(second), step - index);
        int beat = elapsed < 120 ? 0 : elapsed < 240 ? 1 : elapsed < 420 ? 2 : 3;
        if (beat != scene.subtitle) {
            scene.subtitle = beat;
            viewers.forEach(player -> show(player, "recording_" + beat));
            level.playSound(null, first, switch (beat) {
                case 1 -> SoundEvents.IRON_DOOR_CLOSE;
                case 2 -> SoundEvents.STONE_STEP;
                case 3 -> SoundEvents.NOTE_BLOCK_BASS.value();
                default -> SoundEvents.NOTE_BLOCK_CHIME.value();
            }, SoundSource.BLOCKS, beat == 3 ? 0.7F : 0.45F, 0.72F + beat * 0.09F);
        }
        // One survivor stays at the console, while the second crosses the room and kneels by the vent.
        silhouette(level, Vec3.atBottomCenterOf(at(origin, scene.route.get(0))), -0.26, false);
        silhouette(level, actor, 0.22, beat == 3);
        if (elapsed >= EchoSequence.AT_VENT_TICKS) mark(level, actor);
    }

    private static void follow(ServerLevel level, BlockPos origin, VaultCacheBlockEntity cache, Session scene,
            List<ServerPlayer> viewers, long now) {
        BlockPos tile = at(origin, scene.route.get(scene.nextPrint));
        Vec3 where = Vec3.atBottomCenterOf(tile);
        if (scene.nextPrint < scene.route.size() - 1) {
            footprints(level, origin, scene);
            if ((now - scene.start) % (STEP_TICKS * 3) == 0) {
                for (ServerPlayer player : viewers) point(player, "trace", tile);
                level.playSound(null, tile, SoundEvents.STONE_STEP, SoundSource.BLOCKS, 0.6F, 0.56F);
            }
            if (viewers.stream().anyMatch(player -> close(player, where, 0.72))) {
                scene.nextPrint++;
                scene.lastAdvance = now;
                if (scene.nextPrint == scene.route.size() - 1) {
                    // The noise is part of the encounter, not a new guardian or persistent entity.
                    level.playSound(null, tile, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 0.52F);
                    level.sendParticles(ParticleTypes.ASH, where.x, where.y + 0.65, where.z, 16, 0.22, 0.28, 0.22, 0);
                    viewers.forEach(player -> show(player, cache.galleryRole() == GalleryRole.LAB
                            ? "gallery_extract" : "sample"));
                }
            }
            return;
        }
        mark(level, where);
        if (scene.extraction == 0 && (now - scene.start) % (STEP_TICKS * 3) == 0) {
            for (ServerPlayer player : viewers) point(player, cache.galleryRole() == GalleryRole.LAB
                    ? "gallery_extract_direction" : "sample_direction", tile);
        }
        if (cache.echoFossilClaimed()) {
            if (viewers.stream().anyMatch(player -> close(player, where, 0.72))) {
                viewers.forEach(player -> show(player, "catalogued"));
                cache.echoSession(null);
            }
            return;
        }
        ServerPlayer collector = viewers.stream().filter(player -> player.isShiftKeyDown() && close(player, where, 0.72)
                && (cache.galleryRole() == GalleryRole.LAB
                || (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()))).findFirst().orElse(null);
        scene.extraction = EchoSequence.nextExtraction(scene.extraction, collector != null, STEP_TICKS);
        if (collector == null) {
            return;
        }
        scene.lastAdvance = now;
        if (scene.extraction < EchoSequence.EXTRACTION_TICKS) {
            show(collector, "extracting", 100 * scene.extraction / EchoSequence.EXTRACTION_TICKS);
            return;
        }
        if (cache.galleryRole() == GalleryRole.LAB) {
            cache.claimEchoFossil();
            cache.echoSession(null);
            level.playSound(null, tile, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8F, 1.3F);
            viewers.forEach(player -> {
                show(player, "gallery_sample");
                player.sendSystemMessage(Component.translatable(KEY + "gallery_complete"));
            });
            return;
        }
        var inventory = collector.getInventory();
        List<ItemStack> slots = new ArrayList<>(36);
        for (int i = 0; i < 36; i++) slots.add(inventory.getItem(i));
        var plan = VaultInventoryPlan.create(slots,
                List.of(new ItemStack(ModItems.MARTIAN_TRACE_FOSSIL.get())), inventory.getMaxStackSize());
        if (plan.isEmpty()) {
            show(collector, "full");
            return;
        }
        for (int i = 0; i < 36; i++) inventory.setItem(i, plan.get().get(i));
        cache.claimEchoFossil();
        cache.echoSession(null);
        inventory.setChanged();
        collector.inventoryMenu.broadcastChanges();
        level.playSound(null, tile, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8F, 1.3F);
        viewers.forEach(player -> show(player, "recovered"));
    }

    private static void footprints(ServerLevel level, BlockPos origin, Session scene) {
        BlockPos previous = scene.nextPrint == 0 ? origin : at(origin, scene.route.get(scene.nextPrint - 1));
        BlockPos current = at(origin, scene.route.get(scene.nextPrint));
        Vec3 step = Vec3.atBottomCenterOf(current);
        int dx = current.getX() - previous.getX();
        int dz = current.getZ() - previous.getZ();
        for (int side : FEET) {
            double x = step.x + side * (dx * 0.19 - dz * 0.16);
            double z = step.z + side * (dz * 0.19 + dx * 0.16);
            level.sendParticles(ParticleTypes.CRIT, x, step.y + 0.06, z, 4,
                    Math.abs(dx) * 0.10, 0.01, Math.abs(dz) * 0.10, 0);
        }
    }

    private static void silhouette(ServerLevel level, Vec3 base, double offset, boolean kneeling) {
        double height = kneeling ? 0.85 : 1.58;
        double x = base.x + offset;
        level.sendParticles(ParticleTypes.END_ROD, x, base.y + height, base.z, 1, 0, 0, 0, 0);
        for (int side : FEET) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x + side * 0.21,
                    base.y + height * 0.78, base.z, 2, 0.025, 0.025, 0.025, 0.006);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x + side * 0.13,
                    base.y + height * 0.23, base.z + (kneeling ? 0.15 : 0), 2, 0.02, 0.06, 0.02, 0.005);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x,
                base.y + height * 0.55, base.z, 2, 0.03, 0.10, 0.03, 0.006);
    }

    private static void mark(ServerLevel level, Vec3 where) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, where.x, where.y + 0.13, where.z, 9, 0.22, 0.05, 0.22, 0);
    }

    private static boolean floor(ServerLevel level, BlockPos feet) {
        if (level.getChunkSource().getChunkNow(feet.getX() >> 4, feet.getZ() >> 4) == null) return false;
        return level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
                && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP);
    }

    private static BlockPos at(BlockPos origin, EchoSequence.Tile tile) {
        return origin.offset(tile.x(), 0, tile.z());
    }

    private static boolean close(ServerPlayer player, Vec3 center, double radius) {
        return player.distanceToSqr(center.x, center.y, center.z) <= radius * radius;
    }

    private static void point(ServerPlayer player, String key, BlockPos target) {
        int dx = target.getX() - player.getBlockX();
        int dz = target.getZ() - player.getBlockZ();
        show(player, key, Bearing.describe(dx, dz));
    }

    private static void show(ServerPlayer player, String key, Object... args) {
        player.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable(KEY + key, args)));
    }
}
