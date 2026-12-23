package br.dev.inventario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import static br.dev.inventario.Fluxo.*;

@RestController
@RequestMapping("/api/equipamentos")
class Api {
    private final Estoque estoque;

    Api(Estoque estoque) { this.estoque = estoque; }

    record Cadastro(@NotBlank @Pattern(regexp="[A-Za-z0-9-]{1,24}") String patrimonio,
                    @NotBlank @Size(max=100) String nome,
                    @NotBlank @Size(max=50) String categoria) {}

    record Movimento(@NotNull Acao acao, @NotBlank @Size(max=80) String detalhe) {}

    @GetMapping
    List<Equipamento> listar() { return estoque.listar(); }

    @GetMapping("/{id}")
    Equipamento consultar(@PathVariable String id) { return estoque.buscar(normalizar(id)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Equipamento cadastrar(@Valid @RequestBody Cadastro dados) {
        return estoque.cadastrar(normalizar(dados.patrimonio()), dados.nome(), dados.categoria());
    }

    @PostMapping("/{id}/movimentos")
    Equipamento registrar(@PathVariable String id, @Valid @RequestBody Movimento dados) {
        return estoque.movimentar(normalizar(id), dados.acao(), dados.detalhe());
    }

    @GetMapping("/{id}/historico")
    List<Evento> historico(@PathVariable String id) {
        return estoque.historico(normalizar(id));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> invalido() {
        return Map.of("erro", "Confira os campos obrigatórios, o patrimônio e os limites de tamanho.");
    }

    @ExceptionHandler(Ausente.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String, String> ausente() { return Map.of("erro", "Patrimônio não encontrado."); }

    @ExceptionHandler({Conflito.class, DuplicateKeyException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> conflito(RuntimeException ex) {
        return Map.of("erro", ex instanceof Conflito ? ex.getMessage() : "Patrimônio já cadastrado.");
    }
}
