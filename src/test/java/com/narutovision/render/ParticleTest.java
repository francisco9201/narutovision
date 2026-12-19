package com.narutovision.render;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.opencv.core.Scalar;

class ParticleTest {
    @Test void physicsAndLifecycle() {
        var p = new Particle(0, 0, 100, 0, 1.0, 5, 200, 0, new Scalar(255, 255, 255));
        p.update(0.5);
        assertTrue(p.x > 0 && p.y > 0, "move e cai com gravidade");
        assertTrue(p.alive());
        assertTrue(p.alpha() > 0.9, "alpha maximo no meio da vida");
        p.update(0.6);
        assertFalse(p.alive());
    }
    @Test void systemRemovesDead() {
        var system = new ParticleSystem();
        system.add(new Particle(0, 0, 0, 0, 0.1, 1, 0, 0, new Scalar(0, 0, 0)));
        system.update(0.2);
        assertTrue(system.isEmpty());
    }
}
