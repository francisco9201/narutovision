package com.narutovision.render;

import java.util.ArrayList;
import java.util.List;

public final class ParticleSystem {
    private final List<Particle> particles = new ArrayList<>();
    public void add(Particle p) { particles.add(p); }
    public void update(double dtSeconds) {
        particles.forEach(p -> p.update(dtSeconds));
        particles.removeIf(p -> !p.alive());
    }
    public List<Particle> particles() { return List.copyOf(particles); }
    public boolean isEmpty() { return particles.isEmpty(); }
    public void clear() { particles.clear(); }
}
