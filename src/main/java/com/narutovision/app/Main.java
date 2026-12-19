package com.narutovision.app;

import com.narutovision.capture.FrameSource;
import com.narutovision.capture.WebcamCapture;
import com.narutovision.config.AppConfig;
import com.narutovision.gesture.GestureSmoother;
import com.narutovision.gesture.HandGesture;
import com.narutovision.jutsu.JutsuActivation;
import com.narutovision.jutsu.JutsuRegistry;
import com.narutovision.render.EffectRenderer;
import com.narutovision.render.HudRenderer;
import com.narutovision.render.JutsuEffectRenderer;
import com.narutovision.vision.DetectedHand;
import com.narutovision.vision.HandDetector;
import com.narutovision.vision.SkinSegmentationHandDetector;
import java.util.Optional;
import nu.pattern.OpenCV;
import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.highgui.HighGui;
import org.opencv.imgproc.Imgproc;

/**
 * Bootstrap: monta as dependencias manualmente (sem framework e sem estado
 * global) e roda o loop captura -> deteccao -> suavizacao -> ativacao ->
 * efeito -> HUD.
 */
public final class Main {
    private static final String WINDOW = "NarutoVision";

    public static void main(String[] args) {
        System.out.println("NarutoVision iniciando...");
        OpenCV.loadLocally();
        System.out.println("OpenCV carregado: " + Core.VERSION);
        AppConfig config;
        try {
            config = AppConfig.load(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Erro de configuracao: " + e.getMessage());
            System.exit(2);
            return;
        }
        try (FrameSource camera = new WebcamCapture(config);
             HandDetector detector = new SkinSegmentationHandDetector(config)) {
            if (!camera.isOpen()) {
                System.err.println("ERRO: camera " + config.cameraIndex() + " nao encontrada ou em uso.");
                System.err.println("Verifique a webcam e tente outro indice, ex.: --camera.index=1");
                System.exit(1);
                return;
            }
            new Main().run(config, camera, detector);
        } finally {
            HighGui.destroyAllWindows();
        }
    }

    private void run(AppConfig config, FrameSource camera, HandDetector detector) {
        GestureSmoother smoother = new GestureSmoother(config.smoothingWindow());
        JutsuActivation activation = new JutsuActivation(config.confirmFrames(), config.cooldownMillis());
        JutsuRegistry registry = JutsuRegistry.defaults();
        EffectRenderer effects = new JutsuEffectRenderer(config.effectMillis());
        HudRenderer hud = new HudRenderer();

        boolean mirror = config.mirror(), debug = config.debug(), paused = false;
        String message = "Dica: aperte C com a palma no centro para calibrar sua pele.";
        long messageUntil = System.currentTimeMillis() + 6000;

        HighGui.namedWindow(WINDOW, HighGui.WINDOW_NORMAL);
        HighGui.resizeWindow(WINDOW, config.width(), config.height());

        Mat frame = new Mat();
        long lastNanos = System.nanoTime();
        double fps = 0;
        int failedReads = 0;
        try {
            while (true) {
                long now = System.nanoTime();
                double dt = Math.min(0.1, (now - lastNanos) / 1e9);
                lastNanos = now;
                if (dt > 0) fps = fps == 0 ? 1 / dt : fps * 0.9 + (1 / dt) * 0.1;

                if (!paused) {
                    if (!camera.read(frame)) {
                        if (++failedReads > 90) {
                            System.err.println("ERRO: a camera parou de enviar imagens.");
                            break;
                        }
                        continue;
                    }
                    failedReads = 0;
                    if (mirror) Core.flip(frame, frame, 1);

                    Optional<DetectedHand> hand = detector.detect(frame);
                    Optional<HandGesture> raw = hand.flatMap(DetectedHand::gesture);
                    Optional<HandGesture> gesture = smoother.push(raw);
                    Optional<HandGesture> fired = activation.update(gesture);
                    if (fired.isPresent() && hand.isPresent()) {
                        registry.find(fired.get()).ifPresent(jutsu ->
                            effects.start(jutsu, hand.get().center(), hand.get().radius()));
                    }
                    effects.render(frame, dt);
                    String msg = System.currentTimeMillis() < messageUntil ? message : "";
                    hud.render(frame, new HudRenderer.State(hand, gesture, activation.progress(),
                        activation.cooldownRemainingMillis(), fps, paused, debug, msg));
                    if (debug) drawDebug(frame, detector);
                    HighGui.imshow(WINDOW, frame);
                }

                int key = HighGui.waitKey(paused ? 30 : 1);
                if (key >= 0) System.out.println("Tecla recebida: " + key);
                if (key < 0) continue;
                int k = Character.toLowerCase(key & 0xFF);
                if (key == 27 || k == 'q') break;
                switch (k) {
                    case 'd' -> { debug = !debug; message = "Debug " + (debug ? "ligado" : "desligado");
                                  messageUntil = System.currentTimeMillis() + 2500; }
                    case 'm' -> { mirror = !mirror; message = "Espelho " + (mirror ? "ligado" : "desligado");
                                  messageUntil = System.currentTimeMillis() + 2500; }
                    case ' ' -> paused = !paused;
                    case 'c' -> {
                        if (!frame.empty()) {
                            // Calibra no frame atual (ja espelhado, como o usuario ve).
                            detector.calibrate(frame);
                            smoother.reset(); activation.reset();
                            message = "Calibrado! Se piorar, aperte C de novo com a palma no centro.";
                            messageUntil = System.currentTimeMillis() + 3500;
                        }
                    }
                    default -> { }
                }
            }
        } finally {
            frame.release();
            effects.stop();
        }
    }

    private void drawDebug(Mat frame, HandDetector detector) {
        detector.lastMask().ifPresent(mask -> {
            int w = frame.cols() / 4, h = frame.rows() / 4;
            Mat small = new Mat(), color = new Mat();
            try {
                Imgproc.resize(mask, small, new org.opencv.core.Size(w, h));
                Imgproc.cvtColor(small, color, Imgproc.COLOR_GRAY2BGR);
                color.copyTo(new Mat(frame, new org.opencv.core.Rect(frame.cols() - w - 10, 10, w, h)));
                Imgproc.putText(frame, "mascara de pele", new Point(frame.cols() - w - 10, h + 30),
                    Imgproc.FONT_HERSHEY_SIMPLEX, 0.55, new Scalar(0, 220, 255), 1, Imgproc.LINE_AA);
            } finally { small.release(); color.release(); }
        });
    }
}
