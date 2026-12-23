package br.dev.inventario;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static br.dev.inventario.Fluxo.*;

@Service
class Estoque {
    private final JdbcTemplate sql;

    Estoque(JdbcTemplate sql) {
        this.sql = sql;
    }

    private static final RowMapper<Equipamento> MAPEAR = (rs, n) -> new Equipamento(
        rs.getString("patrimonio"), rs.getString("nome"), rs.getString("categoria"),
        Estado.valueOf(rs.getString("estado")), rs.getString("responsavel"));

    List<Equipamento> listar() {
        return sql.query("SELECT * FROM equipamento ORDER BY patrimonio", MAPEAR);
    }

    Equipamento buscar(String codigo) {
        return sql.query("SELECT * FROM equipamento WHERE patrimonio = ?", MAPEAR, codigo)
                .stream().findFirst().orElseThrow(Ausente::new);
    }

    @Transactional
    public Equipamento cadastrar(String codigo, String nome, String categoria) {
        sql.update("INSERT INTO equipamento (patrimonio, nome, categoria) VALUES (?, ?, ?)",
                codigo, nome.strip(), categoria.strip());
        registrar(codigo, "CADASTRO", nome.strip());
        return buscar(codigo);
    }

    @Transactional
    public Equipamento movimentar(String codigo, Acao acao, String detalhe) {
        // O bloqueio dura até o commit. A segunda retirada verá o estado já atualizado.
        Equipamento atual = sql.query("SELECT * FROM equipamento WHERE patrimonio = ? FOR UPDATE",
                MAPEAR, codigo).stream().findFirst().orElseThrow(Ausente::new);
        if (atual.estado() != acao.origem) {
            throw new Conflito("O equipamento mudou de situação ou a ação não é permitida.");
        }
        String pessoa = acao == Acao.RETIRAR ? detalhe.strip() : null;
        sql.update("UPDATE equipamento SET estado = ?, responsavel = ? WHERE patrimonio = ?",
                acao.destino.name(), pessoa, codigo);
        registrar(codigo, acao.name(), detalhe.strip());
        return buscar(codigo);
    }

    private void registrar(String codigo, String acao, String detalhe) {
        sql.update("INSERT INTO evento (patrimonio, acao, detalhe) VALUES (?, ?, ?)",
                codigo, acao, detalhe);
    }

    List<Evento> historico(String codigo) {
        buscar(codigo);
        return sql.query("SELECT * FROM evento WHERE patrimonio = ? ORDER BY id DESC",
                (rs, n) -> new Evento(rs.getLong("id"), rs.getString("acao"),
                    rs.getString("detalhe"), rs.getTimestamp("instante").toInstant()), codigo);
    }
}
