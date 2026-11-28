package com.levelup.api.dtos;

public record AreaSlotsDTO(
        long used,
        Integer limit,
        Integer remaining
) {
}
