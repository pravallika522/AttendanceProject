package com.company.attendance.core;

import java.time.Duration;
import java.time.Instant;

/** Decides whether the next punch may be a clock in or a clock out. */
public final class PunchRules {
    /** A clock in left open longer than this is treated as a forgotten clock out. */
    public static final Duration MAX_SHIFT = Duration.ofHours(16);

    private PunchRules() {}

    public static boolean isClockedIn(boolean lastWasIn, Instant lastTime, Instant now) {
        return lastWasIn && lastTime != null && Duration.between(lastTime, now).compareTo(MAX_SHIFT) <= 0;
    }
}
