package za.co.neroland.neroruins.recovery;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import za.co.neroland.neroruins.platform.Services;

/** Optional, read-only bridge. No sibling classes are linked into the shared build. */
final class NerospaceAir {
    enum State { BREATHABLE, VACUUM, UNAVAILABLE }

    private NerospaceAir() { }

    static boolean available() {
        return Hook.QUERY != null;
    }

    static State at(ServerLevel level, BlockPos position) {
        Method query = Hook.QUERY;
        if (query == null) return State.UNAVAILABLE;
        try {
            return Boolean.TRUE.equals(query.invoke(null, level, position)) ? State.BREATHABLE : State.VACUUM;
        } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
            return State.UNAVAILABLE;
        }
    }

    private static final class Hook {
        private static final Method QUERY = resolve();

        private static Method resolve() {
            if (!Services.PLATFORM.isModLoaded("nerospace")) return null;
            try {
                return Class.forName("za.co.neroland.nerospace.world.OxygenManager", false,
                                NerospaceAir.class.getClassLoader())
                        .getMethod("isBreathableAt", ServerLevel.class, BlockPos.class);
            } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
                return null;
            }
        }
    }
}
