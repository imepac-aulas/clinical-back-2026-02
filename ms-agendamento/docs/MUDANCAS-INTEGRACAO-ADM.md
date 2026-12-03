# Integração com o ms-administrativo: o que mudou

Base: contrato do grupo do ms-administrativo (`openapi-administrativo.yaml` v1.1.0, `asyncapi-administrativo.yaml`
e o PDF "Contrato de integração"). Quando o nosso código e o deles discordavam, seguimos o deles.

## Conexão

- **Token do Keycloak** (`integracao/ClientCredentialsTokenProvider`): client credentials com o client
  `ms-agendamento`, guardado até perto de vencer. O segredo vem de `KEYCLOAK_CLIENT_SECRET` (`.env`, veja `.env.example`).
- **Cliente HTTP** (`integracao/administrativo/HttpClienteAdministrativo`): manda `Bearer <token>` em toda chamada, repete
  uma vez se receber 401, e transforma falha de rede, 401/403 e 5xx em 503 com a causa na mensagem.
- **Rotas certas**: saíram os palpites `/api/pacientes/{id}`, `/api/medicos/{id}`... e entraram as rotas do contrato
  (`/integracao/...`, `/procedimentos/{id}`, `/insumos/{id}`, `/disponibilidades/agenda`). A tabela está no README.
- **Eventos** (`integracao/eventos`): fila `ms-agendamento` ligada à `adm.events` com `medico.*`. Médico inativado ou
  removido lá → agenda desativada aqui. Desligado por padrão (`INTEGRACAO_EVENTOS=true` para ligar).
- `GET /api/integracoes` mostra a configuração; `GET /api/integracoes/teste` testa token + chamada de verdade.

## Regras novas no agendamento

- Paciente e médico precisam estar **ativos** (antes só se conferia se existiam).
- O médico precisa **atender a especialidade** do procedimento.
- O convênio precisa estar **vigente para o paciente no dia** do atendimento. Sem carteirinha, usamos a do cadastro;
  carteirinha diferente da cadastrada → 422.
- Insumo agora é conferido no ms-administrativo (o cadastro de insumos é deles; o ms-estoque escreve lá).
- Atendente não é mais conferido: o ms-administrativo não libera funcionários para outros serviços.

## Disponibilidade dos médicos agora é do ms-administrativo

O ms-administrativo já tem o cadastro de horários dos médicos (DIARIA/EXCECAO, com sala) e publicou
`GET /disponibilidades/agenda?medicoId=&data=` para o agendamento. Manter uma cópia aqui deixaria dois cadastros
diferentes do mesmo dado. Então:

- **Removidos**: entidade/tabela `Disponibilidade`, `DisponibilidadeRepository`, os DTOs e as rotas
  `POST/DELETE /api/agendas/{id}/disponibilidades`. A agenda (`AgendaMedico`) continua com o liga/desliga e os bloqueios.
- **Migration `V2__disponibilidade_no_administrativo.sql`**: apaga a tabela `disponibilidade` e cria `item_agendamento.sala_id`.
- **Novo campo `salaId`** no item (`ItemAgendamentoResponse`, `ItemAgendamentoDetalheResponse`) e em cada horário livre:
  é a sala do horário de atendimento em que o item foi encaixado.

## Configuração

- Variáveis novas: `KEYCLOAK_TOKEN_URL`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET`, `INTEGRACAO_EVENTOS`,
  `RABBITMQ_HOST/USER/PASSWORD`. Saíram: `INTEGRACAO_PACIENTE/MEDICO/...`, `MS_ESTOQUE_URL`, `INTEGRACAO_FALHAR_SE_INDISPONIVEL`.
- Dependência nova no `pom.xml`: `spring-boot-starter-amqp`.
- `.env` entrou no `.gitignore` e no `.dockerignore`.

## Testes e scripts

- `support/AdministrativoFalso`: ms-administrativo em memória para os testes (sem rede).
- `HttpClienteAdministrativoTest`: sobe um Keycloak + ms-administrativo falsos via HTTP e testa token, JSON e erros.
- `docs/administrativo-falso.py` substitui o `servicos-falsos.py`: Keycloak (8180) + ms-administrativo (8081) falsos
  com as mesmas rotas e JSON do contrato. `testar-api.sh` e `testar-integracao.sh` foram ajustados.
- O contrato `openapi-agendamento.yaml` foi para a versão 1.2.0 (avise os grupos que consomem o agendamento).

## Pendências para combinar

1. Pedir ao grupo do ms-administrativo o **segredo do client `ms-agendamento`** e conferir se ele tem as permissões
   que usamos: `INTEGRACAO_CONSULTAR`, `PROCEDIMENTO_CONSULTAR`, `INSUMO_CONSULTAR` e `DISPONIBILIDADE_CONSULTAR`.
2. Confirmar que eles publicam os eventos com `content_type = application/json` (o nosso consumidor depende disso).
3. Se o diagrama do professor puser `Disponibilidade` no agendamento, confirmar com ele a mudança de dono.
