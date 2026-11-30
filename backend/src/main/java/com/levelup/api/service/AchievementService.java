package com.levelup.api.service;

import com.levelup.api.dtos.*;
import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

// Conquistas: calculadas a partir do progresso real e guardadas quando desbloqueadas
@Service
@RequiredArgsConstructor
public class AchievementService {

    private final AccountRepository accountRepository;
    private final AccomplishRepository accomplishRepository;
    private final AccountAchievementRepository accountAchievementRepository;
    private final GuildRepository guildRepository;
    private final Clock clock;

    // Códigos das conquistas já alcançadas, sem gravar nada (para o perfil público:
    // assim o aviso de "conquista desbloqueada" fica para o próprio jogador)
    @Transactional(readOnly = true)
    public List<String> earnedCodes(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
        Set<Achievement> earned = EnumSet.noneOf(Achievement.class);
        accountAchievementRepository.findAllByAccount_IdAccount(accountId).forEach(a -> earned.add(a.getAchievement()));
        reached(account).forEach((achievement, ok) -> { if (ok) earned.add(achievement); });
        return earned.stream().map(Achievement::getCode).toList();
    }

    @Transactional
    public AchievementsDTO evaluate(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));

        Map<Achievement, AccountAchievement> saved = new EnumMap<>(Achievement.class);
        accountAchievementRepository.findAllByAccount_IdAccount(accountId)
                .forEach(a -> saved.put(a.getAchievement(), a));
        Map<Achievement, Boolean> reached = reached(account);

        LocalDateTime now = LocalDateTime.now(clock);
        List<AchievementDTO> newly = new ArrayList<>();
        for (Achievement achievement : Achievement.values()) {
            if (saved.containsKey(achievement) || !reached.get(achievement)) continue;
            AccountAchievement unlocked = accountAchievementRepository.save(new AccountAchievement(account, achievement, now));
            saved.put(achievement, unlocked);
            newly.add(toDto(achievement, unlocked));
        }

        List<AchievementDTO> all = Arrays.stream(Achievement.values())
                .map(a -> toDto(a, saved.get(a)))
                .toList();
        return new AchievementsDTO(all, newly);
    }

    private Map<Achievement, Boolean> reached(Account account) {
        Long accountId = account.getIdAccount();

        Set<LocalDate> days = new HashSet<>();
        accomplishRepository.findCompletedTimesByAccounts(List.of(accountId))
                .forEach(row -> days.add(((LocalDateTime) row[1]).toLocalDate()));
        Map<String, Long> byArea = new HashMap<>();
        accomplishRepository.countCompletedByArea(accountId)
                .forEach(row -> byArea.merge(String.valueOf(row[0]).toLowerCase(Locale.ROOT), ((Number) row[1]).longValue(), Long::sum));
        long completed = byArea.values().stream().mapToLong(Long::longValue).sum();
        int record = PlayerService.recordStreak(days);
        long gold = Math.max(accomplishRepository.sumGoldEarned(accountId),
                account.getGcAmount() == null ? 0 : account.getGcAmount());

        Map<Achievement, Boolean> reached = new EnumMap<>(Achievement.class);
        reached.put(Achievement.PRIMEIRA, completed >= 1);
        reached.put(Achievement.SEMANA, record >= 7);
        reached.put(Achievement.MES, record >= 30);
        reached.put(Achievement.CEM, completed >= 100);
        reached.put(Achievement.RICO, gold >= 1000);
        reached.put(Achievement.GUILDA, guildRepository.existsByLeader_IdAccount(accountId));
        reached.put(Achievement.ESTUDOS, byArea.getOrDefault("estudos", 0L) >= 50);
        reached.put(Achievement.SAUDE, byArea.getOrDefault("saude", 0L) >= 50);
        return reached;
    }

    private AchievementDTO toDto(Achievement achievement, AccountAchievement unlocked) {
        return new AchievementDTO(achievement.getCode(), achievement.getTitle(), achievement.getDescription(),
                unlocked != null, unlocked != null ? unlocked.getUnlockedAt() : null);
    }
}
