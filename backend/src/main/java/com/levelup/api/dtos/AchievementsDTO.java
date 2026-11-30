package com.levelup.api.dtos;

import java.util.List;

public record AchievementsDTO(List<AchievementDTO> achievements, List<AchievementDTO> newlyUnlocked) {
}
