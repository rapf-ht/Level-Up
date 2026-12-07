package com.levelup.api.service;

import com.levelup.api.dtos.CreateQuestDTO;
import com.levelup.api.dtos.StarterPackDTO;
import com.levelup.api.dtos.StarterPackResultDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StarterPackServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private QuestService questService;

    private StarterPackService service;

    @BeforeEach
    void setUp() {
        service = new StarterPackService(accountRepository, questService);
    }

    private Account newAccount(Boolean pending) {
        Account account = new Account(1L, "Heroi", "h@levelup.com", "hash", ClassPlayer.MAGO, 1, 0, 100, 0);
        account.setOnboardingPending(pending);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        return account;
    }

    @Test
    void lightModeCreatesBaseAndFirstMissionOfEachArea() {
        Account account = newAccount(true);
        when(accountRepository.save(account)).thenReturn(account);

        StarterPackResultDTO result = service.apply(1L, new StarterPackDTO(List.of("Saúde", "financas"), false, false));

        assertThat(result.created()).isEqualTo(5);
        assertThat(result.account().onboardingPending()).isFalse();
        assertThat(account.getOnboardingPending()).isFalse();
        ArgumentCaptor<CreateQuestDTO> captor = ArgumentCaptor.forClass(CreateQuestDTO.class);
        verify(questService, times(5)).create(eq(1L), captor.capture());
        assertThat(captor.getAllValues()).extracting(CreateQuestDTO::title).containsExactly(
                "Beber 2 L de água",
                "Planejar as 3 prioridades do dia",
                "Conhecer o Bazar Mágico e escolher um item para comprar",
                "Dormir de 7 a 8 horas",
                "Anotar os gastos do dia");
        assertThat(captor.getAllValues()).allMatch(q -> q.difficulty() == QuestDifficulty.NOVATO);
        assertThat(captor.getAllValues().get(0).missionType()).isEqualTo(MissionType.DIARIA);
        assertThat(captor.getAllValues().get(0).areaSlug()).isEqualTo("saude");
    }

    @Test
    void completeModeCreatesEveryMissionOfTheChosenAreas() {
        Account account = newAccount(true);
        when(accountRepository.save(account)).thenReturn(account);

        StarterPackResultDTO result = service.apply(1L, new StarterPackDTO(List.of("estudos", "lazer", "desconhecida"), true, false));

        assertThat(result.created()).isEqualTo(3 + 3 + 3);
    }

    @Test
    void skipCreatesNothingButFinishesTheWelcome() {
        Account account = newAccount(true);
        when(accountRepository.save(account)).thenReturn(account);

        StarterPackResultDTO result = service.apply(1L, new StarterPackDTO(List.of("saude"), true, true));

        assertThat(result.created()).isZero();
        assertThat(account.getOnboardingPending()).isFalse();
        verify(questService, never()).create(any(), any());
    }

    @Test
    void cannotRunTwiceOrOnOldAccounts() {
        newAccount(null);
        assertThatThrownBy(() -> service.apply(1L, new StarterPackDTO(List.of(), false, false)))
                .isInstanceOf(ConflictException.class);
        verify(questService, never()).create(any(), any());
    }

    @Test
    void catalogKeepsFewDailiesAndValidTitles() {
        List<StarterPackService.Template> all = StarterPackService.choose(
                List.of("saude", "estudos", "trabalho", "casa", "financas", "lazer"), true);
        assertThat(all).hasSize(3 + 6 * 3);
        assertThat(all).allMatch(t -> t.title().length() >= 3 && t.title().length() <= 100);
        StarterPackService.BY_AREA.values().forEach(list ->
                assertThat(list.stream().filter(t -> t.type() == MissionType.DIARIA).count()).isLessThanOrEqualTo(1));
    }
}
