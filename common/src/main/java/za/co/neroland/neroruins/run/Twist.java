package za.co.neroland.neroruins.run;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What makes one run different from the next. Every run has one, and from tier 3 two. */
public enum Twist {
    LOW_GRAVITY, DARKNESS, MORE_SENTINELS, TIMED_VAULT;

    public static final int TWO_FROM_TIER = 3;

    static Set<Twist> pick(SiteRandom random, int tier) {
        List<Twist> all = new ArrayList<>(List.of(values()));
        EnumSet<Twist> picked = EnumSet.noneOf(Twist.class);
        int count = tier >= TWO_FROM_TIER ? 2 : 1;
        for (int i = 0; i < count; i++) picked.add(all.remove(random.nextInt(all.size())));
        return Collections.unmodifiableSet(picked);
    }

    public String translationKey() {
        return "twist.neroruins." + name().toLowerCase(Locale.ROOT);
    }
}
