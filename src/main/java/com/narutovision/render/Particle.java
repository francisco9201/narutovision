package com.narutovision.render;

import org.opencv.core.Scalar;

/** Particula com fisica simples; logica pura, testavel sem OpenCV GUI. */
public final class Particle {
    public double x, y, vx, vy, life, maxLife, size, gravity, drag;
    public final Scalar color;
    public Particle(double x, double y, double vx, double vy, double life,
                    double size, double gravity, double drag, Scalar color) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        this.life = life; this.maxLife = life; this.size = size;
        this.gravity = gravity; this.drag = drag; this.color = color;
    }
    public void update(double dtSeconds) {
        life -= dtSeconds;
        vy += gravity * dtSeconds;
        double d = Math.max(0, 1 - drag * dtSeconds);
        vx *= d; vy *= d;
        x += vx * dtSeconds; y += vy * dtSeconds;
    }
    public boolean alive() { return life > 0; }
    /** 0 no nascimento/morte, 1 no meio da vida: fade suave. */
    public double alpha() {
        double t = maxLife == 0 ? 0 : life / maxLife;
        return Math.sin(Math.PI * Math.max(0, Math.min(1, t)));
    }
}
