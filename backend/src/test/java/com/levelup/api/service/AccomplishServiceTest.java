package com.levelup.api.service;

import com.levelup.api.dtos.AccomplishDTO;
import com.levelup.api.dtos.PunishmentResultDTO;
import com.levelup.api.dtos.QuestCompletionDTO;
import com.levelup.api.dtos.QuestStatsDTO;
import com.levelup.api.dtos.UndoCompletionDTO;
import com.levelup.api.entities.Accomplish;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Area;
import com.levelup.api.entities.Quest;
import com.levelup.api.enums.AccomplishStatus;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccomplishRepository;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.QuestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccomplishServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    // Quarta-feira, 2026-11-25 10:00:00 America/Sao_Paulo
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-11-25T13:00:00Z"),
            SAO_PAULO
    );

    @Mock
    private AccomplishRepository accomplishRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private QuestService questService;

    @Mock
    private QuestRepository questRepository;

    private AccomplishService accomplishService;

    @BeforeEach
    void setUp() {
        accomplishService = new AccomplishService(
                accomplishRepository,
                accountRepository,
                questService,
                questRepository,
                FIXED_CLOCK
        );
        lenient().when(accomplishRepository.findFirstByAccount_IdAccountAndQuest_IdQuestAndStatusOrderByCreatedAtDesc(
                any(), any(), eq(AccomplishStatus.PENDING))).thenReturn(Optional.empty());
    }

    private Account account(Long id, ClassPlayer cls, int level, int xp, int hp, int gc) {
        Account account = new Account(id, "Heroi" + id, "h" + id + "@levelup.com", "hash", cls, level, xp, hp, gc);
        // Sem escudos e já recarregada nesta semana, para os testes de dano valerem sem o Escudo de HP
        account.setShieldCharges(0);
        account.setShieldRechargedAt(LocalDate.of(2026, 11, 22));
        return account;
    }

    private Quest quest(Long id, QuestDifficulty diff, MissionType missionType, String areaSlug, Account owner) {
        Area area = new Area(1L, areaSlug, areaSlug, AreaColor.ROXO, null, false, null);
        return new Quest(
                id,
                "Missão " + id,
                "Descrição",
                diff.getXpReward(),
                diff.getGcReward(),
                diff,
                missionType,
                null,
                area,
                owner,
                LocalDateTime.now(FIXED_CLOCK).minusDays(3)
        );
    }

    @Test
    void shouldStartQuestAsPending() {
        Account acc = account(1L, ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Quest q = quest(10L, QuestDifficulty.NOVATO, MissionType.AFAZER, "saude", acc);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 10L)).thenReturn(q);
        when(accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                1L, 10L, AccomplishStatus.PENDING)).thenReturn(false);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> {
            Accomplish saved = inv.getArgument(0);
            saved.setIdAccomplish(50L);
            return saved;
        });

        AccomplishDTO result = accomplishService.startQuest(1L, 10L);

        assertThat(result.idAccomplish()).isEqualTo(50L);
        assertThat(result.status()).isEqualTo(AccomplishStatus.PENDING);
        assertThat(result.idQuest()).isEqualTo(10L);
        assertThat(result.idAccount()).isEqualTo(1L);
        assertThat(result.xpEarned()).isZero();
        assertThat(result.hpLost()).isZero();
    }

    @Test
    void shouldRejectStartingAlreadyPendingQuest() {
        Account acc = account(1L, ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Quest q = quest(10L, QuestDifficulty.NOVATO, MissionType.AFAZER, "saude", acc);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 10L)).thenReturn(q);
        when(accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                1L, 10L, AccomplishStatus.PENDING)).thenReturn(true);

        assertThatThrownBy(() -> accomplishService.startQuest(1L, 10L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldApplyMageStudyBonusAndTriggerLevelUpWithFullHealAndGoldBonus() {
        Account mage = account(1L, ClassPlayer.MAGO, 1, 10, 60, 20);
        Quest studyQuest = quest(20L, QuestDifficulty.LENDARIO, MissionType.AFAZER, "estudos", mage);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(mage));
        when(questService.findAccessibleQuestOrThrow(1L, 20L)).thenReturn(studyQuest);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestCompletionDTO result = accomplishService.completeQuest(1L, 20L);

        assertThat(result.xpEarned()).isEqualTo(120);
        assertThat(result.gcEarned()).isEqualTo(50);
        assertThat(result.leveledUp()).isTrue();
        assertThat(result.levelsGained()).isEqualTo(1);
        assertThat(result.levelUpGoldBonus()).isEqualTo(50);
        assertThat(result.account().level()).isEqualTo(2);
        assertThat(result.account().xpAmount()).isEqualTo(30);
        assertThat(result.account().hpAmount()).isEqualTo(100);
        assertThat(result.account().gcAmount()).isEqualTo(120);
    }

    @Test
    void shouldApplyRogueGoldBonusAndHandleMultiLevelUp() {
        Account rogue = account(2L, ClassPlayer.LADINO, 1, 250, 40, 10);
        Quest legendary = quest(30L, QuestDifficulty.LENDARIO, MissionType.AFAZER, "financas", rogue);

        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(rogue));
        when(questService.findAccessibleQuestOrThrow(2L, 30L)).thenReturn(legendary);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestCompletionDTO result = accomplishService.completeQuest(2L, 30L);

        assertThat(result.xpEarned()).isEqualTo(100);
        assertThat(result.gcEarned()).isEqualTo(60);
        assertThat(result.leveledUp()).isTrue();
        assertThat(result.levelsGained()).isEqualTo(2);
        assertThat(result.levelUpGoldBonus()).isEqualTo(100);
        assertThat(result.account().level()).isEqualTo(3);
        assertThat(result.account().xpAmount()).isEqualTo(50);
        assertThat(result.account().hpAmount()).isEqualTo(100);
        assertThat(result.account().gcAmount()).isEqualTo(170);
    }

    @Test
    void shouldAllowCompletingHabitMultipleTimesInSameDay() {
        Account acc = account(1L, ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Quest habit = quest(11L, QuestDifficulty.NOVATO, MissionType.HABITO, "saude", acc);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 11L)).thenReturn(habit);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestCompletionDTO first = accomplishService.completeQuest(1L, 11L);
        QuestCompletionDTO second = accomplishService.completeQuest(1L, 11L);

        assertThat(first.xpEarned()).isEqualTo(10);
        assertThat(second.xpEarned()).isEqualTo(10);
        assertThat(second.account().xpAmount()).isEqualTo(20);
        assertThat(second.account().gcAmount()).isEqualTo(10);
    }

    @Test
    void shouldStopRewardingHabitAfterDailyLimitButStillRegisterIt() {
        Account acc = account(1L, ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Quest habit = quest(11L, QuestDifficulty.NOVATO, MissionType.HABITO, "saude", acc);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 11L)).thenReturn(habit);
        when(accomplishRepository
                .countByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        eq(1L), eq(11L), eq(AccomplishStatus.COMPLETED), any(), any()))
                .thenReturn((long) AccomplishService.HABIT_DAILY_REWARD_LIMIT - 1, (long) AccomplishService.HABIT_DAILY_REWARD_LIMIT);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestCompletionDTO lastRewarded = accomplishService.completeQuest(1L, 11L);
        QuestCompletionDTO overLimit = accomplishService.completeQuest(1L, 11L);

        assertThat(lastRewarded.xpEarned()).isEqualTo(10);
        assertThat(overLimit.xpEarned()).isZero();
        assertThat(overLimit.gcEarned()).isZero();
        assertThat(overLimit.accomplish().status()).isEqualTo(AccomplishStatus.COMPLETED);
        assertThat(overLimit.account().xpAmount()).isEqualTo(10);
        assertThat(overLimit.account().gcAmount()).isEqualTo(5);
    }

    @Test
    void shouldAllowCompletingDailyOncePerDayAndRejectSecondCompletionSameDay() {
        Account acc = account(1L, ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Quest daily = quest(12L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", acc);
        LocalDateTime startOfToday = LocalDate.now(FIXED_CLOCK).atStartOfDay();
        LocalDateTime endOfToday = startOfToday.plusDays(1);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 12L)).thenReturn(daily);
        when(accomplishRepository
                .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        1L, 12L, AccomplishStatus.COMPLETED, startOfToday, endOfToday))
                .thenReturn(false, true);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestCompletionDTO first = accomplishService.completeQuest(1L, 12L);
        assertThat(first.xpEarned()).isEqualTo(10);

        assertThatThrownBy(() -> accomplishService.completeQuest(1L, 12L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldAllowCompletingDailyAgainOnNextDay() {
        Account acc = account(1L, ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Quest daily = quest(12L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", acc);
        Clock tomorrowClock = Clock.fixed(Instant.parse("2026-11-26T13:00:00Z"), SAO_PAULO);
        AccomplishService tomorrowService = new AccomplishService(
                accomplishRepository, accountRepository, questService, questRepository, tomorrowClock
        );

        LocalDateTime startOfTomorrow = LocalDate.now(tomorrowClock).atStartOfDay();
        LocalDateTime endOfTomorrow = startOfTomorrow.plusDays(1);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 12L)).thenReturn(daily);
        when(accomplishRepository
                .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        1L, 12L, AccomplishStatus.COMPLETED, startOfTomorrow, endOfTomorrow))
                .thenReturn(false);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestCompletionDTO result = tomorrowService.completeQuest(1L, 12L);
        assertThat(result.xpEarned()).isEqualTo(10);
    }

    @Test
    void shouldRejectCompletingAlreadyCompletedOrFailedAfazer() {
        Account acc = account(1L, ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        Quest q = quest(10L, QuestDifficulty.NOVATO, MissionType.AFAZER, "saude", acc);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 10L)).thenReturn(q);
        when(accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                1L, 10L, AccomplishStatus.COMPLETED)).thenReturn(true);

        assertThatThrownBy(() -> accomplishService.completeQuest(1L, 10L))
                .isInstanceOf(ConflictException.class);

        when(accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                1L, 10L, AccomplishStatus.COMPLETED)).thenReturn(false);
        when(accomplishRepository.existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
                1L, 10L, AccomplishStatus.FAILED)).thenReturn(true);

        assertThatThrownBy(() -> accomplishService.completeQuest(1L, 10L))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldUndoCompletionRevertingXpGoldLevelAndDeletingRecord() {
        // Simula conta que acabou de subir de Lv 1 (10 XP, 20 GC) -> Lv 2 (30 XP, 120 GC) ao ganhar +120 XP e +50 GC
        Account mage = account(1L, ClassPlayer.MAGO, 2, 30, 100, 120);
        Quest q = quest(20L, QuestDifficulty.LENDARIO, MissionType.AFAZER, "estudos", mage);
        Accomplish completed = new Accomplish(
                77L, q, mage, AccomplishStatus.COMPLETED, 120, 50, 0,
                LocalDateTime.now(FIXED_CLOCK), LocalDateTime.now(FIXED_CLOCK), null
        );

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(mage));
        when(accomplishRepository.findByIdAndAccountIdWithQuest(77L, 1L)).thenReturn(Optional.of(completed));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        UndoCompletionDTO result = accomplishService.undoCompletion(1L, 77L);

        assertThat(result.idAccomplish()).isEqualTo(77L);
        assertThat(result.idQuest()).isEqualTo(20L);
        assertThat(result.xpReverted()).isEqualTo(120);
        assertThat(result.gcReverted()).isEqualTo(100); // 50 missão + 50 bônus level-up
        assertThat(result.account().level()).isEqualTo(1);
        assertThat(result.account().xpAmount()).isEqualTo(10);
        assertThat(result.account().gcAmount()).isEqualTo(20);
        verify(accomplishRepository).delete(completed);
    }

    @Test
    void shouldUndoNormalCompletionWithoutLevelChangeAndClampWhenGoldAlreadySpent() {
        Account acc = account(1L, ClassPlayer.LADINO, 2, 50, 100, 70);
        Quest q = quest(20L, QuestDifficulty.VETERANO, MissionType.DIARIA, "trabalho", acc);
        Accomplish normal = new Accomplish(
                78L, q, acc, AccomplishStatus.COMPLETED, 30, 18, 0,
                LocalDateTime.now(FIXED_CLOCK), LocalDateTime.now(FIXED_CLOCK), null
        );

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(accomplishRepository.findByIdAndAccountIdWithQuest(78L, 1L)).thenReturn(Optional.of(normal));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        UndoCompletionDTO normalResult = accomplishService.undoCompletion(1L, 78L);

        assertThat(normalResult.xpReverted()).isEqualTo(30);
        assertThat(normalResult.gcReverted()).isEqualTo(18);
        assertThat(normalResult.account().level()).isEqualTo(2);
        assertThat(normalResult.account().xpAmount()).isEqualTo(20);
        assertThat(normalResult.account().gcAmount()).isEqualTo(52);

        Account broke = account(2L, ClassPlayer.GUERREIRO, 1, 5, 100, 3);
        Accomplish spentBeforeUndo = new Accomplish(
                79L, q, broke, AccomplishStatus.COMPLETED, 30, 15, 0,
                LocalDateTime.now(FIXED_CLOCK), LocalDateTime.now(FIXED_CLOCK), null
        );

        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(broke));
        when(accomplishRepository.findByIdAndAccountIdWithQuest(79L, 2L)).thenReturn(Optional.of(spentBeforeUndo));

        UndoCompletionDTO clampedResult = accomplishService.undoCompletion(2L, 79L);

        assertThat(clampedResult.xpReverted()).isEqualTo(30);
        assertThat(clampedResult.gcReverted()).isEqualTo(3);
        assertThat(clampedResult.account().level()).isEqualTo(1);
        assertThat(clampedResult.account().xpAmount()).isZero();
        assertThat(clampedResult.account().gcAmount()).isZero();
    }

    @Test
    void shouldRejectUndoWhenRecordNotFoundOrNotCompleted() {
        Account acc = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        Quest q = quest(20L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", acc);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(accomplishRepository.findByIdAndAccountIdWithQuest(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accomplishService.undoCompletion(1L, 999L))
                .isInstanceOf(ResourceNotFoundException.class);

        Accomplish failed = new Accomplish(
                88L, q, acc, AccomplishStatus.FAILED, 0, 0, 10,
                LocalDateTime.now(FIXED_CLOCK), null, LocalDateTime.now(FIXED_CLOCK)
        );
        when(accomplishRepository.findByIdAndAccountIdWithQuest(88L, 1L)).thenReturn(Optional.of(failed));

        assertThatThrownBy(() -> accomplishService.undoCompletion(1L, 88L))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldRejectFailingHabit() {
        Account acc = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        Quest habit = quest(10L, QuestDifficulty.NOVATO, MissionType.HABITO, "saude", acc);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 10L)).thenReturn(habit);

        assertThatThrownBy(() -> accomplishService.failQuest(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Hábitos");
    }

    @Test
    void shouldRejectFailQuestOnDailyAlreadyCompletedOrFailedToday() {
        Account acc = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        Quest daily = quest(12L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", acc);
        LocalDateTime startOfToday = LocalDate.now(FIXED_CLOCK).atStartOfDay();
        LocalDateTime endOfToday = startOfToday.plusDays(1);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questService.findAccessibleQuestOrThrow(1L, 12L)).thenReturn(daily);
        when(accomplishRepository
                .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        1L, 12L, AccomplishStatus.COMPLETED, startOfToday, endOfToday))
                .thenReturn(true, false);

        assertThatThrownBy(() -> accomplishService.failQuest(1L, 12L))
                .isInstanceOf(BusinessException.class);

        when(accomplishRepository
                .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndFailedAtGreaterThanEqualAndFailedAtLessThan(
                        1L, 12L, AccomplishStatus.FAILED, startOfToday, endOfToday))
                .thenReturn(true);

        assertThatThrownBy(() -> accomplishService.failQuest(1L, 12L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldApplyWarriorDamageReductionAndRecordHpLostOnFailQuest() {
        Account warrior = account(1L, ClassPlayer.GUERREIRO, 2, 40, 100, 50);
        Quest veteran = quest(15L, QuestDifficulty.VETERANO, MissionType.AFAZER, "saude", warrior);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(warrior));
        when(questService.findAccessibleQuestOrThrow(1L, 15L)).thenReturn(veteran);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PunishmentResultDTO result = accomplishService.failQuest(1L, 15L);

        assertThat(result.failedQuestsCount()).isEqualTo(1);
        assertThat(result.damageTaken()).isEqualTo(12);
        assertThat(result.died()).isFalse();
        assertThat(result.levelLost()).isFalse();
        assertThat(result.newLevel()).isEqualTo(2);
        assertThat(result.account().hpAmount()).isEqualTo(88);
    }

    @Test
    void shouldTriggerDeathRuleLosingOneLevelAndXpButKeepingGold() {
        Account mage = account(1L, ClassPlayer.MAGO, 3, 180, 20, 100);
        Quest legendary = quest(99L, QuestDifficulty.LENDARIO, MissionType.AFAZER, "estudos", mage);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(mage));
        when(questService.findAccessibleQuestOrThrow(1L, 99L)).thenReturn(legendary);
        when(accomplishRepository.save(any(Accomplish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PunishmentResultDTO result = accomplishService.failQuest(1L, 99L);

        assertThat(result.damageTaken()).isEqualTo(25);
        assertThat(result.died()).isTrue();
        assertThat(result.levelLost()).isTrue();
        assertThat(result.newLevel()).isEqualTo(2);
        assertThat(result.xpLost()).isEqualTo(180);
        assertThat(result.account().level()).isEqualTo(2);
        assertThat(result.account().hpAmount()).isEqualTo(100);
        assertThat(result.account().xpAmount()).isZero();
        assertThat(result.account().gcAmount()).isEqualTo(100);
    }

    @Test
    void shouldInitializeLastDailyCheckOnFirstRunWithoutPunishment() {
        Account acc = account(1L, ClassPlayer.LADINO, 1, 30, 85, 40);
        acc.setLastDailyCheck(null);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PunishmentResultDTO result = accomplishService.checkFailedDailies(1L);

        assertThat(result.failedQuestsCount()).isZero();
        assertThat(result.damageTaken()).isZero();
        assertThat(result.died()).isFalse();
        assertThat(result.levelLost()).isFalse();
        assertThat(result.newLevel()).isEqualTo(1);
        assertThat(acc.getLastDailyCheck()).isEqualTo(LocalDate.of(2026, 11, 25));
    }

    @Test
    void shouldPunishMissedDailiesSinceLastDailyCheckAndFloorLevelAtOneOnDeath() {
        Account rogue = account(1L, ClassPlayer.LADINO, 1, 60, 15, 80);
        rogue.setLastDailyCheck(LocalDate.of(2026, 11, 24));
        Quest d1 = quest(1L, QuestDifficulty.NOVATO, MissionType.DIARIA, "casa", rogue);
        Quest d2 = quest(2L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", rogue);

        LocalDateTime startOfToday = LocalDate.of(2026, 11, 25).atStartOfDay();
        LocalDateTime dayStart = LocalDate.of(2026, 11, 24).atStartOfDay();

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(rogue));
        when(questRepository.findAccountDailiesCreatedBefore(1L, startOfToday)).thenReturn(List.of(d1, d2));
        when(accomplishRepository.findRelevantForDailyCheck(1L, dayStart, startOfToday)).thenReturn(List.of());
        when(accomplishRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PunishmentResultDTO result = accomplishService.checkFailedDailies(1L);

        assertThat(result.failedQuestsCount()).isEqualTo(2);
        assertThat(result.failedQuestIds()).containsExactly(1L, 2L);
        assertThat(result.damageTaken()).isEqualTo(20);
        assertThat(result.died()).isTrue();
        assertThat(result.levelLost()).isFalse();
        assertThat(result.newLevel()).isEqualTo(1);
        assertThat(result.xpLost()).isEqualTo(60);
        assertThat(result.account().level()).isEqualTo(1);
        assertThat(result.account().hpAmount()).isEqualTo(100);
        assertThat(result.account().xpAmount()).isZero();
        assertThat(result.account().gcAmount()).isEqualTo(80);
        assertThat(rogue.getLastDailyCheck()).isEqualTo(LocalDate.of(2026, 11, 25));
    }

    @Test
    void shouldReturnZeroPunishmentWhenAlreadyCheckedToday() {
        Account acc = account(1L, ClassPlayer.MAGO, 2, 50, 90, 40);
        acc.setLastDailyCheck(LocalDate.of(2026, 11, 25));

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));

        PunishmentResultDTO result = accomplishService.checkFailedDailies(1L);

        assertThat(result.failedQuestsCount()).isZero();
        assertThat(result.damageTaken()).isZero();
        assertThat(result.account().hpAmount()).isEqualTo(90);
        verify(questRepository, never()).findAccountDailiesCreatedBefore(any(), any());
        verify(accountRepository, never()).save(any());
    }

    @Test
    void shouldOnlyPenalizeTrulyMissedDaysAcrossMultiDayGap() {
        Account mage = account(1L, ClassPlayer.MAGO, 2, 50, 100, 40);
        mage.setLastDailyCheck(LocalDate.of(2026, 11, 23));

        // d1 existia desde 2026-11-22 e foi cumprida no dia 23, falhando apenas no dia 24
        Quest d1 = quest(1L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", mage);
        // d2 foi criada apenas no dia 24 às 09:00, então não deve ser cobrada no dia 23
        Quest d2 = quest(2L, QuestDifficulty.NOVATO, MissionType.DIARIA, "estudos", mage);
        d2.setCreatedAt(LocalDateTime.of(2026, 11, 24, 9, 0));

        Accomplish completedDay23 = new Accomplish(
                10L, d1, mage, AccomplishStatus.COMPLETED, 10, 5, 0,
                LocalDateTime.of(2026, 11, 23, 8, 0), LocalDateTime.of(2026, 11, 23, 18, 0), null
        );

        LocalDateTime rangeStart = LocalDate.of(2026, 11, 23).atStartOfDay();
        LocalDateTime startOfToday = LocalDate.of(2026, 11, 25).atStartOfDay();

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(mage));
        when(questRepository.findAccountDailiesCreatedBefore(1L, startOfToday)).thenReturn(List.of(d1, d2));
        when(accomplishRepository.findRelevantForDailyCheck(1L, rangeStart, startOfToday))
                .thenReturn(List.of(completedDay23));
        when(accomplishRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PunishmentResultDTO result = accomplishService.checkFailedDailies(1L);

        // Dia 23: d1 concluída, d2 não existia. Dia 24: d1 e d2 falharam (-10 -10 = -20 HP)
        assertThat(result.failedQuestsCount()).isEqualTo(2);
        assertThat(result.failedQuestIds()).containsExactly(1L, 2L);
        assertThat(result.damageTaken()).isEqualTo(20);
        assertThat(result.account().hpAmount()).isEqualTo(80);
    }

    @Test
    void shouldCapDailyCheckLookbackAtMaxDays() {
        Account warrior = account(1L, ClassPlayer.GUERREIRO, 2, 40, 100, 50);
        warrior.setLastDailyCheck(LocalDate.of(2026, 11, 25).minusDays(45));
        Quest daily = quest(1L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", warrior);
        daily.setCreatedAt(LocalDateTime.of(2026, 9, 1, 8, 0));

        LocalDateTime startOfToday = LocalDate.of(2026, 11, 25).atStartOfDay();
        LocalDateTime cappedStart = LocalDate.of(2026, 11, 25)
                .minusDays(AccomplishService.MAX_DAILY_CHECK_LOOKBACK_DAYS)
                .atStartOfDay();

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(warrior));
        when(questRepository.findAccountDailiesCreatedBefore(1L, startOfToday)).thenReturn(List.of(daily));
        when(accomplishRepository.findRelevantForDailyCheck(1L, cappedStart, startOfToday)).thenReturn(List.of());
        when(accomplishRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        PunishmentResultDTO result = accomplishService.checkFailedDailies(1L);

        verify(accomplishRepository).findRelevantForDailyCheck(1L, cappedStart, startOfToday);
        assertThat(result.failedQuestsCount()).isEqualTo(AccomplishService.MAX_DAILY_CHECK_LOOKBACK_DAYS);
        // 7 dias x 10 de dano x 0,8 (Guerreiro) = 56: ausência longa pesa, mas não derruba sozinha
        assertThat(result.damageTaken()).isEqualTo(56);
        assertThat(result.died()).isFalse();
        assertThat(result.account().hpAmount()).isEqualTo(44);
    }

    @Test
    void shouldUseSaoPauloLocalDateAcrossUtcMidnightBoundary() {
        // 2026-11-26T01:30:00Z = 2026-11-25 22:30:00 America/Sao_Paulo (ainda dia 25 no Brasil!)
        Clock lateNightSpClock = Clock.fixed(Instant.parse("2026-11-26T01:30:00Z"), SAO_PAULO);
        AccomplishService spService = new AccomplishService(
                accomplishRepository, accountRepository, questService, questRepository, lateNightSpClock
        );
        Account acc = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        acc.setLastDailyCheck(LocalDate.of(2026, 11, 24));

        LocalDateTime expectedStartOfLocalDay = LocalDateTime.of(2026, 11, 25, 0, 0);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(questRepository.findAccountDailiesCreatedBefore(1L, expectedStartOfLocalDay)).thenReturn(List.of());
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        spService.checkFailedDailies(1L);

        verify(questRepository).findAccountDailiesCreatedBefore(1L, expectedStartOfLocalDay);
        assertThat(acc.getLastDailyCheck()).isEqualTo(LocalDate.of(2026, 11, 25));
    }

    @Test
    void shouldCalculateStreakAndWeeklyXpUsingLocalClock() {
        Account acc = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        Quest estudo1 = quest(1L, QuestDifficulty.NOVATO, MissionType.DIARIA, "estudos", acc);
        Quest estudo2 = quest(2L, QuestDifficulty.VETERANO, MissionType.AFAZER, "estudos", acc);
        Quest saude = quest(3L, QuestDifficulty.NOVATO, MissionType.HABITO, "saude", acc);
        Quest semanaPassada = quest(4L, QuestDifficulty.LENDARIO, MissionType.AFAZER, "estudos", acc);

        Accomplish cToday = new Accomplish(
                1L, estudo1, acc, AccomplishStatus.COMPLETED, 12, 5, 0,
                LocalDateTime.of(2026, 11, 25, 9, 0), LocalDateTime.of(2026, 11, 25, 9, 30), null
        );
        Accomplish cYesterday = new Accomplish(
                2L, estudo2, acc, AccomplishStatus.COMPLETED, 36, 15, 0,
                LocalDateTime.of(2026, 11, 24, 10, 0), LocalDateTime.of(2026, 11, 24, 11, 0), null
        );
        Accomplish cTwoDaysAgo = new Accomplish(
                3L, saude, acc, AccomplishStatus.COMPLETED, 10, 5, 0,
                LocalDateTime.of(2026, 11, 23, 8, 0), LocalDateTime.of(2026, 11, 23, 8, 15), null
        );
        Accomplish cPrevWeek = new Accomplish(
                4L, semanaPassada, acc, AccomplishStatus.COMPLETED, 120, 50, 0,
                LocalDateTime.of(2026, 11, 18, 10, 0), LocalDateTime.of(2026, 11, 18, 12, 0), null
        );

        when(accomplishRepository.findCompletedByAccountIdWithQuest(1L))
                .thenReturn(List.of(cToday, cYesterday, cTwoDaysAgo, cPrevWeek));

        QuestStatsDTO stats = accomplishService.getStats(1L, "estudos");

        assertThat(stats.currentStreak()).isEqualTo(3);
        assertThat(stats.recordStreak()).isEqualTo(3);
        assertThat(stats.week()).hasSize(7);
        assertThat(stats.week().get(3).today()).isTrue();
        assertThat(stats.weeklyXpTotal()).isEqualTo(48);
        assertThat(stats.previousWeekXpTotal()).isEqualTo(120);
        assertThat(stats.weeklyXpDays().get(2)).isEqualTo(36);
        assertThat(stats.weeklyXpDays().get(3)).isEqualTo(12);
    }

    private PunishmentResultDTO missDailies(Account account, Quest... dailies) {
        account.setLastDailyCheck(LocalDate.of(2026, 11, 24));
        LocalDateTime startOfToday = LocalDate.of(2026, 11, 25).atStartOfDay();
        LocalDateTime dayStart = LocalDate.of(2026, 11, 24).atStartOfDay();
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(questRepository.findAccountDailiesCreatedBefore(1L, startOfToday)).thenReturn(List.of(dailies));
        when(accomplishRepository.findRelevantForDailyCheck(1L, dayStart, startOfToday)).thenReturn(List.of());
        when(accomplishRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
        return accomplishService.checkFailedDailies(1L);
    }

    @Test
    void shieldsBlockTheHeaviestMissedDailiesFirst() {
        Account player = account(1L, ClassPlayer.MAGO, 2, 50, 100, 40);
        player.setShieldCharges(1);
        Quest light = quest(1L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", player);
        Quest heavy = quest(2L, QuestDifficulty.LENDARIO, MissionType.DIARIA, "estudos", player);

        PunishmentResultDTO result = missDailies(player, light, heavy);

        // A Lendária (25) fica no escudo; só a Novato (10) tira HP
        assertThat(result.shieldsUsed()).isEqualTo(1);
        assertThat(result.damageTaken()).isEqualTo(10);
        assertThat(result.account().hpAmount()).isEqualTo(90);
        assertThat(player.getShieldCharges()).isZero();
    }

    @Test
    void newAccountsStartWithFullShields() {
        Account player = account(1L, ClassPlayer.MAGO, 2, 50, 100, 40);
        player.setShieldCharges(null);
        player.setShieldRechargedAt(null);
        Quest a = quest(1L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", player);
        Quest b = quest(2L, QuestDifficulty.VETERANO, MissionType.DIARIA, "saude", player);
        Quest c = quest(3L, QuestDifficulty.LENDARIO, MissionType.DIARIA, "saude", player);

        PunishmentResultDTO result = missDailies(player, a, b, c);

        // Plano básico: 2 escudos seguram a Lendária e a Veterana; a Novato tira 10 de HP
        assertThat(result.shieldsUsed()).isEqualTo(2);
        assertThat(result.damageTaken()).isEqualTo(10);
        assertThat(player.getShieldCharges()).isZero();
    }

    @Test
    void shieldsRechargeWeeklyUpToCapacity() {
        Account basic = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        basic.setShieldCharges(0);
        basic.setShieldRechargedAt(LocalDate.of(2026, 11, 15));
        assertThat(ShieldRules.current(basic, LocalDate.of(2026, 11, 25))).isEqualTo(1);
        basic.setShieldRechargedAt(LocalDate.of(2026, 10, 1));
        assertThat(ShieldRules.current(basic, LocalDate.of(2026, 11, 25))).isEqualTo(2);

        Account patron = account(2L, ClassPlayer.MAGO, 1, 0, 100, 0);
        patron.setIsPremium(true);
        patron.setShieldCharges(0);
        patron.setShieldRechargedAt(LocalDate.of(2026, 11, 15));
        assertThat(ShieldRules.current(patron, LocalDate.of(2026, 11, 25))).isEqualTo(2);
        patron.setShieldRechargedAt(LocalDate.of(2026, 11, 8));
        assertThat(ShieldRules.current(patron, LocalDate.of(2026, 11, 25))).isEqualTo(3);
        // Na mesma semana da última recarga, nada muda
        patron.setShieldCharges(1);
        patron.setShieldRechargedAt(LocalDate.of(2026, 11, 22));
        assertThat(ShieldRules.current(patron, LocalDate.of(2026, 11, 25))).isEqualTo(1);
    }

    @Test
    void leavingPatronKeepsAtMostTwoShields() {
        Account player = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        player.setShieldCharges(3);
        player.setIsPremium(false);
        assertThat(ShieldRules.current(player, LocalDate.of(2026, 11, 25))).isEqualTo(2);
    }

    @Test
    void shouldRefuseMonthlyReportForNonPatrons() {
        Account basic = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(basic));

        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> accomplishService.monthlyReport(1L, java.time.YearMonth.of(2026, 11)))
                .isInstanceOf(com.levelup.api.exceptions.BusinessException.class);
    }

    @Test
    void shouldBuildMonthlyReportByArea() {
        Account patron = account(1L, ClassPlayer.MAGO, 1, 0, 100, 0);
        patron.setIsPremium(true);
        Quest study = quest(1L, QuestDifficulty.VETERANO, MissionType.HABITO, "estudos", patron);
        Quest health = quest(2L, QuestDifficulty.NOVATO, MissionType.DIARIA, "saude", patron);
        Accomplish done = new Accomplish(1L, study, patron, AccomplishStatus.COMPLETED, 30, 15, 0,
                LocalDateTime.of(2026, 11, 10, 8, 0), LocalDateTime.of(2026, 11, 10, 9, 0), null);
        Accomplish failed = new Accomplish(2L, health, patron, AccomplishStatus.FAILED, 0, 0, 10,
                LocalDateTime.of(2026, 11, 11, 0, 0), null, LocalDateTime.of(2026, 11, 11, 23, 59));
        Accomplish lastMonth = new Accomplish(3L, study, patron, AccomplishStatus.COMPLETED, 30, 15, 0,
                LocalDateTime.of(2026, 10, 5, 8, 0), LocalDateTime.of(2026, 10, 5, 9, 0), null);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(patron));
        when(accomplishRepository.findAllByAccountIdWithQuest(1L)).thenReturn(List.of(done, failed, lastMonth));

        com.levelup.api.dtos.MonthlyReportDTO report = accomplishService.monthlyReport(1L, java.time.YearMonth.of(2026, 11));

        assertThat(report.completed()).isEqualTo(1);
        assertThat(report.missed()).isEqualTo(1);
        assertThat(report.xp()).isEqualTo(30);
        assertThat(report.previousMonthXp()).isEqualTo(30);
        assertThat(report.areas()).extracting(com.levelup.api.dtos.MonthlyReportDTO.AreaReportDTO::slug)
                .containsExactly("estudos", "saude");
    }
}
