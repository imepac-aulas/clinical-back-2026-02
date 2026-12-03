# ms-atendimento

Microsserviço de atendimento clínico do projeto `clinicalapi`
(pacote base `br.edu.imepac.clinicalapi.atendimento`).

Stack: Java 25 · Spring Boot 3.5 · Spring Data JPA · Flyway · PostgreSQL 16 · springdoc (Swagger).

---

## Como rodar

### 1. Subir o banco (PostgreSQL, **não** MySQL)

Na pasta `ms-atendimento`:

```bash
docker compose up -d
```

Isso cria o container `postgres-atendimento` na porta **5433** (banco `db_atendimento`,
usuário/senha `atendimento`). No Docker Desktop ele aparece como projeto
`ms-atendimento` → `postgres-atendimento` (imagem `postgres:16`).

> Um container `mysql` de outro projeto (por exemplo `backend-folhapagamento`) **não**
> serve para este serviço. Os dois podem rodar ao mesmo tempo porque usam portas diferentes.

### 2. Subir a aplicação

Na raiz do projeto (onde está o `pom.xml` pai):

```bash
mvn -pl ms-atendimento -am spring-boot:run
```

Ou no IntelliJ: rode `ApplicationAtendimento`.

O Flyway cria as tabelas sozinho (migrations `V1` a `V7`), e o Hibernate só valida o schema.

- API: http://localhost:8083
- Swagger: http://localhost:8083/swagger-ui.html

Variáveis opcionais: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `SERVER_PORT`.

---

## Problemas comuns

### `Connection refused` / `localhost:5433`
O Postgres não está rodando. Rode `docker compose up -d` na pasta `ms-atendimento`.

### `Schema-validation: missing table ...`
Alguém criou tabelas na mão ou o banco ficou sujo. Para recriar do zero:
`docker compose down -v && docker compose up -d`. Atenção: isso apaga os dados.

---

## Fluxo e regras de negócio

```
Prontuário (1 por paciente)
  └── Atendimento  EM_ANDAMENTO → FINALIZADO | CANCELADO
        ├── Registros clínicos
        ├── Diagnósticos (CID-10)
        ├── Prescrições → itens
        ├── Solicitações de exame → itens (opcionalmente originadas de um diagnóstico)
        ├── Consumo de insumos
        └── Resultados de exame → anexos
```

- Um paciente tem só **um** prontuário. O `pacienteId` do atendimento é copiado do prontuário.
- Um `itemAgendamentoId` gera no máximo um atendimento.
- Registros, diagnósticos, prescrições, solicitações e insumos só podem ser criados, alterados
  ou excluídos com o atendimento **EM_ANDAMENTO**.
- Resultados de exame podem ser lançados depois do atendimento finalizado, mas não se ele estiver cancelado.
- Para publicar um resultado, ele precisa de laudo ou de anexo. Depois de **PUBLICADO**,
  o resultado não pode mais ser alterado nem excluído.
- Diagnóstico exige CID-10 **ou** descrição. Se o `medicoId` não for enviado, vale o médico do atendimento.

## Endpoints

| Recurso | Endpoints |
|---|---|
| Prontuários | `POST /prontuarios` · `GET /prontuarios` · `GET /prontuarios/{id}` · `GET /prontuarios/paciente/{pacienteId}` · `PUT /prontuarios/{id}` · `DELETE /prontuarios/{id}` |
| Atendimentos | `POST /atendimentos` · `GET /atendimentos?pacienteId=&medicoId=&prontuarioId=&status=` · `GET /atendimentos/{id}` · `PUT /atendimentos/{id}` · `PATCH /atendimentos/{id}/finalizar` · `PATCH /atendimentos/{id}/cancelar` |
| Registros clínicos | `POST/GET /atendimentos/{id}/registros-clinicos` · `GET/PUT/DELETE /registros-clinicos/{id}` |
| Diagnósticos | `POST/GET /atendimentos/{id}/diagnosticos` · `GET/PUT/DELETE /diagnosticos/{id}` · `GET /pacientes/{pacienteId}/diagnosticos` |
| Prescrições | `POST/GET /atendimentos/{id}/prescricoes` · `GET/PUT/DELETE /prescricoes/{id}` |
| Solicitações de exame | `POST/GET /atendimentos/{id}/solicitacoes-exame` · `GET/PUT/DELETE /solicitacoes-exame/{id}` |
| Consumo de insumos | `POST/GET /atendimentos/{id}/consumos-insumo` · `GET/PUT/DELETE /consumos-insumo/{id}` |
| Resultados de exame | `POST/GET /atendimentos/{id}/resultados-exame` · `GET/PUT/DELETE /resultados-exame/{id}` · `PATCH /resultados-exame/{id}/publicar` · `POST /resultados-exame/{id}/anexos` · `DELETE /anexos/{anexoId}` |

Erros seguem um formato único:

```json
{ "timestamp": "...", "status": 422, "erro": "Unprocessable Entity",
  "mensagem": "Atendimento ... está FINALIZADO e não pode mais ser alterado",
  "caminho": "/atendimentos/.../prescricoes" }
```

Códigos: 400 (validação, com a lista `campos`) · 404 (não encontrado) · 409 (integridade do banco) · 422 (regra de negócio, inclui id que não existe em outro setor).

### Exemplo rápido

```bash
# 1) prontuário
curl -X POST localhost:8083/prontuarios -H "Content-Type: application/json" \
  -d '{"pacienteId":1,"alergias":"Dipirona"}'

# 2) atendimento (use o id do prontuário retornado)
curl -X POST localhost:8083/atendimentos -H "Content-Type: application/json" \
  -d '{"prontuarioId":"<ID_PRONTUARIO>","medicoId":1,"tipo":"CONSULTA","queixaPrincipal":"Febre"}'

# 3) prescrição
curl -X POST localhost:8083/atendimentos/<ID_ATENDIMENTO>/prescricoes -H "Content-Type: application/json" \
  -d '{"orientacoes":"Repouso","itens":[{"medicamento":"Paracetamol","dosagem":"750mg","frequencia":"8/8h","duracao":"3 dias","viaAdministracao":"ORAL"}]}'

# 4) finalizar
curl -X PATCH localhost:8083/atendimentos/<ID_ATENDIMENTO>/finalizar
```

Valores de enum: `tipo` = CONSULTA, RETORNO, URGENCIA, EXAME, PROCEDIMENTO ·
`gravidade` = LEVE, MODERADA, GRAVE, CRITICA · `status` do resultado = PENDENTE, EM_ANALISE, PUBLICADO, CANCELADO.

## Integrações

Cada setor tem banco próprio; a conversa é só por HTTP. Os IDs de outros setores (`pacienteId`, `medicoId`,
`procedimentoId`, `insumoId`, `itemAgendamentoId`, `responsavelId`, `autorId`) são **numéricos (`Long`)**, o mesmo `id`
que o Administrativo e o Agendamento usam nas rotas deles. Os IDs internos do Atendimento (prontuário, atendimento,
prescrição etc.) continuam UUID.

Tudo vem **desligado**: o serviço sobe e funciona sozinho. Para ligar um setor, defina as variáveis de ambiente
(sem mexer em código):

| Setor | Variáveis | O que o Atendimento faz |
|---|---|---|
| Administrativo | `ADMINISTRATIVO_ENABLED=true`, `ADMINISTRATIVO_URL` (padrão `http://localhost:8081`), `ADMINISTRATIVO_KEYCLOAK_TOKEN_URL`, `ADMINISTRATIVO_KEYCLOAK_CLIENT_ID`, `ADMINISTRATIVO_KEYCLOAK_CLIENT_SECRET` | Confere paciente (ao criar prontuário), médico (ao iniciar atendimento e em diagnóstico de outro médico) e procedimento (atendimento e itens de exame) |
| Agendamento | `AGENDAMENTO_ENABLED=true`, `AGENDAMENTO_URL` (padrão `http://localhost:8082`) | Ao iniciar, confere o item de agendamento (existe, não está cancelado, é do mesmo paciente do prontuário). Ao finalizar, marca o agendamento como `REALIZADO` |
| Financeiro | `FINANCEIRO_ENABLED=true`, `FINANCEIRO_URL` (padrão `http://localhost:8084`), `FINANCEIRO_CAMINHO` (padrão `/api/v1/integracoes/atendimentos/faturamentos`), `FINANCEIRO_DIAS_VENCIMENTO` (padrão 15) | Ao finalizar, envia o faturamento: `valor` = `valorBase` do procedimento no Administrativo, `categoria` CONSULTA ou EXAME e `itens` com os insumos consumidos (`custoUnitario` vindo do Administrativo). Usa token do Keycloak (permissão `integracao-atendimento` no Financeiro) |
| Estoque | `ESTOQUE_ENABLED`, `ESTOQUE_URL` (padrão `http://localhost:8083`) | Ao registrar consumo com `reservaEstoqueId`, chama `POST /api/reservas/{id}/consumir`. Sem `reservaEstoqueId`, não chama o Estoque |

Comportamento quando ligado:
- Id que não existe (ou está inativo) no outro setor → **422**. Setor fora do ar → o Atendimento **segue sem conferir** e só
  registra um aviso no log: ele nunca fica parado por causa de outro setor, e nenhum setor depende dele.
- Avisos de **finalização** (agendamento e financeiro) acontecem depois que o atendimento é salvo e são "melhor
  esforço": se falharem, só geram aviso no log e o atendimento continua finalizado.
- Cancelar um atendimento não altera o agendamento.
- O Agendamento só aceita `REALIZADO` a partir de `CONFIRMADO`; por isso, se o agendamento ainda estiver `AGENDADO`,
  o Atendimento confirma antes.

**Administrativo — acesso:** as rotas `/integracao/*` exigem token do Keycloak com a permissão `INTEGRACAO_CONSULTAR`.
É preciso pedir ao grupo do Administrativo um *client* `ms-atendimento` no realm `clinical`. A rota
`GET /procedimentos/{id}` tem permissão própria (confirmar com eles). Nunca coloque o segredo no Git.

**Estoque:** o ms-estoque consome por **reserva** (UUID), criada pelo Agendamento. O Atendimento só consome se o
`reservaEstoqueId` for informado no consumo. O Estoque consome a reserva inteira (o kit), não um insumo avulso.

**Financeiro — acesso:** o token precisa da audiência `financeiro-api` e da permissão `integracao-atendimento`; o Atendimento
usa o mesmo client `ms-atendimento` do Keycloak. O `insumo` é consultado em `GET /insumos/{id}` no Administrativo
(permissão `INSUMO_CONSULTAR`). Se o Administrativo estiver desligado ou fora do ar, o faturamento não é enviado.

**Ainda não conferidos:** `responsavelId` e `autorId` (quem registrou), porque o contrato do Administrativo não tem
rota de funcionário para integração.

**Portas dos contratos:** Administrativo 8081 · Agendamento 8082 · Estoque 8083 · Financeiro 8084. O Atendimento usa 8083 por padrão e coincide com o Estoque: ao rodar os dois juntos, defina `SERVER_PORT` (por exemplo 8086).

## Estrutura

```text
atendimento/
  clients/       chamadas aos outros setores (administrativo, agendamento, financeiro, estoque)
  config/        OpenAPI, serialização de páginas
  controllers/   endpoints REST
  dto/           requests/responses (records)
  entities/      entidades JPA (+ enums/)
  exceptions/    exceções e handler global
  mapper/        conversão DTO <-> entidade
  repositories/  Spring Data JPA
  services/      regras de negócio
  validation/    validações reutilizáveis
```
