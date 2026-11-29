package com.levelup.api.dtos;

import com.levelup.api.entities.Area;
import com.levelup.api.enums.AreaColor;

public record AreaDTO(
        Long idArea,
        String slug,
        String label,
        AreaColor color,
        String hint,
        boolean custom,
        Long idAccount
) {
    public static AreaDTO fromEntity(Area area) {
        return new AreaDTO(
                area.getIdArea(),
                area.getSlug(),
                area.getLabel(),
                area.getColor(),
                area.getHint(),
                Boolean.TRUE.equals(area.getCustom()),
                area.getAccount() != null ? area.getAccount().getIdAccount() : null
        );
    }
}
