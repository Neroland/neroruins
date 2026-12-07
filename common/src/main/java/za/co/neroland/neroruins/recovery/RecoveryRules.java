package za.co.neroland.neroruins.recovery;

/** The pilot applies only to the last sample vault of a genuine Martian Survey Lab. */
final class RecoveryRules {
    enum Stage { OFFLINE, ONLINE, ANALYSED }
    enum Action { OPEN_VAULT, NO_SIGNAL, NO_AIR, COMMISSION, BOOTING, DECODE, RESUPPLY }
    static final int LIGHT_STABLE = 4;
    static final int RESUPPLY_SAMPLES = 16;

    private RecoveryRules() { }

    static boolean isSite(String dimension, String structure, String table) {
        return "nerospace:mars".equals(dimension) && "neroruins:survey_lab".equals(structure)
                && "neroruins:chests/survey_lab_sample_vault".equals(table);
    }

    static Stage readStage(int stored) {
        return switch (stored) {
            case 1 -> Stage.ONLINE;
            case 2 -> Stage.ANALYSED;
            default -> Stage.OFFLINE;
        };
    }

    static int light(int previous, boolean commissioned, boolean supplied) {
        return commissioned && supplied ? Math.min(LIGHT_STABLE, previous + 1) : 0;
    }

    static Action action(Stage stage, boolean claimed, boolean signal, boolean breathable, boolean booted) {
        if (stage == Stage.OFFLINE && !claimed) return Action.OPEN_VAULT;
        if (!signal) return Action.NO_SIGNAL;
        if (!breathable) return Action.NO_AIR;
        if (stage != Stage.OFFLINE && !booted) return Action.BOOTING;
        return switch (stage) {
            case OFFLINE -> Action.COMMISSION;
            case ONLINE -> Action.DECODE;
            case ANALYSED -> Action.RESUPPLY;
        };
    }
}
