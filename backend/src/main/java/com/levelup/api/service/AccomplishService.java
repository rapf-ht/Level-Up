package com.levelup.api.service;

import com.levelup.api.dtos.AccomplishDTO;
import com.levelup.api.dtos.AccountDTO;
import com.levelup.api.dtos.PunishmentResultDTO;
import com.levelup.api.dtos.QuestCompletionDTO;
import com.levelup.api.dtos.QuestStatsDTO;
import com.levelup.api.dtos.UndoCompletionDTO;
import com.levelup.api.entities.Accomplish;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Area;
import com.levelup.api.entities.Quest;
import com.levelup.api.enums.AccomplishStatus;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.enums.MissionType;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccomplishRepository;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.QuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AccomplishService {

    public static final int MAX_HP = 100;
    public static final int LEVEL_UP_XP_MULTIPLIER = 100;
    public static final int LEVEL_UP_GOLD_BONUS = 50;
    // Castigo das diárias: conta no máximo os últimos 7 dias sem abrir o app.
    // O dano é somado e aplicado de uma vez, então o jogador morre no máximo uma vez (perde no máximo 1 nível).
    public static final int MAX_DAILY_CHECK_LOOKBACK_DAYS = 7;
    public static final double CLASS_REWARD_BONUS_MULTIPLIER = 1.2;
    public static final double WARRIOR_DAMAGE_MULTIPLIER = 0.8;
    // Hábitos podem ser registrados quantas vezes a pessoa quiser, mas só o primeiro registro do dia rende XP e ouro
    public static final int HABIT_DAILY_REWARD_LIMIT = 1;

    private final AccomplishRepository accomplishRepository;
    private final AccountRepository accountRepository;
    private final QuestService questService;
    private final QuestRepository questRepository;
    private final Clock clock;

    @Transactional
    public AccomplishDTO startQuest(Long accountId, Long questId) {
        Account account = findAccountOrThrow(accountId);
        Quest quest = questService.findAccessibleQuestOrThrow(accountId, questId);

        if (accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                accountId, questId, AccomplishStatus.PENDING)) {
            throw new ConflictException("Esta missão já está em andamento na sua jornada.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        validateActionEligibility(accountId, quest, now);

        Accomplish accomplish = new Accomplish();
        accomplish.setQuest(quest);
        accomplish.setAccount(account);
        accomplish.setStatus(AccomplishStatus.PENDING);
        accomplish.setXpEarned(0);
        accomplish.setGcEarned(0);
        accomplish.setHpLost(0);
        accomplish.setCreatedAt(now);

        return AccomplishDTO.fromEntity(accomplishRepository.save(accomplish));
    }

    @Transactional
    public QuestCompletionDTO completeQuest(Long accountId, Long questId) {
        Account account = findAccountOrThrow(accountId);
        Quest quest = questService.findAccessibleQuestOrThrow(accountId, questId);

        LocalDateTime now = LocalDateTime.now(clock);
        validateActionEligibility(accountId, quest, now);

        Accomplish accomplish = findOrCreatePendingAccomplish(account, quest, now);

        boolean rewarded = !habitRewardLimitReached(accountId, quest, now);
        int xpEarned = rewarded ? calculateXpReward(account, quest) : 0;
        int gcEarned = rewarded ? calculateGoldReward(account, quest) : 0;

        accomplish.setStatus(AccomplishStatus.COMPLETED);
        accomplish.setXpEarned(xpEarned);
        accomplish.setGcEarned(gcEarned);
        accomplish.setHpLost(0);
        accomplish.setCompletedAt(now);

        account.setXpAmount(safeInt(account.getXpAmount(), 0) + xpEarned);
        account.setGcAmount(safeInt(account.getGcAmount(), 0) + gcEarned);

        int level = Math.max(1, safeInt(account.getLevel(), 1));
        account.setLevel(level);

        int maxHp = Math.max(1, safeInt(account.getMaxHp(), MAX_HP));
        int levelsGained = 0;
        int levelUpGoldBonus = 0;

        while (account.getXpAmount() >= account.getLevel() * LEVEL_UP_XP_MULTIPLIER) {
            int xpNeeded = account.getLevel() * LEVEL_UP_XP_MULTIPLIER;
            account.setXpAmount(account.getXpAmount() - xpNeeded);
            account.setLevel(account.getLevel() + 1);
            account.setHpAmount(maxHp);
            account.setGcAmount(account.getGcAmount() + LEVEL_UP_GOLD_BONUS);
            levelsGained++;
            levelUpGoldBonus += LEVEL_UP_GOLD_BONUS;
        }

        Accomplish savedAccomplish = accomplishRepository.save(accomplish);
        Account savedAccount = accountRepository.save(account);

        return new QuestCompletionDTO(
                AccomplishDTO.fromEntity(savedAccomplish),
                xpEarned,
                gcEarned,
                levelsGained > 0,
                levelsGained,
                levelUpGoldBonus,
                AccountDTO.fromEntity(savedAccount)
        );
    }

    @Transactional
    public UndoCompletionDTO undoCompletion(Long accountId, Long idAccomplish) {
        Account account = findAccountOrThrow(accountId);
        Accomplish accomplish = accomplishRepository.findByIdAndAccountIdWithQuest(idAccomplish, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de conclusão não encontrado."));

        if (accomplish.getStatus() != AccomplishStatus.COMPLETED) {
            throw new BusinessException("Apenas conclusões realizadas podem ser desfeitas.");
        }

        int xpReverted = Math.max(0, safeInt(accomplish.getXpEarned(), 0));
        int gcReverted = Math.max(0, safeInt(accomplish.getGcEarned(), 0));

        int remainingXpToRevert = xpReverted;
        int currentLevel = Math.max(1, safeInt(account.getLevel(), 1));
        int currentXp = Math.max(0, safeInt(account.getXpAmount(), 0));
        int bonusGoldToRevert = 0;

        while (remainingXpToRevert > currentXp && currentLevel > 1) {
            remainingXpToRevert -= currentXp;
            currentLevel--;
            currentXp = currentLevel * LEVEL_UP_XP_MULTIPLIER;
            bonusGoldToRevert += LEVEL_UP_GOLD_BONUS;
        }

        int previousGold = safeInt(account.getGcAmount(), 0);
        // Sem o ouro ganho, desfazer deixaria a pessoa com o que comprou e sem pagar (dava para repetir sem fim)
        if (previousGold < gcReverted + bonusGoldToRevert) {
            throw new BusinessException("O ouro desta missão já foi gasto, então ela não pode mais ser desfeita.");
        }
        int newGold = previousGold - gcReverted - bonusGoldToRevert;
        int actualGcReverted = previousGold - newGold;

        account.setLevel(currentLevel);
        account.setXpAmount(Math.max(0, currentXp - remainingXpToRevert));
        account.setGcAmount(newGold);

        Long questId = accomplish.getQuest().getIdQuest();
        accomplishRepository.delete(accomplish);
        Account savedAccount = accountRepository.save(account);

        return new UndoCompletionDTO(
                idAccomplish,
                questId,
                xpReverted,
                actualGcReverted,
                AccountDTO.fromEntity(savedAccount)
        );
    }

    @Transactional
    public PunishmentResultDTO failQuest(Long accountId, Long questId) {
        Account account = findAccountOrThrow(accountId);
        Quest quest = questService.findAccessibleQuestOrThrow(accountId, questId);

        if (quest.getMissionType() == MissionType.HABITO) {
            throw new BusinessException("Hábitos não sofrem falha automática ou manual.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        validateFailEligibility(accountId, quest, now);

        Accomplish accomplish = findOrCreatePendingAccomplish(account, quest, now);

        int damage = calculateDamage(account, quest.getDifficulty().getHpPenalty());
        accomplish.setStatus(AccomplishStatus.FAILED);
        accomplish.setXpEarned(0);
        accomplish.setGcEarned(0);
        accomplish.setHpLost(damage);
        accomplish.setFailedAt(now);

        DamageOutcome outcome = applyPunishment(account, damage);

        accomplishRepository.save(accomplish);
        Account savedAccount = accountRepository.save(account);

        return new PunishmentResultDTO(
                1,
                List.of(quest.getIdQuest()),
                damage,
                outcome.died(),
                outcome.levelLost(),
                outcome.newLevel(),
                outcome.xpLost(),
                0,
                AccountDTO.fromEntity(savedAccount)
        );
    }

    @Transactional
    public PunishmentResultDTO checkFailedDailies(Long accountId) {
        Account account = findAccountOrThrow(accountId);
        LocalDate today = LocalDate.now(clock);
        LocalDate lastCheck = account.getLastDailyCheck();
        int currentLevel = Math.max(1, safeInt(account.getLevel(), 1));

        if (lastCheck == null) {
            account.setLastDailyCheck(today);
            Account savedAccount = accountRepository.save(account);
            return emptyPunishmentResult(currentLevel, savedAccount);
        }

        if (!lastCheck.isBefore(today)) {
            return emptyPunishmentResult(currentLevel, account);
        }

        LocalDate earliestCheck = today.minusDays(MAX_DAILY_CHECK_LOOKBACK_DAYS);
        LocalDate effectiveStart = lastCheck.isBefore(earliestCheck) ? earliestCheck : lastCheck;
        LocalDateTime startOfToday = today.atStartOfDay();
        List<Quest> candidateDailies = questRepository.findAccountDailiesCreatedBefore(accountId, startOfToday);

        if (candidateDailies.isEmpty()) {
            account.setLastDailyCheck(today);
            Account savedAccount = accountRepository.save(account);
            return emptyPunishmentResult(currentLevel, savedAccount);
        }

        List<Accomplish> relevantRecords = accomplishRepository.findRelevantForDailyCheck(
                accountId, effectiveStart.atStartOfDay(), startOfToday);
        Map<LocalDate, Set<Long>> processedByDay = new HashMap<>();
        Map<Long, Accomplish> pendingByQuest = new HashMap<>();

        if (relevantRecords != null) {
            for (Accomplish record : relevantRecords) {
                Long questId = record.getQuest().getIdQuest();
                if (record.getStatus() == AccomplishStatus.COMPLETED && record.getCompletedAt() != null) {
                    processedByDay
                            .computeIfAbsent(record.getCompletedAt().toLocalDate(), ignored -> new HashSet<>())
                            .add(questId);
                } else if (record.getStatus() == AccomplishStatus.FAILED && record.getFailedAt() != null) {
                    processedByDay
                            .computeIfAbsent(record.getFailedAt().toLocalDate(), ignored -> new HashSet<>())
                            .add(questId);
                } else if (record.getStatus() == AccomplishStatus.PENDING) {
                    pendingByQuest.putIfAbsent(questId, record);
                }
            }
        }

        List<Accomplish> failuresToSave = new ArrayList<>();
        List<Long> failedQuestIds = new ArrayList<>();
        int totalDamage = 0;

        for (LocalDate day = effectiveStart; day.isBefore(today); day = day.plusDays(1)) {
            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime dayEnd = day.plusDays(1).atStartOfDay();
            Set<Long> processedQuestIds = processedByDay.get(day);

            for (Quest daily : candidateDailies) {
                if (daily.getCreatedAt() != null && !daily.getCreatedAt().isBefore(dayEnd)) {
                    continue;
                }
                if (processedQuestIds != null && processedQuestIds.contains(daily.getIdQuest())) {
                    continue;
                }

                int damage = calculateDamage(account, daily.getDifficulty().getHpPenalty());
                Accomplish failure = null;
                Accomplish pending = pendingByQuest.get(daily.getIdQuest());
                if (pending != null && (pending.getCreatedAt() == null
                        || pending.getCreatedAt().isBefore(dayEnd))) {
                    failure = pending;
                    pendingByQuest.remove(daily.getIdQuest());
                }

                if (failure == null) {
                    failure = new Accomplish();
                    failure.setQuest(daily);
                    failure.setAccount(account);
                    failure.setCreatedAt(dayStart);
                }

                failure.setStatus(AccomplishStatus.FAILED);
                failure.setXpEarned(0);
                failure.setGcEarned(0);
                failure.setHpLost(damage);
                failure.setFailedAt(day.atTime(23, 59, 59));

                failuresToSave.add(failure);
                failedQuestIds.add(daily.getIdQuest());
                totalDamage += damage;
            }
        }

        account.setLastDailyCheck(today);

        if (failuresToSave.isEmpty()) {
            Account savedAccount = accountRepository.save(account);
            return emptyPunishmentResult(currentLevel, savedAccount);
        }

        // Escudo de HP: cada escudo segura uma diária esquecida, começando pelas de maior dano
        ShieldRules.refresh(account, today);
        int shieldsUsed = 0;
        List<Accomplish> byDamage = new ArrayList<>(failuresToSave);
        byDamage.sort(java.util.Comparator.comparingInt((Accomplish f) -> safeInt(f.getHpLost(), 0)).reversed());
        for (Accomplish failure : byDamage) {
            if (account.getShieldCharges() <= 0) break;
            int hpLost = safeInt(failure.getHpLost(), 0);
            if (hpLost <= 0) continue;
            totalDamage -= hpLost;
            failure.setHpLost(0);
            account.setShieldCharges(account.getShieldCharges() - 1);
            shieldsUsed++;
        }

        DamageOutcome outcome = applyPunishment(account, totalDamage);
        accomplishRepository.saveAll(failuresToSave);
        Account savedAccount = accountRepository.save(account);

        return new PunishmentResultDTO(
                failuresToSave.size(),
                failedQuestIds,
                totalDamage,
                outcome.died(),
                outcome.levelLost(),
                outcome.newLevel(),
                outcome.xpLost(),
                shieldsUsed,
                AccountDTO.fromEntity(savedAccount)
        );
    }

    @Transactional(readOnly = true)
    public List<AccomplishDTO> listByAccount(Long accountId, AccomplishStatus status) {
        List<Accomplish> records = status == null
                ? accomplishRepository.findAllByAccountIdWithQuest(accountId)
                : accomplishRepository.findByAccountIdAndStatusWithQuest(accountId, status);

        return records.stream()
                .map(AccomplishDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public QuestStatsDTO getStats(Long accountId, String areaSlug) {
        String normalizedArea = (areaSlug != null && !areaSlug.isBlank()) ? AreaService.slugify(areaSlug) : null;
        List<Accomplish> completed = accomplishRepository.findCompletedByAccountIdWithQuest(accountId);
        LocalDate today = LocalDate.now(clock);
        LocalDate startOfWeek = today.minusDays(today.getDayOfWeek().getValue() % 7);
        LocalDate previousWeekStart = startOfWeek.minusDays(7);

        Set<LocalDate> completedDays = new HashSet<>();
        int[] weeklyXp = new int[7];
        int previousWeekXp = 0;

        for (Accomplish accomplish : completed) {
            LocalDate completedDate = accomplish.getCompletedAt().toLocalDate();
            completedDays.add(completedDate);

            boolean matchesArea = normalizedArea == null
                    || (accomplish.getQuest().getArea() != null
                    && normalizedArea.equalsIgnoreCase(accomplish.getQuest().getArea().getSlug()));

            if (matchesArea) {
                int xp = safeInt(accomplish.getXpEarned(), 0) > 0
                        ? accomplish.getXpEarned()
                        : safeInt(accomplish.getQuest().getXpReward(), 0);

                if (!completedDate.isBefore(startOfWeek)) {
                    long dayIndex = ChronoUnit.DAYS.between(startOfWeek, completedDate);
                    if (dayIndex >= 0 && dayIndex < 7) {
                        weeklyXp[(int) dayIndex] += xp;
                    }
                } else if (!completedDate.isBefore(previousWeekStart)) {
                    previousWeekXp += xp;
                }
            }
        }

        int currentStreak = calculateCurrentStreak(completedDays, today);
        int recordStreak = calculateRecordStreak(completedDays);

        List<QuestStatsDTO.WeekDayStatusDTO> week = new ArrayList<>(7);
        List<Integer> weeklyXpDays = new ArrayList<>(7);
        int weeklyXpTotal = 0;

        for (int i = 0; i < 7; i++) {
            LocalDate day = startOfWeek.plusDays(i);
            week.add(new QuestStatsDTO.WeekDayStatusDTO(day, completedDays.contains(day), day.equals(today)));
            weeklyXpDays.add(weeklyXp[i]);
            weeklyXpTotal += weeklyXp[i];
        }

        return new QuestStatsDTO(
                currentStreak,
                recordStreak,
                week,
                weeklyXpDays,
                weeklyXpTotal,
                previousWeekXp
        );
    }

    private boolean habitRewardLimitReached(Long accountId, Quest quest, LocalDateTime now) {
        if (quest.getMissionType() != MissionType.HABITO || quest.getGroupPostId() != null) {
            return false;
        }
        LocalDateTime startOfToday = now.toLocalDate().atStartOfDay();
        long doneToday = accomplishRepository
                .countByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        accountId, quest.getIdQuest(), AccomplishStatus.COMPLETED, startOfToday, startOfToday.plusDays(1));
        return doneToday >= HABIT_DAILY_REWARD_LIMIT;
    }

    private void validateActionEligibility(Long accountId, Quest quest, LocalDateTime now) {
        MissionType type = quest.getMissionType() != null ? quest.getMissionType() : MissionType.AFAZER;

        if (quest.getGroupPostId() != null) {
            validateGroupQuest(accountId, quest, now);
            return;
        }

        if (type == MissionType.HABITO) {
            return;
        }

        if (type == MissionType.DIARIA) {
            LocalDateTime startOfToday = now.toLocalDate().atStartOfDay();
            LocalDateTime endOfToday = startOfToday.plusDays(1);
            if (accomplishRepository
                    .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                            accountId, quest.getIdQuest(), AccomplishStatus.COMPLETED, startOfToday, endOfToday)) {
                throw new ConflictException("Esta missão diária já foi concluída hoje.");
            }
            if (accomplishRepository
                    .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndFailedAtGreaterThanEqualAndFailedAtLessThan(
                            accountId, quest.getIdQuest(), AccomplishStatus.FAILED, startOfToday, endOfToday)) {
                throw new BusinessException("Esta missão diária já foi marcada como falha hoje.");
            }
            return;
        }

        if (accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                accountId, quest.getIdQuest(), AccomplishStatus.COMPLETED)) {
            throw new ConflictException("Esta missão já foi concluída.");
        }
        if (accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                accountId, quest.getIdQuest(), AccomplishStatus.FAILED)) {
            throw new BusinessException("Não é possível concluir uma missão que já falhou.");
        }
    }

    // Missão em grupo: um registro por dia, só até o prazo
    private void validateGroupQuest(Long accountId, Quest quest, LocalDateTime now) {
        if (quest.getGroupDeadline() != null && now.toLocalDate().isAfter(quest.getGroupDeadline())) {
            throw new BusinessException("O prazo desta missão em grupo já acabou.");
        }
        LocalDateTime startOfToday = now.toLocalDate().atStartOfDay();
        if (accomplishRepository
                .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        accountId, quest.getIdQuest(), AccomplishStatus.COMPLETED, startOfToday, startOfToday.plusDays(1))) {
            throw new ConflictException("Você já registrou esta missão em grupo hoje. Volte amanhã.");
        }
    }

    // Bônus fora das missões (ex.: meta da missão em grupo). Aplica subida de nível como numa conclusão.
    @Transactional
    public Account grantBonus(Long accountId, int xp, int gold) {
        Account account = findAccountOrThrow(accountId);
        account.setXpAmount(safeInt(account.getXpAmount(), 0) + xp);
        account.setGcAmount(safeInt(account.getGcAmount(), 0) + gold);
        account.setLevel(Math.max(1, safeInt(account.getLevel(), 1)));
        int maxHp = Math.max(1, safeInt(account.getMaxHp(), MAX_HP));
        while (account.getXpAmount() >= account.getLevel() * LEVEL_UP_XP_MULTIPLIER) {
            account.setXpAmount(account.getXpAmount() - account.getLevel() * LEVEL_UP_XP_MULTIPLIER);
            account.setLevel(account.getLevel() + 1);
            account.setHpAmount(maxHp);
            account.setGcAmount(account.getGcAmount() + LEVEL_UP_GOLD_BONUS);
        }
        return accountRepository.save(account);
    }

    private void validateFailEligibility(Long accountId, Quest quest, LocalDateTime now) {
        MissionType type = quest.getMissionType() != null ? quest.getMissionType() : MissionType.AFAZER;

        if (type == MissionType.DIARIA) {
            LocalDateTime startOfToday = now.toLocalDate().atStartOfDay();
            LocalDateTime endOfToday = startOfToday.plusDays(1);
            if (accomplishRepository
                    .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                            accountId, quest.getIdQuest(), AccomplishStatus.COMPLETED, startOfToday, endOfToday)) {
                throw new BusinessException("Esta missão diária já foi concluída hoje.");
            }
            if (accomplishRepository
                    .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndFailedAtGreaterThanEqualAndFailedAtLessThan(
                            accountId, quest.getIdQuest(), AccomplishStatus.FAILED, startOfToday, endOfToday)) {
                throw new ConflictException("Esta missão diária já foi marcada como falha hoje.");
            }
            return;
        }

        if (accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                accountId, quest.getIdQuest(), AccomplishStatus.COMPLETED)) {
            throw new BusinessException("Não é possível marcar como falha uma missão já concluída.");
        }
        if (accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                accountId, quest.getIdQuest(), AccomplishStatus.FAILED)) {
            throw new ConflictException("Esta missão já foi marcada como falha.");
        }
    }

    private Accomplish findOrCreatePendingAccomplish(Account account, Quest quest, LocalDateTime now) {
        return accomplishRepository
                .findFirstByAccount_IdAccountAndQuest_IdQuestAndStatusOrderByCreatedAtDesc(
                        account.getIdAccount(), quest.getIdQuest(), AccomplishStatus.PENDING)
                .orElseGet(() -> {
                    Accomplish created = new Accomplish();
                    created.setQuest(quest);
                    created.setAccount(account);
                    created.setStatus(AccomplishStatus.PENDING);
                    created.setXpEarned(0);
                    created.setGcEarned(0);
                    created.setHpLost(0);
                    created.setCreatedAt(now);
                    return created;
                });
    }

    private PunishmentResultDTO emptyPunishmentResult(int level, Account account) {
        return new PunishmentResultDTO(
                0,
                List.of(),
                0,
                false,
                false,
                level,
                0,
                0,
                AccountDTO.fromEntity(account)
        );
    }

    private int calculateXpReward(Account account, Quest quest) {
        int baseXp = safeInt(quest.getXpReward(), quest.getDifficulty().getXpReward());
        if (account.getClassPlayer() == ClassPlayer.MAGO
                && quest.getArea() != null
                && "estudos".equalsIgnoreCase(quest.getArea().getSlug())) {
            return (int) Math.round(baseXp * CLASS_REWARD_BONUS_MULTIPLIER);
        }
        return baseXp;
    }

    private int calculateGoldReward(Account account, Quest quest) {
        int baseGold = safeInt(quest.getGcAmount(), quest.getDifficulty().getGcReward());
        if (account.getClassPlayer() == ClassPlayer.LADINO) {
            return (int) Math.round(baseGold * CLASS_REWARD_BONUS_MULTIPLIER);
        }
        return baseGold;
    }

    private int calculateDamage(Account account, int baseDamage) {
        if (account.getClassPlayer() == ClassPlayer.GUERREIRO) {
            return (int) Math.round(baseDamage * WARRIOR_DAMAGE_MULTIPLIER);
        }
        return baseDamage;
    }

    @Transactional(readOnly = true)
    public com.levelup.api.dtos.MonthlyReportDTO monthlyReport(Long accountId, java.time.YearMonth month) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
        if (!Boolean.TRUE.equals(account.getIsPremium())) {
            throw new BusinessException("O relatório do mês é uma vantagem do Patrono.");
        }
        java.time.YearMonth previous = month.minusMonths(1);
        List<Accomplish> records = accomplishRepository.findAllByAccountIdWithQuest(accountId);

        Map<String, int[]> byArea = new java.util.LinkedHashMap<>(); // completed, missed, xp, gold
        Map<String, Area> areas = new HashMap<>();
        int completed = 0, missed = 0, xp = 0, gold = 0, previousXp = 0;
        for (Accomplish record : records) {
            LocalDateTime at = record.getStatus() == AccomplishStatus.COMPLETED ? record.getCompletedAt()
                    : record.getStatus() == AccomplishStatus.FAILED ? record.getFailedAt() : null;
            if (at == null) continue;
            java.time.YearMonth recordMonth = java.time.YearMonth.from(at);
            if (recordMonth.equals(previous) && record.getStatus() == AccomplishStatus.COMPLETED) {
                previousXp += safeInt(record.getXpEarned(), 0);
            }
            if (!recordMonth.equals(month)) continue;
            Area area = record.getQuest().getArea();
            String slug = area != null ? area.getSlug() : "outros";
            if (area != null) areas.putIfAbsent(slug, area);
            int[] row = byArea.computeIfAbsent(slug, ignored -> new int[4]);
            if (record.getStatus() == AccomplishStatus.COMPLETED) {
                row[0]++; row[2] += safeInt(record.getXpEarned(), 0); row[3] += safeInt(record.getGcEarned(), 0);
                completed++; xp += safeInt(record.getXpEarned(), 0); gold += safeInt(record.getGcEarned(), 0);
            } else {
                row[1]++; missed++;
            }
        }
        List<com.levelup.api.dtos.MonthlyReportDTO.AreaReportDTO> areaRows = byArea.entrySet().stream()
                .map(e -> {
                    Area area = areas.get(e.getKey());
                    int[] r = e.getValue();
                    return new com.levelup.api.dtos.MonthlyReportDTO.AreaReportDTO(
                            e.getKey(), area != null ? area.getLabel() : "Outros",
                            area != null ? area.getColor().name() : "OUTROS", r[0], r[1], r[2], r[3]);
                })
                .sorted(java.util.Comparator.comparingInt(com.levelup.api.dtos.MonthlyReportDTO.AreaReportDTO::xp).reversed())
                .toList();
        return new com.levelup.api.dtos.MonthlyReportDTO(month.toString(), completed, missed, xp, gold, previousXp, areaRows);
    }

    private DamageOutcome applyPunishment(Account account, int damageTaken) {
        int maxHp = Math.max(1, safeInt(account.getMaxHp(), MAX_HP));
        int currentHp = safeInt(account.getHpAmount(), maxHp);
        int remainingHp = currentHp - damageTaken;
        int currentLevel = Math.max(1, safeInt(account.getLevel(), 1));

        // Regra de morte (requisitos): HP zerado faz perder 1 nível e o XP do nível; o ouro fica. O HP volta cheio.
        if (remainingHp <= 0) {
            boolean levelLost = currentLevel > 1;
            int newLevel = Math.max(1, currentLevel - 1);
            int xpLost = safeInt(account.getXpAmount(), 0);

            account.setLevel(newLevel);
            account.setHpAmount(maxHp);
            account.setXpAmount(0);
            return new DamageOutcome(true, levelLost, newLevel, xpLost);
        }

        account.setHpAmount(remainingHp);
        return new DamageOutcome(false, false, currentLevel, 0);
    }

    private int calculateCurrentStreak(Set<LocalDate> completedDays, LocalDate today) {
        LocalDate cursor = completedDays.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (completedDays.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int calculateRecordStreak(Set<LocalDate> completedDays) {
        int record = 0;
        for (LocalDate day : completedDays) {
            if (completedDays.contains(day.minusDays(1))) {
                continue;
            }
            int run = 0;
            LocalDate cursor = day;
            while (completedDays.contains(cursor)) {
                run++;
                cursor = cursor.plusDays(1);
            }
            record = Math.max(record, run);
        }
        return record;
    }

    private Account findAccountOrThrow(Long accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
    }

    private int safeInt(Integer value, int defaultValue) {
        return value != null ? value : defaultValue;
    }

    private record DamageOutcome(boolean died, boolean levelLost, int newLevel, int xpLost) {
    }
}
