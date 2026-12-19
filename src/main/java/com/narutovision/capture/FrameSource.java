package com.narutovision.capture;

import org.opencv.core.Mat;

/** Fonte de frames (webcam hoje; arquivo/stream amanha, sem mudar o app). */
public interface FrameSource extends AutoCloseable {
    /** Preenche frame e retorna true; false se nao ha frame disponivel. */
    boolean read(Mat frame);
    boolean isOpen();
    @Override void close();
}
