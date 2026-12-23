# Inventário de TI

[![Integração MySQL](https://github.com/munizcodes/inventario-ti/actions/workflows/integracao.yml/badge.svg)](https://github.com/munizcodes/inventario-ti/actions/workflows/integracao.yml)

Quem está com o notebook? Quando foi devolvido? Por que o switch está em manutenção? O painel permite acompanhar cada equipamento pelo patrimônio e consultar as movimentações em ordem cronológica inversa.

**Java 21 · Spring Boot · Spring JDBC · MySQL 8.4 · JUnit 5 · Docker Compose**

![Prévia ilustrada com três equipamentos de demonstração](docs/painel.svg)

## Demonstração local

No Windows, inicie o Docker Desktop com contêineres Linux. No PowerShell, execute:

~~~powershell
git clone https://github.com/munizcodes/inventario-ti.git
cd inventario-ti
./iniciar.ps1
~~~

Abra [o painel local](http://127.0.0.1:5091/). Java e Maven rodam no Docker. O primeiro início baixa as imagens e as dependências. O script gera a senha do banco no arquivo privado `.env`. Preserve esse arquivo junto ao volume de dados.

Uma instalação nova começa vazia. Para demonstrar o fluxo:

1. Cadastre um notebook de patrimônio **TI-100**.
2. Em **Gerenciar**, selecione **Retirar** e informe **Equipe A** como responsável.
3. Consulte o histórico e devolva o notebook com a observação **Carregador conferido**.
4. Envie para manutenção por **Troca de bateria**. A retirada só volta a ser aceita depois da conclusão do reparo.

Use `docker compose stop` para interromper e `docker compose start` para retomar. Se alterar código, reinicie a aplicação com `docker compose restart app` para recompilar.

## Como evitar uma entrega duplicada

Duas pessoas podem abrir a ficha do mesmo item enquanto ele ainda aparece como disponível. A regra precisa funcionar mesmo se ambas enviarem a retirada ao mesmo tempo.

O [serviço de estoque](src/main/java/br/dev/inventario/Estoque.java) executa uma leitura com `SELECT ... FOR UPDATE` dentro de uma transação. A primeira requisição bloqueia a linha até gravar o novo estado e o evento. A segunda lê o estado atualizado e recebe **409 Conflict**. A rejeição não cria evento.

~~~mermaid
stateDiagram-v2
    [*] --> Disponivel : Cadastro
    Disponivel --> EmUso : Retirar
    EmUso --> Disponivel : Devolver
    Disponivel --> Manutencao : Enviar
    Manutencao --> Disponivel : Concluir reparo
~~~

O [esquema SQL](src/main/resources/schema.sql) mantém o patrimônio como chave primária, vincula eventos ao equipamento e exige responsável apenas para itens em uso. A [tabela de transições em Java](src/main/java/br/dev/inventario/Fluxo.java) define os movimentos permitidos.

## Testes de integração

Depois de executar o script inicial, use:

~~~powershell
docker compose --profile test run --rm testes
docker compose --profile test stop db-test
~~~

Os [sete testes JUnit](src/test/java/br/dev/inventario/InventarioTest.java) iniciam o Spring em porta aleatória e fazem chamadas HTTP com um MySQL separado e temporário. Cobrem patrimônio inválido, duplicidade, item inexistente, devolução, bloqueio por manutenção, histórico após rejeição e retiradas concorrentes.

No último teste, duas threads aguardam na mesma barreira antes de enviar a requisição. O resultado esperado é um HTTP 200, um HTTP 409 e exatamente dois eventos no banco, o cadastro e a retirada. A [verificação automática](.github/workflows/integracao.yml) também roda em pushes e pull requests.

## API REST

| Método | Caminho | Resultado |
|---|---|---|
| GET | /api/equipamentos | Lista de equipamentos |
| POST | /api/equipamentos | Cadastro com HTTP 201 |
| GET | /api/equipamentos/{id} | Ficha pelo código patrimonial |
| POST | /api/equipamentos/{id}/movimentos | Atualização de estado |
| GET | /api/equipamentos/{id}/historico | Eventos do mais recente ao mais antigo |

Exemplo de cadastro e retirada pelo PowerShell, com um código diferente do usado no painel:

~~~powershell
$api = 'http://127.0.0.1:5091/api/equipamentos'
Invoke-RestMethod $api -Method Post -ContentType application/json -Body '{"patrimonio":"TI-200","nome":"Latitude 5420","categoria":"Notebook"}'
Invoke-RestMethod "$api/TI-200/movimentos" -Method Post -ContentType application/json -Body '{"acao":"RETIRAR","detalhe":"Equipe B"}'
Invoke-RestMethod "$api/TI-200/historico"
~~~

As ações são `RETIRAR`, `DEVOLVER`, `ENVIAR_MANUTENCAO` e `CONCLUIR_MANUTENCAO`. O campo `detalhe` recebe o responsável na retirada e uma observação nas demais ações. Dados inválidos retornam 400, patrimônio inexistente retorna 404 e conflitos retornam 409.

## Escopo e referência

Projeto de estudo para uso local com dados fictícios. A aplicação não tem login, controle de permissões ou identificação de quem registrou cada evento. A busca e os filtros são executados no navegador. O MySQL não tem porta publicada no host.

A referência de estudo foi [IT Asset Management, de BM Consulting / Dhiraj](https://github.com/dhirajShinde11/it-asset-management/tree/0c4e5f6bcf7086a11e99b735600a492286dce559), sob [licença MIT](https://github.com/dhirajShinde11/it-asset-management/blob/0c4e5f6bcf7086a11e99b735600a492286dce559/LICENSE). Foram estudados o cadastro, as consultas e os testes de serviço. Esta implementação independente usa SQL explícito com Spring JDBC e concentra a demonstração no ciclo do equipamento e na disputa entre retiradas.
