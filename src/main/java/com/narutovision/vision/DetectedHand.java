package com.narutovision.vision;

import com.narutovision.gesture.HandGesture;
import java.util.List;
import java.util.Optional;
import org.opencv.core.Point;
import org.opencv.core.Rect;

/** Resultado imutavel da deteccao; nao segura Mats nativos. */
public record DetectedHand(Point center, Rect bounds, double area, int fingerCount,
                           List<Point> contour, List<Point> hull) {
    public Optional<HandGesture> gesture() { return HandGesture.fromFingerCount(fingerCount); }
    public int radius() { return Math.max(30, Math.max(bounds.width, bounds.height) / 2); }
}
