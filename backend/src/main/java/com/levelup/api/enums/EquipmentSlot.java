package com.levelup.api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public enum EquipmentSlot {
    CAPACETE,
    ARMADURA,
    CALCA,
    BOTA,
    ARMA,
    CENARIO,
    PET,
    CASA;

    @JsonCreator
    public static EquipmentSlot fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        try {
            return EquipmentSlot.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            String validValues = Arrays.stream(values())
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw new IllegalArgumentException(
                    "Slot de equipamento inválido: '" + value + "'. Valores aceitos: " + validValues + "."
            );
        }
    }
}
