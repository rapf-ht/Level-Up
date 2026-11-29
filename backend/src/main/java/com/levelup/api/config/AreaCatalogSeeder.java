package com.levelup.api.config;

import com.levelup.api.entities.Area;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.repository.AreaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "areas", havingValue = "true", matchIfMissing = true)
public class AreaCatalogSeeder implements ApplicationRunner {

    private final AreaRepository areaRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (areaRepository.countByAccountIsNull() > 0) {
            return;
        }

        List<Area> defaults = List.of(
                new Area(null, "saude", "Saúde", AreaColor.ROSA, "Corpo e mente: exercício, sono, alimentação, água.", false, null),
                new Area(null, "estudos", "Estudos", AreaColor.ROXO, "Aulas, leituras, cursos e revisões.", false, null),
                new Area(null, "trabalho", "Trabalho", AreaColor.AZUL, "Entregas, reuniões e tarefas que costumam ficar para depois.", false, null),
                new Area(null, "casa", "Casa", AreaColor.CIANO, "Limpeza, compras, contas da casa e consertos.", false, null),
                new Area(null, "financas", "Finanças", AreaColor.VERDE, "Gastos, economias e contas a pagar.", false, null),
                new Area(null, "lazer", "Lazer", AreaColor.LARANJA, "Hobbies, amigos e descanso. Também conta como missão.", false, null),
                new Area(null, "outros", "Outros", AreaColor.OUTROS, "Missões sem área.", false, null)
        );

        areaRepository.saveAll(defaults);
        log.info("Áreas padrão populadas com {} registros.", defaults.size());
    }
}
