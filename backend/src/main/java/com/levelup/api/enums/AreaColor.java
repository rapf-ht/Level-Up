package com.levelup.api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public enum AreaColor {
    ROSA,
    ROXO,
    AZUL,
    CIANO,
    VERDE,
    LIMA,
    LARANJA,
    CINZA,
    OUTROS;

    public boolean isSelectableByUser() {
        return this != OUTROS;
    }

    @JsonCreator
    public static AreaColor fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        try {
            return AreaColor.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            String validValues = Arrays.stream(values())
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw new IllegalArgumentException(
                    "Cor inválida: '" + value + "'. Valores aceitos: " + validValues + "."
            );
        }
    }
}
