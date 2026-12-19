package com.narutovision.jutsu;

import static org.junit.jupiter.api.Assertions.*;
import com.narutovision.gesture.HandGesture;
import org.junit.jupiter.api.Test;

class JutsuRegistryTest {
    @Test void defaultsCoverAllGestures() {
        var registry = JutsuRegistry.defaults();
        for (HandGesture g : HandGesture.values())
            assertTrue(registry.find(g).isPresent(), "sem jutsu para " + g);
        assertEquals(Element.SPIRAL, registry.find(HandGesture.OPEN_HAND).orElseThrow().element());
        assertEquals(Element.FIRE, registry.find(HandGesture.TWO).orElseThrow().element());
    }
    @Test void registerOverridesWithoutTouchingCore() {
        var registry = JutsuRegistry.defaults()
            .register(HandGesture.ONE, new Jutsu("Custom", Element.WATER));
        assertEquals("Custom", registry.find(HandGesture.ONE).orElseThrow().name());
    }
}
