package com.narutovision.vision;

import java.util.Optional;
import org.opencv.core.Mat;

/** Strategy de deteccao: troque a implementacao sem tocar no restante. */
public interface HandDetector extends AutoCloseable {
    Optional<DetectedHand> detect(Mat bgrFrame);
    /** Amostra a pele no centro do frame para calibrar os limiares. */
    default void calibrate(Mat bgrFrame) {}
    /** Mascara binaria do ultimo frame (para debug); pode ser vazia. */
    default Optional<Mat> lastMask() { return Optional.empty(); }
    @Override default void close() {}
}
