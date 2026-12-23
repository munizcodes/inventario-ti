package br.dev.inventario;

import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InventarioTest {
    @Autowired TestRestTemplate http;
    static final String API = "/api/equipamentos";

    ResponseEntity<String> cadastrar(String id) {
        return http.postForEntity(API, Map.of("patrimonio", id, "nome", "ThinkPad",
                "categoria", "Notebook"), String.class);
    }

    String novo() {
        String id = "TI-" + UUID.randomUUID().toString().substring(0, 12);
        assertEquals(201, cadastrar(id).getStatusCode().value());
        return API + "/" + id;
    }

    int mover(String url, String acao) {
        return http.postForEntity(url + "/movimentos",
                Map.of("acao", acao, "detalhe", "Equipe A"), String.class).getStatusCode().value();
    }

    @Test void rejeitaPatrimonioInvalido() {
        assertEquals(400, cadastrar("!!!").getStatusCode().value());
    }

    @Test void detectaDuplicataSemDistinguirMaiusculas() {
        String id = novo().substring(API.length() + 1);
        assertEquals(409, cadastrar(id.toLowerCase(Locale.ROOT)).getStatusCode().value());
    }

    @Test void informaAusencia() {
        assertEquals(404, http.getForEntity(API + "/inexistente", String.class).getStatusCode().value());
    }

    @Test void devolucaoLiberaEquipamento() {
        String url = novo();
        assertEquals(200, mover(url, "RETIRAR"));
        assertEquals("Equipe A", http.getForObject(url, Map.class).get("responsavel"));
        assertEquals(200, mover(url, "DEVOLVER"));
        Map<?, ?> atual = http.getForObject(url, Map.class);
        assertNull(atual.get("responsavel"));
        assertEquals("DISPONIVEL", atual.get("estado"));
    }

    @Test void manutencaoBloqueiaRetirada() {
        String url = novo();
        assertEquals(200, mover(url, "ENVIAR_MANUTENCAO"));
        assertEquals(409, mover(url, "RETIRAR"));
        assertEquals(200, mover(url, "CONCLUIR_MANUTENCAO"));
        assertEquals(200, mover(url, "RETIRAR"));
    }

    @Test void rejeicaoNaoGeraEvento() {
        String url = novo();
        assertEquals(409, mover(url, "DEVOLVER"));
        assertEquals(1, http.getForObject(url + "/historico", List.class).size());
    }

    @Test void duasRetiradasSimultaneasGeramUmaEntrega() throws Exception {
        String url = novo();
        CyclicBarrier partida = new CyclicBarrier(2);
        Callable<Integer> tentativa = () -> {
            partida.await(5, TimeUnit.SECONDS);
            return mover(url, "RETIRAR");
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(tentativa);
            var b = pool.submit(tentativa);
            assertEquals(Set.of(200, 409), Set.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)));
        }
        assertEquals(2, http.getForObject(url + "/historico", List.class).size());
    }
}
