package br.com.ifce.eventif.entity;

/** Tipos de atividade ofertados dentro de um evento. */
public enum TipoAtividade {
    PALESTRA("Palestra"),
    MINICURSO("Minicurso"),
    OFICINA("Oficina");

    private final String descricao;

    TipoAtividade(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
