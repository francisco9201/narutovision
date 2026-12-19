package com.narutovision.jutsu;

import java.util.Objects;

public record Jutsu(String name, Element element) {
    public Jutsu {
        Objects.requireNonNull(name);
        Objects.requireNonNull(element);
        if (name.isBlank()) throw new IllegalArgumentException("name vazio");
    }
}
