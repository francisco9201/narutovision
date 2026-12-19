package com.narutovision.config;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AppConfigTest {
    @Test void defaultsAreSane() {
        var c = AppConfig.defaults();
        assertEquals(0, c.cameraIndex());
        assertTrue(c.mirror());
        assertTrue(c.confirmFrames() > 1);
    }
    @Test void argsOverrideDefaults() {
        var c = AppConfig.load(new String[]{"--camera.index=2", "--gesture.confirmFrames=5", "--debug", "--no-mirror"});
        assertEquals(2, c.cameraIndex());
        assertEquals(5, c.confirmFrames());
        assertTrue(c.debug());
        assertFalse(c.mirror());
    }
    @Test void invalidValueFailsClearly() {
        assertThrows(IllegalArgumentException.class,
            () -> AppConfig.load(new String[]{"--camera.width=abc"}));
    }
}
