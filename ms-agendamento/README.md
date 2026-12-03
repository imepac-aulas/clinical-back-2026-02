# Módulo agendamento

Este módulo faz parte do projeto `clinicalapi` e segue o pacote base:

`br.edu.imepac.clinicalapi.agendamento`

## Estrutura principal

```text
src/
  main/
    java/
      br/
        edu/
          imepac/
            clinicalapi/
              agendamento/
                ApplicationAgendamento.java
                entities/
                repositories/
                services/
                controllers/
                dto/
                mapper/
                exceptions/
                config/
                validation/
                integracao/
```

## Convenções

- `entities`: entidades de domínio / JPA
- `repositories`: interfaces de persistência
- `services`: regras de negócio
- `controllers`: endpoints REST
- `dto`: request/response da API
- `mapper`: conversão entre DTOs e entidades
- `exceptions`: exceções e tratamento de erros
- `config`: configurações do Spring e beans (fuso horário, CORS)
- `validation`: validações e regras específicas
- `integracao`: conversa com o ms-administrativo (token do Keycloak, cliente HTTP, conferência dos cadastros e eventos do RabbitMQ)

---

## Implementação do módulo de agendamento

### Requisitos

- JDK 25 e Maven (padrão do `pom.xml` da raiz da turma). O projeto usa Spring Boot 3.5.
- Docker com o plugin Compose.
- O arquivo `.env` na **raiz** do repositório (copie de `.env.example` da raiz e preencha). O agendamento usa
  `AGENDAMENTO_DB_USER`, `AGENDAMENTO_DB_PASSWORD`, `KEYCLOAK_AGENDAMENTO_SECRET`, `RABBITMQ_USER` e `RABBITMQ_PASSWORD`.

### Como rodar (com a turma, pelo docker-compose.yml da raiz)

**Tudo no Docker:** na raiz do repositório, `docker compose up -d --build`. Sobe os bancos, o RabbitMQ, o Keycloak,
o ms-administrativo, o ms-agendamento e o api-gateway.
- Direto no agendamento: `http://localhost:8082/swagger-ui.html`
- Pelo gateway (precisa do token do Keycloak): `http://localhost:8080/agendamento/api/agendamentos`

**Agendamento pelo IntelliJ e o resto no Docker:**
1. Na raiz: `docker compose up -d postgres-agendamento postgres-administrativo rabbitmq keycloak ms-administrativo`.
2. No IntelliJ, execute `ApplicationAgendamento`. Ele lê o `.env` da raiz sozinho; na primeira subida o Flyway cria as tabelas.
3. A API sobe em `http://localhost:8082`.
   - Documentação interativa (Swagger): `http://localhost:8082/swagger-ui.html`
   - Contrato em YAML: `http://localhost:8082/contract/openapi-agendamento.yaml`
   - Saúde do serviço: `http://localhost:8082/actuator/health` (responde `"status":"UP"` com a API e o banco no ar)

**Testes automáticos:** `mvn test -pl ms-agendamento -am` (na raiz). Rodam sem banco e sem os outros microsserviços.

**Sozinho, sem o projeto dos outros grupos:** use o `docker-compose.yml` desta pasta (só o banco) e o administrativo
falso: `python3 docs/administrativo-falso.py` (ou, sem Python, `docker run --rm -it -p 8081:8081 -p 8180:8180 -v "%cd%\docs:/app" python:3.12-slim python /app/administrativo-falso.py` no CMD, dentro desta pasta).
Crie `ms-agendamento/.env` a partir de `ms-agendamento/.env.example`. Depois rode `bash docs/testar-api.sh` (banco vazio) e `bash docs/testar-integracao.sh`.

### Banco de dados (PostgreSQL + Flyway)

- Cada microsserviço tem o seu banco. O deste módulo é o `clinical_agendamento`, no Postgres 16 do `docker-compose.yml` (porta `5434` no computador, usuário e senha `clinical`).
- Para apontar para outro banco, use as variáveis de ambiente `DB_URL`, `DB_USER` e `DB_PASSWORD` (os valores padrão estão em `application.yml`).
- Quem cria e altera as tabelas é o **Flyway**, pelos arquivos em `src/main/resources/db/migration`. O Hibernate só confere se as tabelas batem com as entidades (`ddl-auto: validate`) e a aplicação não sobe se algo estiver diferente.
- **Regra de ouro:** nunca edite um arquivo `V...` que já foi rodado. Para mudar o banco (coluna nova, índice...), crie o próximo arquivo (`V2__descricao.sql`, `V3__...`) e, se for o caso, ajuste a entidade Java na mesma alteração.
- O banco ainda tem uma segunda proteção contra horário duplicado: uma restrição (`ex_item_sem_conflito`) que impede dois itens não cancelados do mesmo médico com horários que se cruzam. Ela usa a extensão `btree_gist`, que o `V1` cria sozinho.
- Zerar o banco (apaga tudo): `docker compose down -v` e depois `docker compose up -d`.
- Parar sem perder dados: `docker compose down`.

### Integração com o ms-administrativo

O ms-administrativo é o dono dos cadastros (pacientes, médicos, procedimentos, convênios, insumos e os **horários de
atendimento dos médicos**). O agendamento guarda só os ids e confere tudo lá antes de salvar, seguindo o contrato do
grupo deles (`openapi-administrativo.yaml`, `asyncapi-administrativo.yaml` e o PDF "Contrato de integração").

**Como a conexão funciona**

1. **Token**: o `ClientCredentialsTokenProvider` pede um token ao Keycloak (realm `clinical`, `grant_type=client_credentials`,
   client `ms-agendamento`) e guarda até perto de vencer (o token vale 15 min).
2. **Chamadas**: o `HttpClienteAdministrativo` manda `Authorization: Bearer <token>` em toda chamada. Se o
   ms-administrativo responder 401, pega um token novo e tenta mais uma vez.
3. **Eventos** (opcional, `INTEGRACAO_EVENTOS=true`): fila `ms-agendamento` ligada à exchange `adm.events` com a routing
   key `medico.*`. Quando um médico é inativado ou removido lá, a agenda dele é desativada aqui.

**O que é conferido em cada agendamento** (rotas do ms-administrativo)

| O quê | Rota | Regra |
|---|---|---|
| Paciente | `GET /integracao/pacientes/{id}/situacao` | precisa existir e estar ativo |
| Médico (também ao criar a agenda) | `GET /integracao/medicos/{id}/situacao` | precisa existir e estar ativo |
| Procedimento | `GET /procedimentos/{id}` | precisa existir e estar ativo |
| Médico x procedimento | `GET /integracao/medicos/{id}/atende?especialidadeId=` | o médico precisa atender a especialidade do procedimento |
| Insumo | `GET /insumos/{id}` | precisa existir e estar ativo |
| Convênio | `GET /integracao/pacientes/{id}/convenios/vigentes?data=` | o paciente precisa ter o convênio vigente no dia de cada atendimento. Sem `numeroCarteirinha`, usamos a do cadastro; com um número diferente, 422 |
| Horário | `GET /disponibilidades/agenda?medicoId=&data=` | o atendimento precisa caber em um horário do médico naquele dia. A sala desse horário é gravada no item (`salaId`) |

- Cadastro que não existe ou está inativo → **422** (ex.: `Paciente 99 não encontrado no ms-administrativo.`). Nada é salvo.
- Keycloak ou ms-administrativo fora do ar, demorando mais que `INTEGRACAO_TIMEOUT`, token recusado ou sem permissão → **503**, com a causa na mensagem e no log.
- As chamadas ao ms-administrativo acontecem **antes** de travar a agenda no banco, pra não segurar a trava esperando a rede.
- O **atendente** (`atendenteId`/`responsavelId`) não é conferido: o ms-administrativo não libera a consulta de funcionários para outros serviços.

**Endereços** (variáveis de ambiente; os padrões estão em `application.yml`):

| Onde o agendamento roda | `ADMINISTRATIVO_URL` | `KEYCLOAK_TOKEN_URI` |
|---|---|---|
| Fora do Docker (padrão) | `http://localhost:8081` | `http://localhost:8180/realms/clinical/protocol/openid-connect/token` |
| Dentro do docker compose da raiz | `http://ms-administrativo:8081` | `http://keycloak:8080/realms/clinical/protocol/openid-connect/token` |

Os nomes antigos do grupo (`MS_ADMINISTRATIVO_URL` e `KEYCLOAK_TOKEN_URL`) também funcionam.

**Conferir a conexão:** `GET http://localhost:8082/api/integracoes` mostra pra onde aponta (sem mostrar o segredo) e
`GET http://localhost:8082/api/integracoes/teste` pega um token e faz uma chamada de verdade ao ms-administrativo.

**Testar sem o projeto do outro grupo:** `docs/administrativo-falso.py` sobe um Keycloak (porta 8180) e um
ms-administrativo (porta 8081) falsos, com as mesmas rotas e o mesmo JSON do contrato (veja "Sozinho" acima).

**O segredo:** fica no `.env` da raiz (`KEYCLOAK_AGENDAMENTO_SECRET`), nunca no código nem no GitHub. O `.env` está no `.gitignore`.

**O que os outros grupos usam daqui:** atendimento, financeiro e estoque buscam os dados de um item em `GET /api/agendamentos/itens/{itemId}` (paciente, convênio, médico, procedimento, sala, horário e preço). O atendimento marca o resultado com `PATCH /api/agendamentos/{id}/status` (`REALIZADO` ou `FALTOU`).

### Contrato da API (OpenAPI)

- O contrato está em `src/main/resources/static/contract/openapi-agendamento.yaml`, escrito à mão, no mesmo formato do exemplo do professor. O Swagger mostra esse arquivo.
- É o que os outros grupos usam para saber como chamar o agendamento (rotas, campos, obrigatórios e códigos de erro).
- **Quando mudar uma rota, um campo de DTO ou um código de erro, atualize o contrato na mesma alteração** e avise os grupos que consomem o módulo.

### Endpoints

| Método | Rota | O que faz |
|---|---|---|
| POST | `/api/agendas` | Cria a agenda de um médico |
| GET | `/api/agendas` · `/api/agendas/{id}` · `/api/agendas/medico/{medicoId}` | Consulta agendas |
| GET | `/api/agendas/medico/{medicoId}/horarios-livres?data=&duracao=` | Horários livres do médico no dia (com a sala) |
| PATCH | `/api/agendas/{id}/ativo` | Ativa ou desativa a agenda |
| POST | `/api/agendas/{id}/bloqueios` | Bloqueia um período (férias, congresso...) |
| DELETE | `/api/agendas/{id}/bloqueios/{bloqueioId}` | Remove um bloqueio |
| POST | `/api/agendamentos` | Cria agendamento com 1 ou mais itens (e preço opcional) |
| GET | `/api/agendamentos?pacienteId=&medicoId=&status=` | Lista com filtros opcionais |
| GET | `/api/agendamentos/{id}` | Consulta um agendamento |
| GET | `/api/agendamentos/{id}/historico` | Histórico de mudanças |
| GET | `/api/agendamentos/itens/{itemId}` | Busca um item com paciente, convênio, horário e preço |
| PUT | `/api/agendamentos/{id}` | Altera convênio, carteirinha e observações |
| PATCH | `/api/agendamentos/{id}/status` | Confirma, cancela, marca como realizado ou falta |
| PATCH | `/api/agendamentos/{id}/itens/{itemId}/cancelamento` | Cancela um item |
| PATCH | `/api/agendamentos/{id}/itens/{itemId}/horario` | Reagenda um item |
| GET | `/api/integracoes` | Mostra pra onde a integração aponta (sem o segredo) |
| GET | `/api/integracoes/teste` | Testa o token do Keycloak e uma chamada ao ms-administrativo |
| GET | `/actuator/health` | Saúde do serviço e do banco |

Exemplos prontos para copiar estão em `docs/EXEMPLOS.md`.

### Códigos de erro

Todo erro volta no mesmo formato (`ErroResponse`: `timestamp`, `status`, `erro`, `mensagem`, `detalhes`).

| Código | Quando |
|---|---|
| 400 | Dados inválidos: campo obrigatório faltando, JSON malformado, data/id com formato errado, parâmetro fora do limite |
| 404 | Agenda, agendamento, item ou rota não encontrados |
| 405 | Método HTTP errado para a rota |
| 409 | Horário já ocupado, agenda duplicada, disponibilidade sobreposta, período com atendimentos |
| 422 | Regra de negócio violada (inclui cadastro inexistente ou inativo no ms-administrativo e convênio não vigente) |
| 503 | Keycloak ou ms-administrativo fora do ar, token recusado ou sem permissão |
| 500 | Erro inesperado (o detalhe vai só para o log, não para a resposta) |

### Regras de negócio

- Um agendamento tem 1 ou mais itens; cada item é um procedimento com médico, início e fim.
- O horário do item precisa: estar no futuro, começar e terminar no mesmo dia, caber em um **horário de atendimento** do médico naquele dia (vem do ms-administrativo), não cair em um **bloqueio** da agenda e não colidir com outro atendimento não cancelado do mesmo médico.
- O procedimento precisa ser de uma especialidade que o médico atende, e o convênio precisa estar vigente para o paciente no dia do atendimento (ms-administrativo).
- "Agora" é sempre o horário da clínica (`America/Sao_Paulo`, configurável em `FUSO_HORARIO`), mesmo que o servidor esteja em outro fuso.
- Status do agendamento: `AGENDADO` → `CONFIRMADO` ou `CANCELADO`; `CONFIRMADO` → `REALIZADO`, `FALTOU` ou `CANCELADO`. Os três últimos são finais. Cancelar exige motivo.
- Mudar o status do agendamento muda os itens ainda ativos. Cancelar todos os itens, um a um, cancela o agendamento.
- Toda mudança de status, cancelamento de item e reagendamento grava um registro em `HistoricoAgendamento`.
- Só é possível bloquear um período da agenda se não houver atendimento ativo nele.
- Horários livres: cada horário de atendimento do dia (ms-administrativo) é dividido em horários do tamanho pedido, tirando os que já passaram, os bloqueados e os ocupados.
- Os bloqueios daqui (férias, congresso...) continuam existindo e só podem ser criados se não houver atendimento no período. As folgas cadastradas no ms-administrativo (`EXCECAO` com `disponivel=false`) já chegam descontadas.
- Dois pedidos ao mesmo tempo para o mesmo horário: a agenda do médico fica travada (lock no banco) durante a criação ou o reagendamento, então o segundo pedido espera o primeiro terminar e recebe 409. Se mesmo assim algo escapar, a restrição do próprio banco recusa o horário duplicado e a API também responde 409.
- Não existe exclusão de agendamento: o caminho é cancelar, para preservar o histórico.

### Variáveis de ambiente

| Variável | Padrão | Para quê |
|---|---|---|
| `SERVER_PORT` | `8082` | Porta da API |
| `DB_URL` | `jdbc:postgresql://localhost:5434/clinical_agendamento` | Banco (PostgreSQL do compose da raiz) |
| `DB_USER` / `DB_PASSWORD` | `AGENDAMENTO_DB_USER` / `AGENDAMENTO_DB_PASSWORD` do `.env` | Usuário e senha do banco |
| `FUSO_HORARIO` | `America/Sao_Paulo` | Fuso usado como "agora" |
| `CORS_ORIGENS` | `*` | Endereços do front-end que podem chamar a API, separados por vírgula |
| `ADMINISTRATIVO_URL` | `http://localhost:8081` | Endereço do ms-administrativo |
| `KEYCLOAK_TOKEN_URI` | `http://localhost:8180/realms/clinical/protocol/openid-connect/token` | Onde pegar o token |
| `KEYCLOAK_CLIENT_ID` | `ms-agendamento` | Client do agendamento no Keycloak |
| `KEYCLOAK_CLIENT_SECRET` | `KEYCLOAK_AGENDAMENTO_SECRET` do `.env` | Segredo do client. Obrigatório |
| `INTEGRACAO_TIMEOUT` | `3s` | Tempo máximo esperando o Keycloak ou o ms-administrativo |
| `INTEGRACAO_EVENTOS` | `false` | Liga o consumidor de eventos do RabbitMQ |
| `RABBITMQ_HOST` / `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `localhost` / `guest` / `guest` | RabbitMQ (só com eventos ligados) |

### Decisões a confirmar com o professor e com os outros grupos

1. **Valores dos enums de status** (`AGENDADO`, `CONFIRMADO`, `CANCELADO`, `REALIZADO`, `FALTOU`): o diagrama não lista.
2. **Fórmula do preço** (em `PrecoService`): o diagrama traz os campos, mas não a conta.
3. **Relação entre `AgendaMedico` e `ItemAgendamento`**: hoje o vínculo é pelo `medicoId`.
4. **Portas e nomes dos bancos** de cada serviço, se forem rodar tudo na mesma máquina.
5. **Permissão de leitura de funcionários** para o client `ms-agendamento`, se quisermos conferir o `atendenteId` (pedir ao grupo do ms-administrativo).
6. **Disponibilidade**: os horários de atendimento passaram a ser do ms-administrativo (eles publicaram `/disponibilidades/agenda` para o agendamento). Se o diagrama do professor colocar `Disponibilidade` no agendamento, confirmar com ele.
