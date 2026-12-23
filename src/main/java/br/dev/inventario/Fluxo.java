package br.dev.inventario;

import java.util.Locale;

final class Fluxo {
    enum Estado { DISPONIVEL, EM_USO, MANUTENCAO }

    enum Acao {
        RETIRAR(Estado.DISPONIVEL, Estado.EM_USO),
        DEVOLVER(Estado.EM_USO, Estado.DISPONIVEL),
        ENVIAR_MANUTENCAO(Estado.DISPONIVEL, Estado.MANUTENCAO),
        CONCLUIR_MANUTENCAO(Estado.MANUTENCAO, Estado.DISPONIVEL);

        final Estado origem;
        final Estado destino;

        Acao(Estado origem, Estado destino) {
            this.origem = origem;
            this.destino = destino;
        }
    }

    record Equipamento(String patrimonio, String nome, String categoria, Estado estado, String responsavel) {}
    record Evento(long id, String acao, String detalhe, java.time.Instant instante) {}

    static String normalizar(String patrimonio) {
        return patrimonio.strip().toUpperCase(Locale.ROOT);
    }

    static class Conflito extends RuntimeException {
        Conflito(String mensagem) { super(mensagem); }
    }

    static class Ausente extends RuntimeException {}
}
