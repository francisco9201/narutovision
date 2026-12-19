package com.narutovision.render;

import com.narutovision.jutsu.Jutsu;
import org.opencv.core.Mat;
import org.opencv.core.Point;

/** Strategy de efeito visual. Novos jutsus registram um renderer novo. */
public interface EffectRenderer {
    void start(Jutsu jutsu, Point center, int radius);
    void render(Mat frame, double dtSeconds);
    boolean isActive();
    void stop();
}
