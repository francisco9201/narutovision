package com.narutovision.gesture;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Suavizacao temporal com histerese: so aceita um gesto quando ele e a moda
 * da janela e representa pelo menos metade das amostras. Isso elimina o
 * tremor tipico da contagem de dedos frame a frame.
 */
public final class GestureSmoother {
    private final int window;
    private final Deque<Integer> samples = new ArrayDeque<>();
    private HandGesture current;

    public GestureSmoother(int window) {
        if (window < 1) throw new IllegalArgumentException("window deve ser >= 1");
        this.window = window;
    }

    public Optional<HandGesture> push(Optional<HandGesture> detected) {
        if (detected.isEmpty()) { // mao sumiu: limpa rapido, sem gesto fantasma
            samples.clear();
            current = null;
            return Optional.empty();
        }
        samples.addLast(detected.get().fingers());
        while (samples.size() > window) samples.removeFirst();

        int[] counts = new int[6];
        for (int s : samples) counts[s]++;
        int best = 0;
        for (int i = 1; i < counts.length; i++) if (counts[i] > counts[best]) best = i;

        int needed = Math.max(1, (samples.size() + 1) / 2);
        if (counts[best] >= needed) current = HandGesture.fromFingerCount(best).orElse(current);
        return Optional.ofNullable(current);
    }

    public void reset() { samples.clear(); current = null; }
}
