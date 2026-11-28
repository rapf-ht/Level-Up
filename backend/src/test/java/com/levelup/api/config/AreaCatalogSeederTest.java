package com.levelup.api.config;

import com.levelup.api.entities.Area;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.repository.AreaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AreaCatalogSeederTest {

    @Mock
    private AreaRepository areaRepository;

    private AreaCatalogSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new AreaCatalogSeeder(areaRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSeedDefaultAreasWhenNoneExist() {
        when(areaRepository.countByAccountIsNull()).thenReturn(0L);

        seeder.run(new DefaultApplicationArguments());

        ArgumentCaptor<List<Area>> captor = ArgumentCaptor.forClass(List.class);
        verify(areaRepository).saveAll(captor.capture());

        List<Area> seeded = captor.getValue();
        assertThat(seeded).hasSize(7);
        assertThat(seeded).extracting(Area::getSlug).containsExactly(
                "saude", "estudos", "trabalho", "casa", "financas", "lazer", "outros"
        );
        assertThat(seeded).extracting(Area::getColor).containsExactly(
                AreaColor.ROSA, AreaColor.ROXO, AreaColor.AZUL, AreaColor.CIANO,
                AreaColor.VERDE, AreaColor.LARANJA, AreaColor.OUTROS
        );
        assertThat(seeded).allMatch(area -> !Boolean.TRUE.equals(area.getCustom()) && area.getAccount() == null);
    }

    @Test
    void shouldSkipSeedingWhenDefaultAreasAlreadyExist() {
        when(areaRepository.countByAccountIsNull()).thenReturn(7L);

        seeder.run(new DefaultApplicationArguments());

        verify(areaRepository, never()).saveAll(any());
    }
}
