package com.narutovision.jutsu;

import static org.junit.jupiter.api.Assertions.*;
import com.narutovision.gesture.HandGesture;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class JutsuActivationTest {
    @Test void firesOnlyAfterStableFrames() {
        AtomicLong clock = new AtomicLong();
        var act = new JutsuActivation(3, 1000, clock::get);
        assertTrue(act.update(Optional.of(HandGesture.TWO)).isEmpty());
        assertTrue(act.update(Optional.of(HandGesture.TWO)).isEmpty());
        assertEquals(Optional.of(HandGesture.TWO), act.update(Optional.of(HandGesture.TWO)));
    }
    @Test void gestureChangeResetsStreak() {
        var act = new JutsuActivation(3, 0, () -> 0L);
        act.update(Optional.of(HandGesture.ONE));
        act.update(Optional.of(HandGesture.ONE));
        assertTrue(act.update(Optional.of(HandGesture.THREE)).isEmpty());
        assertTrue(act.progress() < 0.5);
    }
    @Test void cooldownBlocksRefireAndSameGestureDoesNotRepeat() {
        AtomicLong clock = new AtomicLong();
        var act = new JutsuActivation(2, 1000, clock::get);
        act.update(Optional.of(HandGesture.OPEN_HAND));
        assertTrue(act.update(Optional.of(HandGesture.OPEN_HAND)).isPresent());
        clock.addAndGet(500);
        act.update(Optional.of(HandGesture.OPEN_HAND));
        assertTrue(act.update(Optional.of(HandGesture.OPEN_HAND)).isEmpty());
        clock.addAndGet(2000);
        act.update(Optional.of(HandGesture.OPEN_HAND));
        assertTrue(act.update(Optional.of(HandGesture.OPEN_HAND)).isEmpty(),
            "mesmo gesto segurado nao deve redisparar");
        act.update(Optional.empty());
        act.update(Optional.of(HandGesture.OPEN_HAND));
        assertTrue(act.update(Optional.of(HandGesture.OPEN_HAND)).isPresent());
    }
    @Test void emptyResetsCandidate() {
        var act = new JutsuActivation(2, 0, () -> 0L);
        act.update(Optional.of(HandGesture.FIST));
        act.update(Optional.empty());
        assertTrue(act.candidate().isEmpty());
        assertEquals(0, act.progress());
    }
}
