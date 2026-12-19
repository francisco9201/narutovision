package com.narutovision.jutsu;

import com.narutovision.gesture.HandGesture;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * Maquina de estados de ativacao: exige gesto estavel por N frames e aplica
 * cooldown apos disparar. Relogio injetavel para testes deterministicos.
 */
public final class JutsuActivation {
    private final int confirmFrames;
    private final long cooldownMillis;
    private final LongSupplier clock;
    private HandGesture candidate;
    private int streak;
    private long cooldownUntil;
    private HandGesture lastFired;

    public JutsuActivation(int confirmFrames, long cooldownMillis) {
        this(confirmFrames, cooldownMillis, System::currentTimeMillis);
    }
    public JutsuActivation(int confirmFrames, long cooldownMillis, LongSupplier clock) {
        if (confirmFrames < 1) throw new IllegalArgumentException("confirmFrames >= 1");
        this.confirmFrames = confirmFrames;
        this.cooldownMillis = cooldownMillis;
        this.clock = clock;
    }

    /** Retorna o gesto apenas no frame em que ele e confirmado. */
    public Optional<HandGesture> update(Optional<HandGesture> gesture) {
        long now = clock.getAsLong();
        if (gesture.isEmpty()) { candidate = null; streak = 0; lastFired = null; return Optional.empty(); }
        HandGesture g = gesture.get();
        if (g == candidate) streak++; else { candidate = g; streak = 1; }
        if (streak >= confirmFrames && now >= cooldownUntil && g != lastFired) {
            lastFired = g;
            cooldownUntil = now + cooldownMillis;
            streak = 0;
            return Optional.of(g);
        }
        if (g != lastFired && now >= cooldownUntil) lastFired = null;
        return Optional.empty();
    }

    /** Progresso 0..1 da confirmacao do gesto atual. */
    public double progress() {
        if (candidate == null || clock.getAsLong() < cooldownUntil) return 0;
        return Math.min(1.0, (double) streak / confirmFrames);
    }
    public long cooldownRemainingMillis() {
        return Math.max(0, cooldownUntil - clock.getAsLong());
    }
    public Optional<HandGesture> candidate() { return Optional.ofNullable(candidate); }
    public void reset() { candidate = null; streak = 0; lastFired = null; cooldownUntil = 0; }
}
