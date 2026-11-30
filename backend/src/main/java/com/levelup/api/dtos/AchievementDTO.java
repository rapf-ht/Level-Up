package com.levelup.api.dtos;

import java.time.LocalDateTime;

public record AchievementDTO(String code, String title, String description, boolean earned, LocalDateTime unlockedAt) {
}
