package com.narutovision.jutsu;

import com.narutovision.gesture.HandGesture;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Mapa gesto -> jutsu. Extensivel: registre novos pares sem tocar no nucleo. */
public final class JutsuRegistry {
    private final Map<HandGesture, Jutsu> map = new EnumMap<>(HandGesture.class);

    public JutsuRegistry register(HandGesture gesture, Jutsu jutsu) {
        map.put(gesture, jutsu);
        return this;
    }
    public Optional<Jutsu> find(HandGesture gesture) { return Optional.ofNullable(map.get(gesture)); }
    public Map<HandGesture, Jutsu> all() { return Map.copyOf(map); }

    public static JutsuRegistry defaults() {
        return new JutsuRegistry()
            .register(HandGesture.FIST, new Jutsu("Taijutsu: Shishi Rendan", Element.IMPACT))
            .register(HandGesture.ONE, new Jutsu("Doton: Doryuheki", Element.EARTH))
            .register(HandGesture.TWO, new Jutsu("Katon: Gokakyu no Jutsu", Element.FIRE))
            .register(HandGesture.THREE, new Jutsu("Suiton: Suiryudan no Jutsu", Element.WATER))
            .register(HandGesture.FOUR, new Jutsu("Ninjutsu: Kage Bunshin no Jutsu", Element.CLONES))
            .register(HandGesture.OPEN_HAND, new Jutsu("Ninjutsu: Rasengan", Element.SPIRAL));
    }
}
