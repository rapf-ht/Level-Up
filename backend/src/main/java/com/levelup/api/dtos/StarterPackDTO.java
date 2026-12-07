package com.levelup.api.dtos;

import java.util.List;

/**
 * Respostas das boas-vindas.
 * areas: slugs das áreas que a pessoa quer evoluir (saude, estudos, trabalho, casa, financas, lazer).
 * complete: true recebe todas as missões das áreas marcadas; false, só a primeira de cada uma.
 * skip: true começa do zero, sem missões.
 */
public record StarterPackDTO(
        List<String> areas,
        Boolean complete,
        Boolean skip
) {
}
