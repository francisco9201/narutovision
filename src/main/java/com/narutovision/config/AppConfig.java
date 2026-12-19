package com.narutovision.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Configuracao externa e imutavel da aplicacao. */
public final class AppConfig {
    private final int cameraIndex, width, height, confirmFrames, smoothingWindow;
    private final long cooldownMillis, effectMillis;
    private final boolean mirror, debug;
    private final double minHandAreaRatio, maxHandAreaRatio;

    private AppConfig(Builder b) {
        cameraIndex = b.cameraIndex; width = b.width; height = b.height;
        confirmFrames = b.confirmFrames; smoothingWindow = b.smoothingWindow;
        cooldownMillis = b.cooldownMillis; effectMillis = b.effectMillis;
        mirror = b.mirror; debug = b.debug;
        minHandAreaRatio = b.minHandAreaRatio; maxHandAreaRatio = b.maxHandAreaRatio;
        if (width <= 0 || height <= 0 || confirmFrames < 1 || smoothingWindow < 1)
            throw new IllegalArgumentException("Dimensoes e janelas devem ser positivas.");
        if (minHandAreaRatio < 0 || maxHandAreaRatio > 1 || minHandAreaRatio >= maxHandAreaRatio)
            throw new IllegalArgumentException("Faixa de area da mao invalida.");
    }

    public int cameraIndex() { return cameraIndex; }
    public int width() { return width; }
    public int height() { return height; }
    public int confirmFrames() { return confirmFrames; }
    public int smoothingWindow() { return smoothingWindow; }
    public long cooldownMillis() { return cooldownMillis; }
    public long effectMillis() { return effectMillis; }
    public boolean mirror() { return mirror; }
    public boolean debug() { return debug; }
    public double minHandAreaRatio() { return minHandAreaRatio; }
    public double maxHandAreaRatio() { return maxHandAreaRatio; }

    public static Builder builder() { return new Builder(); }
    public static AppConfig defaults() { return builder().build(); }

    /** Le narutovision.properties (se existir) e sobrescreve com --chave=valor. */
    public static AppConfig load(String[] args) {
        Builder b = builder();
        Path file = Path.of("narutovision.properties");
        if (Files.isRegularFile(file)) {
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
                p.forEach((k, v) -> b.apply(String.valueOf(k).trim(), String.valueOf(v).trim()));
            } catch (IOException e) {
                System.err.println("Aviso: nao foi possivel ler " + file + ": " + e.getMessage());
            }
        }
        for (String arg : args) {
            if (arg.startsWith("--") && arg.contains("=")) {
                int i = arg.indexOf('=');
                b.apply(arg.substring(2, i), arg.substring(i + 1));
            } else if (arg.equals("--debug")) b.debug = true;
            else if (arg.equals("--no-mirror")) b.mirror = false;
        }
        return b.build();
    }

    public static final class Builder {
        private int cameraIndex = 0, width = 1280, height = 720, confirmFrames = 12, smoothingWindow = 7;
        private long cooldownMillis = 1500, effectMillis = 2200;
        private boolean mirror = true, debug = false;
        private double minHandAreaRatio = 0.008, maxHandAreaRatio = 0.55;

        public Builder cameraIndex(int v) { cameraIndex = v; return this; }
        public Builder width(int v) { width = v; return this; }
        public Builder height(int v) { height = v; return this; }
        public Builder confirmFrames(int v) { confirmFrames = v; return this; }
        public Builder smoothingWindow(int v) { smoothingWindow = v; return this; }
        public Builder cooldownMillis(long v) { cooldownMillis = v; return this; }
        public Builder effectMillis(long v) { effectMillis = v; return this; }
        public Builder mirror(boolean v) { mirror = v; return this; }
        public Builder debug(boolean v) { debug = v; return this; }

        void apply(String key, String value) {
            try {
                switch (key) {
                    case "camera.index" -> cameraIndex = Integer.parseInt(value);
                    case "camera.width" -> width = Integer.parseInt(value);
                    case "camera.height" -> height = Integer.parseInt(value);
                    case "gesture.confirmFrames" -> confirmFrames = Integer.parseInt(value);
                    case "gesture.smoothingWindow" -> smoothingWindow = Integer.parseInt(value);
                    case "jutsu.cooldownMillis" -> cooldownMillis = Long.parseLong(value);
                    case "jutsu.effectMillis" -> effectMillis = Long.parseLong(value);
                    case "view.mirror" -> mirror = Boolean.parseBoolean(value);
                    case "view.debug" -> debug = Boolean.parseBoolean(value);
                    case "vision.minHandAreaRatio" -> minHandAreaRatio = Double.parseDouble(value);
                    case "vision.maxHandAreaRatio" -> maxHandAreaRatio = Double.parseDouble(value);
                    default -> System.err.println("Aviso: configuracao desconhecida ignorada: " + key);
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Valor invalido para " + key + ": " + value, e);
            }
        }
        public AppConfig build() { return new AppConfig(this); }
    }
}
