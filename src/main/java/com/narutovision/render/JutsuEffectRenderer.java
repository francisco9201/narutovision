package com.narutovision.render;

import com.narutovision.jutsu.Element;
import com.narutovision.jutsu.Jutsu;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

/**
 * Efeitos procedurais ricos por elemento, sem nenhuma imagem externa:
 * sistema de particulas com gravidade/arrasto, glow por blur + blending
 * aditivo, aneis de choque e nucleo pulsante. Cada elemento tem um emissor
 * proprio registrado num mapa (Open/Closed): novo jutsu = novo emissor.
 */
public final class JutsuEffectRenderer implements EffectRenderer {
    @FunctionalInterface
    interface Emitter { void emit(JutsuEffectRenderer fx, Point c, int r, double t); }

    private final long effectMillis;
    private final Random random = new Random();
    private final ParticleSystem particles = new ParticleSystem();
    private final Map<Element, Emitter> emitters = new EnumMap<>(Element.class);
    private Jutsu active;
    private Point center = new Point();
    private int radius = 80;
    private long startedAt;

    public JutsuEffectRenderer(long effectMillis) {
        this.effectMillis = effectMillis;
        emitters.put(Element.FIRE, (fx, c, r, t) -> fx.emitFire(c, r));
        emitters.put(Element.WATER, (fx, c, r, t) -> fx.emitWater(c, r, t));
        emitters.put(Element.EARTH, (fx, c, r, t) -> fx.emitEarth(c, r));
        emitters.put(Element.CLONES, (fx, c, r, t) -> fx.emitClones(c, r, t));
        emitters.put(Element.SPIRAL, (fx, c, r, t) -> fx.emitSpiral(c, r, t));
        emitters.put(Element.IMPACT, (fx, c, r, t) -> fx.emitImpact(c, r));
    }

    @Override public void start(Jutsu jutsu, Point center, int radius) {
        this.active = jutsu; this.center = center; this.radius = Math.max(40, radius);
        this.startedAt = System.currentTimeMillis();
        particles.clear();
        // Explosao inicial de faiscas para todos os elementos.
        for (int i = 0; i < 60; i++) spawnRadial(center, radius, palette(jutsu.element()), 260, 0.7);
    }

    @Override public boolean isActive() {
        return active != null && System.currentTimeMillis() - startedAt < effectMillis;
    }
    @Override public void stop() { active = null; particles.clear(); }

    @Override
    public void render(Mat frame, double dtSeconds) {
        if (!isActive()) { if (active != null) stop(); return; }
        double t = (System.currentTimeMillis() - startedAt) / 1000.0;
        emitters.getOrDefault(active.element(), (fx, c, r, tt) -> {}).emit(this, center, radius, t);
        particles.update(dtSeconds);

        Mat overlay = Mat.zeros(frame.size(), frame.type());
        try {
            drawCore(overlay, t);
            for (Particle p : particles.particles()) {
                double a = p.alpha();
                Scalar col = scale(p.color, a);
                Imgproc.circle(overlay, new Point(p.x, p.y),
                    Math.max(1, (int) (p.size * (0.5 + a))), col, -1, Imgproc.LINE_AA);
            }
            drawName(overlay);
            // Glow: borra uma copia e soma; depois soma o overlay nitido.
            Mat glow = new Mat();
            try {
                Imgproc.GaussianBlur(overlay, glow, new Size(0, 0), 12);
                Core.addWeighted(frame, 1.0, glow, 0.9, 0, frame);
                Core.addWeighted(frame, 1.0, overlay, 1.0, 0, frame);
            } finally { glow.release(); }
        } finally { overlay.release(); }
    }

    // ---------- emissores por elemento ----------
    private void emitFire(Point c, int r) {
        for (int i = 0; i < 14; i++) {
            double x = c.x + gauss() * r * 0.45, y = c.y + r * 0.5 + gauss() * r * 0.2;
            Scalar col = pick(new Scalar(0, 90, 255), new Scalar(0, 160, 255), new Scalar(60, 230, 255));
            particles.add(new Particle(x, y, gauss() * 40, -260 - random.nextDouble() * 220,
                0.5 + random.nextDouble() * 0.7, 5 + random.nextDouble() * 9, -120, 0.6, col));
        }
    }
    private void emitWater(Point c, int r, double t) {
        for (int i = 0; i < 12; i++) {
            double ang = t * 6 + i * (Math.PI * 2 / 12);
            double x = c.x + Math.cos(ang) * r * 0.8, y = c.y + Math.sin(ang) * r * 0.8;
            Scalar col = pick(new Scalar(255, 180, 40), new Scalar(255, 220, 120), new Scalar(230, 240, 255));
            particles.add(new Particle(x, y, -Math.sin(ang) * 240, Math.cos(ang) * 240 - 60,
                0.6 + random.nextDouble() * 0.5, 4 + random.nextDouble() * 7, 260, 0.4, col));
        }
    }
    private void emitEarth(Point c, int r) {
        for (int i = 0; i < 8; i++) {
            double x = c.x + gauss() * r, y = c.y + r * 0.9;
            Scalar col = pick(new Scalar(30, 90, 150), new Scalar(50, 130, 190), new Scalar(80, 170, 220));
            particles.add(new Particle(x, y, gauss() * 90, -320 - random.nextDouble() * 260,
                0.7 + random.nextDouble() * 0.8, 6 + random.nextDouble() * 12, 700, 0.2, col));
        }
    }
    private void emitClones(Point c, int r, double t) {
        // Fumaca de invocacao + silhuetas translucidas orbitando.
        for (int i = 0; i < 10; i++) {
            double x = c.x + gauss() * r * 1.3, y = c.y + gauss() * r * 0.7;
            Scalar col = pick(new Scalar(200, 200, 210), new Scalar(160, 170, 190));
            particles.add(new Particle(x, y, gauss() * 60, -40 - random.nextDouble() * 60,
                0.9 + random.nextDouble() * 0.8, 14 + random.nextDouble() * 20, -30, 1.2, col));
        }
    }
    private void emitSpiral(Point c, int r, double t) {
        for (int i = 0; i < 16; i++) {
            double ang = t * 14 + i * (Math.PI * 2 / 16);
            double dist = r * (0.55 + 0.35 * Math.sin(t * 5 + i));
            double x = c.x + Math.cos(ang) * dist, y = c.y + Math.sin(ang) * dist;
            Scalar col = pick(new Scalar(255, 200, 80), new Scalar(255, 235, 180), new Scalar(255, 255, 255));
            particles.add(new Particle(x, y, -Math.sin(ang) * 320, Math.cos(ang) * 320,
                0.35 + random.nextDouble() * 0.3, 4 + random.nextDouble() * 6, 0, 1.5, col));
        }
    }
    private void emitImpact(Point c, int r) {
        for (int i = 0; i < 10; i++) spawnRadial(c, r, palette(Element.IMPACT), 420, 0.45);
    }

    private void spawnRadial(Point c, int r, Scalar[] colors, double speed, double life) {
        double ang = random.nextDouble() * Math.PI * 2;
        double v = speed * (0.4 + random.nextDouble());
        particles.add(new Particle(c.x, c.y, Math.cos(ang) * v, Math.sin(ang) * v,
            life * (0.6 + random.nextDouble() * 0.8), 3 + random.nextDouble() * 6,
            120, 1.8, pick(colors)));
    }

    private void drawCore(Mat overlay, double t) {
        Scalar main = palette(active.element())[0];
        double pulse = 1 + 0.12 * Math.sin(t * 10);
        // Aneis de choque expandindo.
        for (int i = 0; i < 3; i++) {
            double phase = (t * 0.9 + i / 3.0) % 1.0;
            int rr = (int) (radius * (0.5 + phase * 1.6));
            Imgproc.circle(overlay, center, rr, scale(main, 1 - phase), 3, Imgproc.LINE_AA);
        }
        if (active.element() == Element.CLONES) {
            for (int i = -1; i <= 1; i += 2) {
                Point clone = new Point(center.x + i * radius * 1.5, center.y);
                Imgproc.circle(overlay, clone, (int) (radius * 0.55 * pulse),
                    new Scalar(70, 70, 90), 3, Imgproc.LINE_AA);
                Imgproc.circle(overlay, new Point(clone.x, clone.y - radius * 0.75),
                    (int) (radius * 0.28), new Scalar(70, 70, 90), 3, Imgproc.LINE_AA);
            }
        }
        Imgproc.circle(overlay, center, (int) (radius * 0.42 * pulse), main, -1, Imgproc.LINE_AA);
        Imgproc.circle(overlay, center, (int) (radius * 0.24 * pulse),
            new Scalar(255, 255, 255), -1, Imgproc.LINE_AA);
    }

    private void drawName(Mat overlay) {
        String name = active.name();
        int[] base = new int[1];
        var size = Imgproc.getTextSize(name, Imgproc.FONT_HERSHEY_DUPLEX, 1.0, 2, base);
        Point pos = new Point(Math.max(10, center.x - size.width / 2.0),
                              Math.max(40, center.y - radius * 1.7));
        Imgproc.putText(overlay, name, new Point(pos.x + 2, pos.y + 2),
            Imgproc.FONT_HERSHEY_DUPLEX, 1.0, new Scalar(0, 0, 0), 3, Imgproc.LINE_AA);
        Imgproc.putText(overlay, name, pos, Imgproc.FONT_HERSHEY_DUPLEX, 1.0,
            palette(active.element())[1], 2, Imgproc.LINE_AA);
    }

    static Scalar[] palette(Element e) {
        return switch (e) {
            case FIRE -> new Scalar[]{new Scalar(0, 110, 255), new Scalar(80, 220, 255)};
            case WATER -> new Scalar[]{new Scalar(255, 170, 30), new Scalar(255, 230, 160)};
            case EARTH -> new Scalar[]{new Scalar(40, 110, 170), new Scalar(90, 190, 240)};
            case CLONES -> new Scalar[]{new Scalar(190, 190, 205), new Scalar(240, 240, 250)};
            case SPIRAL -> new Scalar[]{new Scalar(255, 190, 60), new Scalar(255, 240, 200)};
            case IMPACT -> new Scalar[]{new Scalar(60, 200, 255), new Scalar(200, 240, 255)};
        };
    }
    private Scalar pick(Scalar... colors) { return colors[random.nextInt(colors.length)]; }
    private double gauss() { return random.nextGaussian(); }
    private static Scalar scale(Scalar s, double f) {
        return new Scalar(s.val[0] * f, s.val[1] * f, s.val[2] * f);
    }
}
