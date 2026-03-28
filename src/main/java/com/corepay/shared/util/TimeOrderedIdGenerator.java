package com.corepay.shared.util;

import com.github.f4b6a3.uuid.UuidCreator;

public final class TimeOrderedIdGenerator {

    private TimeOrderedIdGenerator() {
        // Utility class
    }

    public static String nextId() {
        return UuidCreator.getTimeOrderedEpoch().toString();
    }
}
