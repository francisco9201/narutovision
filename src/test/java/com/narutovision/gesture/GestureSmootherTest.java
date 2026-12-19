package com.narutovision.gesture;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GestureSmootherTest {
    @Test void modeWinsOverNoise() {
        var s = new GestureSmoother(5);
        s.push(Optional.of(HandGesture.TWO));
        s.push(Optional.of(HandGesture.THREE)); // ruido
        s.push(Optional.of(HandGesture.TWO));
        assertEquals(Optional.of(HandGesture.TWO), s.push(Optional.of(HandGesture.TWO)));
    }
    @Test void emptyClearsImmediately() {
        var s = new GestureSmoother(5);
        s.push(Optional.of(HandGesture.OPEN_HAND));
        assertTrue(s.push(Optional.empty()).isEmpty());
    }
    @Test void fingerCountMapping() {
        assertEquals(Optional.of(HandGesture.FIST), HandGesture.fromFingerCount(0));
        assertEquals(Optional.of(HandGesture.OPEN_HAND), HandGesture.fromFingerCount(5));
        assertTrue(HandGesture.fromFingerCount(6).isEmpty());
        assertTrue(HandGesture.fromFingerCount(-1).isEmpty());
    }
}
