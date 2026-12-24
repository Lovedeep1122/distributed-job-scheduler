package com.lovedeep.scheduler.common.retry;

import org.junit.jupiter.api.Test;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BackoffPolicyTest {

    @Test
    void growsExponentiallyWithJitter() {
        Duration d1 = BackoffPolicy.nextDelay(1);
        Duration d2 = BackoffPolicy.nextDelay(2);
        Duration d3 = BackoffPolicy.nextDelay(3);

        assertTrue(d1.toMillis() >= 5_000 && d1.toMillis() <= 7_000, "Attempt 1 should be 5s..7s");
        assertTrue(d2.toMillis() >= 10_000 && d2.toMillis() <= 12_000, "Attempt 2 should be 10s..12s");
        assertTrue(d3.toMillis() >= 20_000 && d3.toMillis() <= 22_000, "Attempt 3 should be 20s..22s");
    }

    @Test
    void capsDelayAtOneHourPlusJitter() {
        Duration capped = BackoffPolicy.nextDelay(20);

        assertTrue(capped.toMillis() >= 3_600_000 && capped.toMillis() <= 3_602_000,
                "High attempt delay should cap at 3600s + jitter");
    }
}