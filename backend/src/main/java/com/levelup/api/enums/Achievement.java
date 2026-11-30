package com.levelup.api.enums;

public enum Achievement {
    PRIMEIRA("primeira", "Primeira missão", "Cumpriu a primeira missão."),
    SEMANA("semana", "Semana cheia", "7 dias seguidos cumprindo missões."),
    MES("mes", "Mês de ferro", "30 dias seguidos cumprindo missões."),
    CEM("cem", "Cem missões", "Cumpriu 100 missões."),
    RICO("rico", "Bolsa pesada", "Juntou 1.000 de ouro."),
    GUILDA("guilda", "Fundador", "Criou uma guilda."),
    ESTUDOS("estudos", "Rato de biblioteca", "50 missões de Estudos."),
    SAUDE("saude", "Corpo são", "50 missões de Saúde.");

    private final String code;
    private final String title;
    private final String description;

    Achievement(String code, String title, String description) {
        this.code = code;
        this.title = title;
        this.description = description;
    }

    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
}
