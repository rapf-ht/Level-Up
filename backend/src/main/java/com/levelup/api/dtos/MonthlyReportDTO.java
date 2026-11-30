package com.levelup.api.dtos;

import java.util.List;

/** Relatório do mês (vantagem do Patrono): o que foi feito em cada área no mês e comparação com o mês anterior. */
public record MonthlyReportDTO(
        String month,
        int completed,
        int missed,
        int xp,
        int gold,
        int previousMonthXp,
        List<AreaReportDTO> areas
) {
    public record AreaReportDTO(String slug, String label, String color, int completed, int missed, int xp, int gold) {
    }
}
