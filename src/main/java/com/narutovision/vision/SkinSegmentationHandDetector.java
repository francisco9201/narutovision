package com.narutovision.vision;

import com.narutovision.config.AppConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfInt;
import org.opencv.core.MatOfInt4;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

/**
 * Deteccao classica e explicavel: segmentacao de pele em YCrCb, maior
 * contorno valido, convex hull + convexity defects para contar dedos.
 *
 * Robustez em relacao a versao original:
 * - calibracao adaptativa amostrando a pele do usuario (tecla C);
 * - rejeicao de contornos fora da faixa de area esperada;
 * - defeitos filtrados por profundidade e angulo (menos dedo fantasma);
 * - todos os Mats temporarios liberados a cada frame.
 */
public final class SkinSegmentationHandDetector implements HandDetector {
    private final AppConfig config;
    private Scalar lower = new Scalar(0, 133, 77);
    private Scalar upper = new Scalar(255, 173, 127);
    private final Mat mask = new Mat();

    public SkinSegmentationHandDetector(AppConfig config) { this.config = config; }

    @Override
    public void calibrate(Mat bgrFrame) {
        if (bgrFrame.empty()) return;
        int w = Math.min(80, bgrFrame.cols() / 4), h = Math.min(80, bgrFrame.rows() / 4);
        Rect roi = new Rect((bgrFrame.cols() - w) / 2, (bgrFrame.rows() - h) / 2, w, h);
        Mat ycrcb = new Mat(), sample = new Mat();
        try {
            Imgproc.cvtColor(bgrFrame, ycrcb, Imgproc.COLOR_BGR2YCrCb);
            sample = new Mat(ycrcb, roi);
            Scalar mean = Core.mean(sample);
            // Janela em torno da pele amostrada; Y livre para tolerar luz.
            lower = new Scalar(0, clamp(mean.val[1] - 18), clamp(mean.val[2] - 18));
            upper = new Scalar(255, clamp(mean.val[1] + 18), clamp(mean.val[2] + 18));
        } finally { ycrcb.release(); sample.release(); }
    }

    private static double clamp(double v) { return Math.max(0, Math.min(255, v)); }

    @Override
    public Optional<DetectedHand> detect(Mat frame) {
        if (frame.empty()) return Optional.empty();
        Mat ycrcb = new Mat(), blurred = new Mat();
        List<MatOfPoint> contours = new ArrayList<>();
        Mat hierarchy = new Mat();
        try {
            Imgproc.GaussianBlur(frame, blurred, new Size(5, 5), 0);
            Imgproc.cvtColor(blurred, ycrcb, Imgproc.COLOR_BGR2YCrCb);
            Core.inRange(ycrcb, lower, upper, mask);
            Mat kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, new Size(5, 5));
            try {
                Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kernel);
                Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, kernel);
            } finally { kernel.release(); }

            Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);
            double frameArea = (double) frame.cols() * frame.rows();
            MatOfPoint best = null;
            double bestArea = 0;
            for (MatOfPoint c : contours) {
                double area = Imgproc.contourArea(c);
                double ratio = area / frameArea;
                if (ratio >= config.minHandAreaRatio() && ratio <= config.maxHandAreaRatio() && area > bestArea) {
                    best = c; bestArea = area;
                }
            }
            if (best == null) return Optional.empty();
            return Optional.of(analyze(best, bestArea));
        } finally {
            ycrcb.release(); blurred.release(); hierarchy.release();
            contours.forEach(Mat::release);
        }
    }

    private DetectedHand analyze(MatOfPoint contour, double area) {
        MatOfInt hullIdx = new MatOfInt();
        MatOfInt4 defects = new MatOfInt4();
        MatOfPoint hullPoints = new MatOfPoint();
        try {
            Imgproc.convexHull(contour, hullIdx);
            Point[] pts = contour.toArray();
            int[] idx = hullIdx.toArray();
            Point[] hullPts = new Point[idx.length];
            for (int i = 0; i < idx.length; i++) hullPts[i] = pts[idx[i]];
            hullPoints.fromArray(hullPts);

            int fingers = 0;
            Rect bounds = Imgproc.boundingRect(contour);
            if (idx.length > 3) {
                Imgproc.convexityDefects(contour, hullIdx, defects);
                int[] d = defects.toArray();
                double minDepth = Math.max(18, bounds.height * 0.18);
                for (int i = 0; i + 3 < d.length; i += 4) {
                    Point start = pts[d[i]], end = pts[d[i + 1]], far = pts[d[i + 2]];
                    double depth = d[i + 3] / 256.0;
                    if (depth > minDepth && angle(start, far, end) < 90) fingers++;
                }
                // N defeitos validos entre dedos => N+1 dedos; punho = 0.
                fingers = fingers == 0 ? 0 : Math.min(5, fingers + 1);
                // Mao aberta costuma gerar 4 defeitos; 5 dedos.
                if (fingers == 4 && area / Math.max(1, Imgproc.contourArea(hullPoints)) > 0.78) fingers = 5;
            }
            var moments = Imgproc.moments(contour);
            Point center = moments.m00 == 0
                ? new Point(bounds.x + bounds.width / 2.0, bounds.y + bounds.height / 2.0)
                : new Point(moments.m10 / moments.m00, moments.m01 / moments.m00);
            return new DetectedHand(center, bounds, area, fingers,
                List.of(pts), List.of(hullPts));
        } finally { hullIdx.release(); defects.release(); hullPoints.release(); }
    }

    private static double angle(Point a, Point b, Point c) {
        double ab = Math.hypot(a.x - b.x, a.y - b.y);
        double cb = Math.hypot(c.x - b.x, c.y - b.y);
        if (ab == 0 || cb == 0) return 180;
        double dot = (a.x - b.x) * (c.x - b.x) + (a.y - b.y) * (c.y - b.y);
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot / (ab * cb)))));
    }

    @Override public Optional<Mat> lastMask() { return mask.empty() ? Optional.empty() : Optional.of(mask); }
    @Override public void close() { mask.release(); }
}
