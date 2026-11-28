package com.levelup.api.dtos;

public record UndoCompletionDTO(
        Long idAccomplish,
        Long idQuest,
        int xpReverted,
        int gcReverted,
        AccountDTO account
) {
}
