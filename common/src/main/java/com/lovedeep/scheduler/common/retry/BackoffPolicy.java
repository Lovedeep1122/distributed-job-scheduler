package com.lovedeep.scheduler.common.retry;



import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

public final class BackoffPolicy {

    public static final long BASE_DELAY_SECONDS = 5L;
    public static final long MAX_DELAY_SECONDS = 3600L;
    public static final long MAX_JITTER_MILLIS = 2000L;

    private BackoffPolicy() {}

    public static Duration nextDelay(int attempt) {
        long exponent = Math.max(0, attempt - 1);
        long expSeconds = BASE_DELAY_SECONDS * (1L << Math.min(exponent, 20));
        long cappedSeconds = Math.min(MAX_DELAY_SECONDS, expSeconds);
        long jitterMillis = ThreadLocalRandom.current().nextLong(0, MAX_JITTER_MILLIS + 1);
        return Duration.ofSeconds(cappedSeconds).plusMillis(jitterMillis);
    }
}

