package com.narutovision.capture;

import com.narutovision.config.AppConfig;
import org.opencv.core.Mat;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

/**
 * Captura da webcam com fallback de backend e de indice.
 * No Windows, o backend padrao as vezes abre a camera mas nao entrega
 * frames; DirectShow (CAP_DSHOW) e Media Foundation (CAP_MSMF) sao
 * tentados em seguida, e depois os indices vizinhos.
 */
public final class WebcamCapture implements FrameSource {
    private final VideoCapture capture;
    private final int openedIndex;

    public WebcamCapture(AppConfig config) {
        int[] backends = {Videoio.CAP_DSHOW, Videoio.CAP_MSMF, Videoio.CAP_ANY};
        VideoCapture found = null;
        int foundIndex = -1;
        outer:
        for (int offset = 0; offset <= 2; offset++) {
            int index = config.cameraIndex() + offset;
            for (int backend : backends) {
                VideoCapture candidate = new VideoCapture(index, backend);
                if (candidate.isOpened() && deliversFrames(candidate)) {
                    found = candidate;
                    foundIndex = index;
                    System.out.println("Camera aberta: indice " + index + ", backend " + backend);
                    break outer;
                }
                candidate.release();
            }
        }
        capture = found != null ? found : new VideoCapture();
        openedIndex = foundIndex;
        if (capture.isOpened()) {
            // Nao forcar resolucao: algumas webcams param de entregar
            // frames se o tamanho pedido nao for suportado.
            capture.set(Videoio.CAP_PROP_BUFFERSIZE, 1); // menos latencia
            System.out.println("Resolucao da camera: " + (int) capture.get(Videoio.CAP_PROP_FRAME_WIDTH)
                + "x" + (int) capture.get(Videoio.CAP_PROP_FRAME_HEIGHT));
        } else {
            System.out.println("Nenhuma camera entregou imagens nos indices "
                + config.cameraIndex() + " a " + (config.cameraIndex() + 2) + ".");
        }
    }

    /** Confirma que a camera entrega frames de verdade, nao so abre. */
    private static boolean deliversFrames(VideoCapture candidate) {
        Mat probe = new Mat();
        try {
            for (int i = 0; i < 60; i++) {
                if (candidate.read(probe) && !probe.empty()) return true;
            }
            return false;
        } finally {
            probe.release();
        }
    }

    public int openedIndex() { return openedIndex; }
    @Override public boolean read(Mat frame) { return capture.isOpened() && capture.read(frame) && !frame.empty(); }
    @Override public boolean isOpen() { return capture.isOpened(); }
    @Override public void close() { capture.release(); }
}
