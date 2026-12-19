package com.narutovision.capture;

import com.narutovision.config.AppConfig;
import org.opencv.core.Mat;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

public final class WebcamCapture implements FrameSource {
    private final VideoCapture capture;

    public WebcamCapture(AppConfig config) {
        capture = new VideoCapture(config.cameraIndex());
        if (capture.isOpened()) {
            capture.set(Videoio.CAP_PROP_FRAME_WIDTH, config.width());
            capture.set(Videoio.CAP_PROP_FRAME_HEIGHT, config.height());
            capture.set(Videoio.CAP_PROP_BUFFERSIZE, 1); // menos latencia
        }
    }
    @Override public boolean read(Mat frame) { return capture.isOpened() && capture.read(frame) && !frame.empty(); }
    @Override public boolean isOpen() { return capture.isOpened(); }
    @Override public void close() { capture.release(); }
}
