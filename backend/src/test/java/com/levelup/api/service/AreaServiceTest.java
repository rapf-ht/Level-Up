package com.levelup.api.service;

import com.levelup.api.dtos.AreaDTO;
import com.levelup.api.dtos.AreaSlotsDTO;
import com.levelup.api.dtos.CreateAreaDTO;
import com.levelup.api.dtos.UpdateAreaDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Area;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.AreaRepository;
import com.levelup.api.repository.QuestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AreaServiceTest {

    @Mock
    private AreaRepository areaRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private QuestRepository questRepository;

    private AreaService areaService;

    @BeforeEach
    void setUp() {
        areaService = new AreaService(areaRepository, accountRepository, questRepository);
    }

    private Account account(Long id, boolean premium) {
        return new Account(id, "Heroi" + id, "h" + id + "@levelup.com", "hash",
                ClassPlayer.GUERREIRO, 1, 0, 100, 100, 0, null, premium);
    }

    @Test
    void shouldListAccessibleAreas() {
        Account acc = account(1L, false);
        Area sys = new Area(1L, "saude", "Saúde", AreaColor.ROSA, "Corpo", false, null);
        Area custom = new Area(8L, "tcc", "TCC", AreaColor.LIMA, null, true, acc);

        when(areaRepository.findAccessibleAreas(1L)).thenReturn(List.of(sys, custom));

        List<AreaDTO> result = areaService.listAccessible(1L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).custom()).isFalse();
        assertThat(result.get(1).slug()).isEqualTo("tcc");
        assertThat(result.get(1).idAccount()).isEqualTo(1L);
    }

    @Test
    void shouldCreateCustomAreaWithNormalizedSlugAndCollisionSuffix() {
        Account acc = account(1L, false);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(areaRepository.countByAccount_IdAccountAndCustomTrue(1L)).thenReturn(0L);
        when(areaRepository.existsBySlugIgnoreCaseAndAccountIsNull("saude")).thenReturn(true);
        when(areaRepository.existsBySlugIgnoreCaseAndAccountIsNull("saude-2")).thenReturn(false);
        when(areaRepository.existsBySlugIgnoreCaseAndAccount_IdAccount("saude-2", 1L)).thenReturn(false);
        when(areaRepository.save(any(Area.class))).thenAnswer(inv -> {
            Area saved = inv.getArgument(0);
            saved.setIdArea(10L);
            return saved;
        });

        AreaDTO created = areaService.create(1L, new CreateAreaDTO("  Saúde  ", AreaColor.VERDE, "   "));

        assertThat(created.idArea()).isEqualTo(10L);
        assertThat(created.slug()).isEqualTo("saude-2");
        assertThat(created.label()).isEqualTo("Saúde");
        assertThat(created.hint()).isNull();
        assertThat(created.custom()).isTrue();
    }

    @Test
    void shouldRejectFourthCustomAreaOnFreePlan() {
        Account acc = account(1L, false);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));
        when(areaRepository.countByAccount_IdAccountAndCustomTrue(1L)).thenReturn(3L);

        assertThatThrownBy(() -> areaService.create(1L, new CreateAreaDTO("Extra", AreaColor.AZUL, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Limite de 3 áreas personalizadas");
    }

    @Test
    void shouldAllowFourthCustomAreaForPremiumAccount() {
        Account patron = account(1L, true);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(patron));
        when(areaRepository.existsBySlugIgnoreCaseAndAccountIsNull("extra")).thenReturn(false);
        when(areaRepository.existsBySlugIgnoreCaseAndAccount_IdAccount("extra", 1L)).thenReturn(false);
        when(areaRepository.save(any(Area.class))).thenAnswer(inv -> inv.getArgument(0));

        AreaDTO created = areaService.create(1L, new CreateAreaDTO("Extra", AreaColor.LIMA, "Meta extra"));

        assertThat(created.slug()).isEqualTo("extra");
        assertThat(created.custom()).isTrue();
    }

    @Test
    void shouldReturnCorrectSlotsForFreeAndPremium() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account(1L, false)));
        when(areaRepository.countByAccount_IdAccountAndCustomTrue(1L)).thenReturn(2L);

        AreaSlotsDTO freeSlots = areaService.getSlots(1L);
        assertThat(freeSlots.used()).isEqualTo(2);
        assertThat(freeSlots.limit()).isEqualTo(3);
        assertThat(freeSlots.remaining()).isEqualTo(1);

        when(accountRepository.findById(2L)).thenReturn(Optional.of(account(2L, true)));
        when(areaRepository.countByAccount_IdAccountAndCustomTrue(2L)).thenReturn(5L);

        AreaSlotsDTO premiumSlots = areaService.getSlots(2L);
        assertThat(premiumSlots.used()).isEqualTo(5);
        assertThat(premiumSlots.limit()).isNull();
        assertThat(premiumSlots.remaining()).isNull();
    }

    @Test
    void shouldRejectReservedOutrosColor() {
        Account acc = account(1L, false);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(acc));

        assertThatThrownBy(() -> areaService.create(1L, new CreateAreaDTO("Academia", AreaColor.OUTROS, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("OUTROS");
    }

    @Test
    void shouldReturn403WhenUpdatingOrDeletingSystemArea() {
        Area system = new Area(1L, "saude", "Saúde", AreaColor.ROSA, null, false, null);
        when(areaRepository.findById(1L)).thenReturn(Optional.of(system));

        assertThatThrownBy(() -> areaService.update(1L, 1L, new UpdateAreaDTO("Outro", null, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldReturn404AntiIdorWhenUpdatingAnotherUsersArea() {
        Account other = account(2L, false);
        Area foreign = new Area(9L, "tcc", "TCC", AreaColor.LIMA, null, true, other);
        when(areaRepository.findById(9L)).thenReturn(Optional.of(foreign));

        assertThatThrownBy(() -> areaService.update(1L, 9L, new UpdateAreaDTO("Hack", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldDeleteOwnedCustomAreaAndReassignQuestsToOutros() {
        Account owner = account(1L, false);
        Area custom = new Area(9L, "tcc", "TCC", AreaColor.LIMA, null, true, owner);
        Area outros = new Area(7L, "outros", "Outros", AreaColor.OUTROS, null, false, null);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(owner));
        when(areaRepository.findById(9L)).thenReturn(Optional.of(custom));
        when(areaRepository.findBySlugIgnoreCaseAndAccountIsNull("outros")).thenReturn(Optional.of(outros));

        areaService.delete(1L, 9L);

        verify(questRepository).reassignArea(9L, outros);
        verify(areaRepository).delete(custom);
    }

    @Test
    void shouldFindAccessibleAreaByAccentedSlug() {
        Area saude = new Area(1L, "saude", "Saúde", AreaColor.ROSA, null, false, null);
        when(areaRepository.findBySlugIgnoreCaseAndAccount_IdAccount("saude", 1L)).thenReturn(Optional.empty());
        when(areaRepository.findBySlugIgnoreCaseAndAccountIsNull("saude")).thenReturn(Optional.of(saude));

        Area found = areaService.findAccessibleBySlugOrThrow(1L, "Saúde");

        assertThat(found.getSlug()).isEqualTo("saude");
    }

    @Test
    void shouldRejectNullOrBlankSlugOnLookup() {
        assertThatThrownBy(() -> areaService.findAccessibleBySlugOrThrow(1L, null))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> areaService.findAccessibleBySlugOrThrow(1L, "   "))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
