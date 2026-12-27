package za.co.neroland.neroruins.gate;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import za.co.neroland.neroruins.config.NeroRuinsConfig;
import za.co.neroland.neroruins.registry.ModBlocks;
import za.co.neroland.neroruins.run.GateRing;
import za.co.neroland.neroruins.run.RunRules;
import za.co.neroland.neroruins.run.SiteRun;
import za.co.neroland.neroruins.run.SiteRuns;

/** A Precursor Gate as blocks in the world, over the pure {@link GateRing}. */
public final class PrecursorGates {
    private PrecursorGates() { }

    /** The direction the ring runs in when its core faces {@code front}. */
    public static Direction along(Direction front) {
        return front.getClockWise();
    }

    /** How many frames are missing or blocks stand in the opening. */
    public static int faults(Level level, BlockPos core, Direction front) {
        Direction along = along(front);
        return GateRing.faults(
                (u, y) -> level.getBlockState(core.relative(along, u).above(y)).is(ModBlocks.PRECURSOR_GATE_FRAME.get()),
                (u, y) -> {
                    BlockPos at = core.relative(along, u).above(y);
                    return level.getBlockState(at).getCollisionShape(level, at).isEmpty();
                });
    }

    /** The core of the gate a clicked core or frame belongs to. */
    @Nullable
    public static BlockPos core(Level level, BlockPos clicked) {
        BlockState state = level.getBlockState(clicked);
        if (state.is(ModBlocks.PRECURSOR_GATE_CORE.get())) return clicked;
        if (!state.is(ModBlocks.PRECURSOR_GATE_FRAME.get())) return null;
        for (int y = 0; y <= GateRing.HEIGHT; y++) {
            for (Direction along : new Direction[] {Direction.EAST, Direction.SOUTH}) {
                for (int u = -GateRing.HALF_WIDTH; u <= GateRing.HALF_WIDTH; u++) {
                    BlockPos at = clicked.below(y).relative(along, u);
                    BlockState found = level.getBlockState(at);
                    if (found.is(ModBlocks.PRECURSOR_GATE_CORE.get())
                            && along(found.getValue(PrecursorGateCoreBlock.FACING)).getAxis() == along.getAxis()) {
                        return at;
                    }
                }
            }
        }
        return null;
    }

    /** Whether the gate with this core is a showpiece (gallery, demo world): no key opens it and it moves nobody. */
    public static boolean exhibit(Level level, BlockPos core) {
        return level.getBlockEntity(core) instanceof PrecursorGateBlockEntity gate && gate.exhibit();
    }

    /** Stands a whole ring with an open veil that leads nowhere, set down through {@code set}. */
    public static void buildExhibit(Level level, BlockPos core, Direction front, BiConsumer<BlockPos, BlockState> set) {
        Direction along = along(front);
        for (int u = -GateRing.HALF_WIDTH; u <= GateRing.HALF_WIDTH; u++) {
            for (int y = 0; y <= GateRing.HEIGHT; y++) {
                if (GateRing.isRing(u, y)) {
                    set.accept(core.relative(along, u).above(y), ModBlocks.PRECURSOR_GATE_FRAME.get().defaultBlockState());
                }
            }
        }
        set.accept(core, ModBlocks.PRECURSOR_GATE_CORE.get().defaultBlockState()
                .setValue(PrecursorGateCoreBlock.FACING, front).setValue(PrecursorGateCoreBlock.OPEN, true));
        if (level.getBlockEntity(core) instanceof PrecursorGateBlockEntity gate) gate.exhibitOnly();
    }

    /** The space players walk through: the opening, a quarter of a block deep on each side of its middle. */
    public static AABB passage(BlockPos core, Direction front) {
        boolean x = along(front).getAxis() == Direction.Axis.X;
        double cx = core.getX() + 0.5;
        double cz = core.getZ() + 0.5;
        double wide = 1.4;
        double deep = 0.2;
        return new AABB(cx - (x ? wide : deep), core.getY() + 1, cz - (x ? deep : wide),
                cx + (x ? wide : deep), core.getY() + 3.9, cz + (x ? deep : wide));
    }

    /** What an empty hand on the core tells: what is missing, what to do or how the site behind it stands. */
    static Component status(ServerLevel level, BlockPos core, Direction front) {
        if (exhibit(level, core)) return Component.translatable("message.neroruins.gate.exhibit");
        if (SiteRuns.isSite(level)) {
            return Component.translatable(level.getBlockState(core).getValue(PrecursorGateCoreBlock.OPEN)
                    ? "message.neroruins.gate.way_out" : "message.neroruins.gate.exit_sealed");
        }
        int faults = faults(level, core, front);
        if (faults > 0) return Component.translatable("message.neroruins.gate.missing", faults);
        SiteRun run = SiteRuns.at(level, core);
        if (run == null) return Component.translatable("message.neroruins.gate.ready");
        if (run.isBuilding()) return Component.translatable("message.neroruins.gate.opened");
        int minutes = Math.max(1, RunRules.ticksLeft(run.openTicks(), NeroRuinsConfig.RUN_TIME_LIMIT.get(), run.closing()) / 1200);
        return Component.translatable("message.neroruins.gate.open", run.tier, run.partySize(),
                NeroRuinsConfig.RUN_PARTY_SIZE.get(), minutes);
    }
}
