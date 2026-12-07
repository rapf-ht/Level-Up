package com.levelup.api.service;

import com.levelup.api.dtos.AccountDTO;
import com.levelup.api.dtos.CreateQuestDTO;
import com.levelup.api.dtos.StarterPackDTO;
import com.levelup.api.dtos.StarterPackResultDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.enums.MissionType;
import com.levelup.api.enums.QuestDifficulty;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pacote inicial de missões, oferecido uma única vez nas boas-vindas de uma conta nova.
 * Poucas diárias (só elas tiram HP), tudo em Novato. As missões viram missões comuns da conta.
 */
@Service
@RequiredArgsConstructor
public class StarterPackService {

    record Template(String title, MissionType type, String area) {
    }

    static final List<Template> BASE = List.of(
            new Template("Beber 2 L de água", MissionType.DIARIA, "saude"),
            new Template("Planejar as 3 prioridades do dia", MissionType.HABITO, "outros"),
            new Template("Conhecer o Bazar Mágico e escolher um item para comprar", MissionType.AFAZER, "lazer")
    );

    // A primeira missão de cada área é a que entra no modo leve
    static final Map<String, List<Template>> BY_AREA = new LinkedHashMap<>();

    static {
        BY_AREA.put("saude", List.of(
                new Template("Dormir de 7 a 8 horas", MissionType.DIARIA, "saude"),
                new Template("Caminhar ou se exercitar por 20 minutos", MissionType.HABITO, "saude"),
                new Template("Comer uma fruta", MissionType.HABITO, "saude")));
        BY_AREA.put("estudos", List.of(
                new Template("Estudar por 30 minutos", MissionType.DIARIA, "estudos"),
                new Template("Ler 10 páginas", MissionType.HABITO, "estudos"),
                new Template("Organizar o material de estudo", MissionType.AFAZER, "estudos")));
        BY_AREA.put("trabalho", List.of(
                new Template("Responder às mensagens e e-mails pendentes", MissionType.HABITO, "trabalho"),
                new Template("Deixar a lista de amanhã pronta antes de encerrar", MissionType.DIARIA, "trabalho"),
                new Template("Fazer uma pausa de 5 minutos a cada hora", MissionType.HABITO, "trabalho")));
        BY_AREA.put("casa", List.of(
                new Template("Lavar a louça do dia", MissionType.HABITO, "casa"),
                new Template("Arrumar a cama", MissionType.DIARIA, "casa"),
                new Template("Organizar um cômodo ou gaveta", MissionType.AFAZER, "casa")));
        BY_AREA.put("financas", List.of(
                new Template("Anotar os gastos do dia", MissionType.DIARIA, "financas"),
                new Template("Revisar o orçamento da semana", MissionType.HABITO, "financas"),
                new Template("Listar as contas fixas do mês", MissionType.AFAZER, "financas")));
        BY_AREA.put("lazer", List.of(
                new Template("Dedicar 30 minutos a um hobby", MissionType.HABITO, "lazer"),
                new Template("Conversar com um amigo ou familiar", MissionType.HABITO, "lazer"),
                new Template("Planejar um passeio ou atividade para o fim de semana", MissionType.AFAZER, "lazer")));
    }

    private final AccountRepository accountRepository;
    private final QuestService questService;

    @Transactional
    public StarterPackResultDTO apply(Long accountId, StarterPackDTO dto) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
        if (!Boolean.TRUE.equals(account.getOnboardingPending())) {
            throw new ConflictException("As boas-vindas desta conta já foram concluídas.");
        }

        List<Template> chosen = Boolean.TRUE.equals(dto.skip())
                ? List.of()
                : choose(dto.areas(), Boolean.TRUE.equals(dto.complete()));
        for (Template t : chosen) {
            questService.create(accountId, new CreateQuestDTO(t.title(), null, QuestDifficulty.NOVATO, t.type(), t.area(), null));
        }

        account.setOnboardingPending(false);
        return new StarterPackResultDTO(chosen.size(), AccountDTO.fromEntity(accountRepository.save(account)));
    }

    static List<Template> choose(List<String> areas, boolean complete) {
        List<Template> chosen = new ArrayList<>(BASE);
        if (areas == null) {
            return chosen;
        }
        // Na ordem do catálogo, sem repetir área e ignorando slugs desconhecidos
        BY_AREA.forEach((slug, templates) -> {
            if (areas.stream().anyMatch(a -> a != null && slug.equals(AreaService.slugify(a)))) {
                chosen.addAll(complete ? templates : templates.subList(0, 1));
            }
        });
        return chosen;
    }
}
