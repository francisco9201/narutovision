package com.narutovision.gesture;

import java.util.Optional;

public enum HandGesture {
    FIST(0, "Punho fechado"), ONE(1, "1 dedo"), TWO(2, "2 dedos"),
    THREE(3, "3 dedos"), FOUR(4, "4 dedos"), OPEN_HAND(5, "Mao aberta");

    private final int fingers;
    private final String label;
    HandGesture(int fingers, String label) { this.fingers = fingers; this.label = label; }
    public int fingers() { return fingers; }
    public String label() { return label; }

    public static Optional<HandGesture> fromFingerCount(int count) {
        for (HandGesture g : values()) if (g.fingers == count) return Optional.of(g);
        return Optional.empty();
    }
}
