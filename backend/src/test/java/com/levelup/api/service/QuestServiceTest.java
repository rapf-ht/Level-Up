package com.levelup.api.service;

import com.levelup.api.dtos.CreateQuestDTO;
import com.levelup.api.dtos.QuestDTO;
import com.levelup.api.dtos.UpdateQuestDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Area;
import com.levelup.api.entities.Quest;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.QuestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-11-28T15:00:00Z"),
            ZoneId.of("America/Sao_Paulo")
    );

    @Mock
    private QuestRepository questRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AreaService areaService;

    private QuestService questService;

    @BeforeEach
    void setUp() {
        questService = new QuestService(questRepository, accountRepository, areaService, FIXED_CLOCK);
    }

    private Account account(Long id) {
        return new Account(id, "Heroi" + id, "h" + id + "@levelup.com", "hash", ClassPlayer.GUERREIRO, 1, 0, 100, 0);
    }

    private Area area(Long id, String slug, String label, AreaColor color) {
        return new Area(id, slug, label, color, null, false, null);
    }

    @Test
    void shouldCreateAfazerQuestWithDueDateAndAreaSlug() {
        Account owner = account(1L);
        Area estudos = area(2L, "estudos", "Estudos", AreaColor.ROXO);
        LocalDate due = LocalDate.of(2026, 12, 5);
        CreateQuestDTO dto = new CreateQuestDTO(
                "  Ler 20 páginas  ", "  Capítulo de Java  ",
                QuestDifficulty.VETERANO, MissionType.AFAZER, "estudos", due
        );

        when(accountRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(areaService.findAccessibleBySlugOrThrow(1L, "estudos")).thenReturn(estudos);
        when(questRepository.save(any(Quest.class))).thenAnswer(inv -> {
            Quest saved = inv.getArgument(0);
            saved.setIdQuest(42L);
            return saved;
        });

        QuestDTO result = questService.create(1L, dto);

        assertThat(result.idQuest()).isEqualTo(42L);
        assertThat(result.title()).isEqualTo("Ler 20 páginas");
        assertThat(result.description()).isEqualTo("Capítulo de Java");
        assertThat(result.xpReward()).isEqualTo(30);
        assertThat(result.gcAmount()).isEqualTo(15);
        assertThat(result.difficulty()).isEqualTo(QuestDifficulty.VETERANO);
        assertThat(result.missionType()).isEqualTo(MissionType.AFAZER);
        assertThat(result.dueDate()).isEqualTo(due);
        assertThat(result.area().slug()).isEqualTo("estudos");
        assertThat(result.idAccount()).isEqualTo(1L);
    }

    @Test
    void shouldIgnoreDueDateForHabitoOrDiariaAndDefaultToOutros() {
        Account owner = account(1L);
        Area outros = area(7L, "outros", "Outros", AreaColor.OUTROS);
        CreateQuestDTO dto = new CreateQuestDTO(
                "Beber água", "   ", QuestDifficulty.NOVATO,
                MissionType.DIARIA, null, LocalDate.of(2026, 12, 5)
        );

        when(accountRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(areaService.findDefaultOutrosOrThrow()).thenReturn(outros);
        when(questRepository.save(any(Quest.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestDTO result = questService.create(1L, dto);

        assertThat(result.area().slug()).isEqualTo("outros");
        assertThat(result.missionType()).isEqualTo(MissionType.DIARIA);
        assertThat(result.dueDate()).isNull();
        assertThat(result.description()).isNull();
        assertThat(result.xpReward()).isEqualTo(10);
        assertThat(result.gcAmount()).isEqualTo(5);
    }

    @Test
    void shouldRejectPaddedShortTitleOnCreate() {
        Account owner = account(1L);
        Area outros = area(7L, "outros", "Outros", AreaColor.OUTROS);
        CreateQuestDTO dto = new CreateQuestDTO(" a ", null, QuestDifficulty.NOVATO, null, null, null);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(areaService.findDefaultOutrosOrThrow()).thenReturn(outros);

        assertThatThrownBy(() -> questService.create(1L, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("3 e 100");
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldListAccessibleQuestsUsingDynamicSpecification() {
        Account owner = account(1L);
        Area saude = area(1L, "saude", "Saúde", AreaColor.ROSA);
        Quest q1 = new Quest(1L, "Correr 5km", null, 100, 50, QuestDifficulty.LENDARIO, MissionType.DIARIA, null, saude, owner, LocalDateTime.now(FIXED_CLOCK));
        when(questRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(q1));

        List<QuestDTO> quests = questService.listAccessible(1L, QuestDifficulty.LENDARIO, MissionType.DIARIA, "saude");

        assertThat(quests).hasSize(1);
        assertThat(quests.getFirst().title()).isEqualTo("Correr 5km");
    }

    @Test
    void shouldAllowReadingGlobalQuest() {
        Area estudos = area(2L, "estudos", "Estudos", AreaColor.ROXO);
        Quest global = new Quest(7L, "Missão Global", "Todos podem ver", 30, 15, QuestDifficulty.VETERANO, MissionType.AFAZER, null, estudos, null, LocalDateTime.now(FIXED_CLOCK));
        when(questRepository.findWithAreaByIdQuest(7L)).thenReturn(Optional.of(global));

        QuestDTO result = questService.getById(1L, 7L);

        assertThat(result.idAccount()).isNull();
        assertThat(result.title()).isEqualTo("Missão Global");
    }

    @Test
    void shouldUpdateQuestRecalculateRewardsAndClearDueDateWhenRequestedOrTypeChanges() {
        Account owner = account(1L);
        Area outros = area(7L, "outros", "Outros", AreaColor.OUTROS);
        Area estudos = area(2L, "estudos", "Estudos", AreaColor.ROXO);
        Quest existing = new Quest(
                10L, "Tarefa inicial", "Desc", 10, 5, QuestDifficulty.NOVATO,
                MissionType.AFAZER, LocalDate.of(2026, 12, 1), outros, owner, LocalDateTime.now(FIXED_CLOCK)
        );

        when(questRepository.findWithAreaByIdQuest(10L)).thenReturn(Optional.of(existing));
        when(areaService.findAccessibleBySlugOrThrow(1L, "estudos")).thenReturn(estudos);
        when(questRepository.save(any(Quest.class))).thenAnswer(inv -> inv.getArgument(0));

        QuestDTO updated = questService.update(
                1L, 10L,
                new UpdateQuestDTO("Estudar Spring", "   ", QuestDifficulty.LENDARIO, MissionType.HABITO, "estudos", null, true)
        );

        assertThat(updated.title()).isEqualTo("Estudar Spring");
        assertThat(updated.description()).isNull();
        assertThat(updated.xpReward()).isEqualTo(100);
        assertThat(updated.gcAmount()).isEqualTo(50);
        assertThat(updated.missionType()).isEqualTo(MissionType.HABITO);
        assertThat(updated.dueDate()).isNull();
        assertThat(updated.area().slug()).isEqualTo("estudos");
    }

    @Test
    void shouldReturn403WhenUpdatingGlobalQuest() {
        Area outros = area(7L, "outros", "Outros", AreaColor.OUTROS);
        Quest global = new Quest(7L, "Global", null, 10, 5, QuestDifficulty.NOVATO, MissionType.AFAZER, null, outros, null, LocalDateTime.now(FIXED_CLOCK));
        when(questRepository.findWithAreaByIdQuest(7L)).thenReturn(Optional.of(global));

        assertThatThrownBy(() -> questService.update(1L, 7L, new UpdateQuestDTO("Hack", null, null, null, null, null, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldReturn404WhenUpdatingPrivateQuestOfAnotherUser() {
        Account owner = account(1L);
        Area outros = area(7L, "outros", "Outros", AreaColor.OUTROS);
        Quest existing = new Quest(10L, "Privada", null, 10, 5, QuestDifficulty.NOVATO, MissionType.AFAZER, null, outros, owner, LocalDateTime.now(FIXED_CLOCK));
        when(questRepository.findWithAreaByIdQuest(10L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> questService.update(2L, 10L, new UpdateQuestDTO("Hack", null, null, null, null, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldHidePrivateQuestFromOtherUsersOnGetById() {
        Account owner = account(1L);
        Area outros = area(7L, "outros", "Outros", AreaColor.OUTROS);
        Quest existing = new Quest(10L, "Privada", null, 10, 5, QuestDifficulty.NOVATO, MissionType.AFAZER, null, outros, owner, LocalDateTime.now(FIXED_CLOCK));
        when(questRepository.findWithAreaByIdQuest(10L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> questService.getById(2L, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldDeleteOwnedQuest() {
        Account owner = account(1L);
        Area outros = area(7L, "outros", "Outros", AreaColor.OUTROS);
        Quest existing = new Quest(10L, "Remover", null, 10, 5, QuestDifficulty.NOVATO, MissionType.AFAZER, null, outros, owner, LocalDateTime.now(FIXED_CLOCK));
        when(questRepository.findWithAreaByIdQuest(10L)).thenReturn(Optional.of(existing));

        questService.delete(1L, 10L);

        verify(questRepository).delete(existing);
    }
}
