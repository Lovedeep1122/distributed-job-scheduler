package com.lovedeep.scheduler.common.retry;

import com.lovedeep.scheduler.common.domain.JobStatus;
import org.junit.jupiter.api.Test;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RetryDecisionTest {

    @Test
    void retriesWithBackoffWhenAttemptsRemain() {
        RetryDecision decision = RetryDecision.evaluate(1, 3, true);

        assertEquals(JobStatus.PENDING, decision.nextStatus());
        assertFalse(decision.isDead());
        assertTrue(decision.delay().toMillis() >= 5_000);
    }

    @Test
    void movesToDeadWhenMaxAttemptsReached() {
        RetryDecision decision = RetryDecision.evaluate(3, 3, true);

        assertEquals(JobStatus.DEAD, decision.nextStatus());
        assertTrue(decision.isDead());
        assertEquals(Duration.ZERO, decision.delay());
    }

    @Test
    void movesDirectlyToDeadOnNonRetryableError() {
        RetryDecision decision = RetryDecision.evaluate(1, 5, false);

        assertEquals(JobStatus.DEAD, decision.nextStatus());
        assertTrue(decision.isDead());
        assertEquals(Duration.ZERO, decision.delay());
    }
}