package com.narutovision.render;

import com.narutovision.gesture.HandGesture;
import com.narutovision.vision.DetectedHand;
import java.util.List;
import java.util.Optional;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.imgproc.Imgproc;

/** HUD: instrucoes, gesto, progresso, cooldown, FPS e contorno da mao. */
public final class HudRenderer {
    private static final Scalar WHITE = new Scalar(255, 255, 255);
    private static final Scalar GREEN = new Scalar(80, 255, 120);
    private static final Scalar YELLOW = new Scalar(0, 220, 255);
    private static final Scalar DARK = new Scalar(20, 20, 20);

    public record State(Optional<DetectedHand> hand, Optional<HandGesture> gesture,
                        double progress, long cooldownMillis, double fps,
                        boolean paused, boolean debug, String message) {}

    public void render(Mat frame, State s) {
        s.hand().ifPresent(hand -> drawHand(frame, hand));
        panel(frame, 10, 10, 430, 118);
        text(frame, "NarutoVision - mostre a mao para a camera", 22, 38, 0.65, WHITE);
        String gestureLine = s.gesture().map(g -> "Gesto: " + g.label() + " (" + g.fingers() + ")")
            .orElse("Gesto: nenhuma mao detectada");
        text(frame, gestureLine, 22, 66, 0.65, s.gesture().isPresent() ? GREEN : YELLOW);
        text(frame, String.format("FPS: %.0f%s%s", s.fps(), s.paused() ? "  [PAUSADO]" : "",
            s.debug() ? "  [DEBUG]" : ""), 22, 94, 0.6, WHITE);
        if (!s.message().isBlank()) text(frame, s.message(), 22, 118, 0.6, YELLOW);

        // Barra de progresso da confirmacao.
        int x = 22, y = frame.rows() - 64, w = Math.min(420, frame.cols() - 44);
        Imgproc.rectangle(frame, new Rect(x, y, w, 16), DARK, -1);
        Imgproc.rectangle(frame, new Rect(x, y, (int) (w * s.progress()), 16), GREEN, -1);
        Imgproc.rectangle(frame, new Rect(x, y, w, 16), WHITE, 1);
        String hint = s.cooldownMillis() > 0
            ? String.format("Cooldown: %.1fs - aguarde para o proximo jutsu", s.cooldownMillis() / 1000.0)
            : "Mantenha o gesto parado para confirmar";
        text(frame, hint, x, y + 38, 0.6, WHITE);
        text(frame, "ESC/Q sair | D debug | C calibrar | M espelho | ESPACO pausar",
            22, frame.rows() - 12, 0.55, WHITE);
    }

    private void drawHand(Mat frame, DetectedHand hand) {
        MatOfPoint contour = new MatOfPoint(hand.contour().toArray(new Point[0]));
        MatOfPoint hull = new MatOfPoint(hand.hull().toArray(new Point[0]));
        try {
            Imgproc.drawContours(frame, List.of(hull), -1, YELLOW, 2);
            Imgproc.drawContours(frame, List.of(contour), -1, GREEN, 2);
            Imgproc.circle(frame, hand.center(), 6, new Scalar(0, 0, 255), -1);
        } finally { contour.release(); hull.release(); }
    }

    private void panel(Mat frame, int x, int y, int w, int h) {
        Mat roi = new Mat(frame, new Rect(x, y, Math.min(w, frame.cols() - x), Math.min(h, frame.rows() - y)));
        try {
            Mat dark = new Mat(roi.size(), roi.type(), DARK);
            try { org.opencv.core.Core.addWeighted(roi, 0.35, dark, 0.65, 0, roi); }
            finally { dark.release(); }
        } finally { roi.release(); }
    }

    private void text(Mat frame, String msg, int x, int y, double scale, Scalar color) {
        Imgproc.putText(frame, msg, new Point(x + 1, y + 1), Imgproc.FONT_HERSHEY_SIMPLEX,
            scale, DARK, 2, Imgproc.LINE_AA);
        Imgproc.putText(frame, msg, new Point(x, y), Imgproc.FONT_HERSHEY_SIMPLEX,
            scale, color, 1, Imgproc.LINE_AA);
    }
}
