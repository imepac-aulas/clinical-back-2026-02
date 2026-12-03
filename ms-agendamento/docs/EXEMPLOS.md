# Exemplos de requisições (curl)

Suba a aplicação antes (`ApplicationAgendamento`). As datas abaixo usam **segunda-feira, 01/03/2027**.
Se essa data já tiver passado, troque por uma segunda-feira futura (o médico do exemplo atende na segunda).

Paciente, médico, procedimento, convênio, insumo e os horários de atendimento do médico são do
**ms-administrativo**: o agendamento confere tudo lá antes de salvar. Pra rodar os exemplos sem o projeto do
outro grupo, deixe o falso rodando em outro terminal e suba o agendamento com `KEYCLOAK_CLIENT_SECRET=segredo-falso`:

```bash
python3 docs/administrativo-falso.py
```

Ids que existem no falso: paciente 2, médico 1 (atende segunda das 08:00 às 12:00, sala 20), procedimento 5,
convênio 4 do paciente 2 (carteirinha `123`) e insumos 6 e 7. O atendente 3 não é conferido.

Pra rodar tudo isso de uma vez e ver OK ou FALHOU em cada chamada, use `bash docs/testar-api.sh`.

## 1. Criar a agenda do médico

```bash
curl -s -X POST http://localhost:8082/api/agendas \
  -H "Content-Type: application/json" \
  -d '{"medicoId": 1}'
```

Copie o `id` da resposta (é o `AGENDA_ID` usado nos bloqueios). O médico precisa existir e estar ativo no
ms-administrativo; senão a resposta é 422.

## 2. Horários de atendimento

Não são cadastrados aqui: ficam no ms-administrativo (`POST /disponibilidades` deles, tipo `DIARIA` ou `EXCECAO`).
O agendamento lê `GET /disponibilidades/agenda?medicoId=&data=` de lá sempre que precisa.

## 3. Ver os horários livres do médico na segunda

```bash
curl -s "http://localhost:8082/api/agendas/medico/1/horarios-livres?data=2027-03-01&duracao=30"
```

Devolve a lista `horarios` (08:00, 08:30, ... 11:30), cada um com a `salaId` do ms-administrativo. Qualquer um
deles pode ser usado no passo seguinte.

## 4. Criar um agendamento com preço

```bash
curl -s -X POST http://localhost:8082/api/agendamentos \
  -H "Content-Type: application/json" \
  -d '{
    "pacienteId": 2,
    "atendenteId": 3,
    "convenioId": 4,
    "numeroCarteirinha": "123",
    "observacoes": "Primeira consulta",
    "itens": [
      {
        "medicoId": 1,
        "procedimentoId": 5,
        "inicio": "2027-03-01T09:00:00",
        "fim": "2027-03-01T09:30:00",
        "composicaoPreco": {
          "custoMedico": 200.00,
          "percentualAcrescimoMedico": 10,
          "percentualAcrescimoInsumos": 20,
          "percentualCobertura": 80,
          "insumos": [
            {"insumoId": 6, "unidadeMedida": "un", "quantidade": 2, "custoUnitario": 15.50}
          ]
        }
      }
    ]
  }'
```

Resultado esperado no preço: `valorTotal` 257.20, `valorConvenio` 205.76, `valorPaciente` 51.44.
O item volta com `salaId` 20. Se `numeroCarteirinha` não for enviado, o agendamento usa a cadastrada no
ms-administrativo; se for enviado um número diferente do cadastro, a resposta é 422.

## 5. Confirmar o agendamento

```bash
curl -s -X PATCH http://localhost:8082/api/agendamentos/AGENDAMENTO_ID/status \
  -H "Content-Type: application/json" \
  -d '{"novoStatus": "CONFIRMADO", "responsavelId": 3, "motivo": "Paciente confirmou por telefone"}'
```

## 6. Testar o conflito de horário (deve retornar 409)

Repita o passo 4 com `inicio` 09:15 e `fim` 09:45.

## 7. Reagendar um item

```bash
curl -s -X PATCH http://localhost:8082/api/agendamentos/AGENDAMENTO_ID/itens/ITEM_ID/horario \
  -H "Content-Type: application/json" \
  -d '{"responsavelId": 3, "inicio": "2027-03-01T10:00:00", "fim": "2027-03-01T10:30:00", "motivo": "Pedido do paciente"}'
```

## 8. Cancelar o agendamento

```bash
curl -s -X PATCH http://localhost:8082/api/agendamentos/AGENDAMENTO_ID/status \
  -H "Content-Type: application/json" \
  -d '{"novoStatus": "CANCELADO", "responsavelId": 3, "motivo": "Paciente desistiu"}'
```

## 9. Consultar o histórico

```bash
curl -s http://localhost:8082/api/agendamentos/AGENDAMENTO_ID/historico
```

## 10. Buscar um item pelo id

Esse é o que o atendimento e o financeiro vão usar. Troque ITEM_ID pelo id de um item que veio na resposta do passo 4.

```bash
curl -s http://localhost:8082/api/agendamentos/itens/ITEM_ID
```

## 11. Ver a configuração e testar a conexão com o ms-administrativo

```bash
curl -s http://localhost:8082/api/integracoes          # pra onde aponta (o segredo não aparece)
curl -s http://localhost:8082/api/integracoes/teste    # pega um token no Keycloak e chama o ms-administrativo
```

## 12. Ver se o serviço está no ar

```bash
curl -s http://localhost:8082/actuator/health
```

## Códigos de resposta

| Código | Quando acontece |
|---|---|
| 201 | Criado com sucesso |
| 400 | Dados inválidos (campo faltando, id ou data com formato errado) |
| 404 | Agendamento, item ou agenda não encontrado |
| 409 | Conflito de horário ou agenda já existente |
| 405 | Método HTTP errado para a rota (ex.: PUT onde só existe GET/POST) |
| 422 | Regra de negócio violada (fora do horário de atendimento, bloqueio, status inválido, cadastro inexistente ou inativo no ms-administrativo, convênio não vigente...) |
| 500 | Erro inesperado (o detalhe vai para o log da aplicação) |
| 503 | Keycloak ou ms-administrativo fora do ar, token recusado ou sem permissão |
