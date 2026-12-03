#!/usr/bin/env bash
# testa a API do ms-agendamento de ponta a ponta, com a aplicação rodando.
# o script precisa de banco vazio. pra zerar: pare a aplicação, rode `docker compose down -v` e depois
# `docker compose up -d` (na pasta ms-agendamento), e suba a aplicação de novo.
# precisa também do ms-administrativo com os cadastros de docs/administrativo-falso.py. o mais fácil:
#   em outro terminal: python3 docs/administrativo-falso.py
#   e suba o agendamento com KEYCLOAK_CLIENT_SECRET=segredo-falso
# uso: bash docs/testar-api.sh            (ou: bash docs/testar-api.sh http://localhost:8082/api)

export LC_ALL=C   # pra printf usar ponto nos decimais
BASE=${1:-http://localhost:8082/api}
H='Content-Type: application/json'
ok=0
falhas=0

passou() { ok=$((ok + 1)); echo "OK     $1"; }
falhou() { falhas=$((falhas + 1)); echo "FALHOU $1 ($2)"; }
confere() { if [ "$2" = "$3" ]; then passou "$1"; else falhou "$1" "esperado $2, veio $3"; fi; }
# t "descrição" código-esperado [argumentos do curl]
t() { desc="$1"; esp="$2"; shift 2; got=$(curl -s -o /dev/null -w "%{http_code}" "$@"); confere "$desc" "$esp" "$got"; }
num() { printf '%.2f' "$1"; }

command -v curl > /dev/null || { echo "precisa do curl (sudo apt install curl)"; exit 2; }
command -v jq > /dev/null || { echo "precisa do jq (sudo apt install jq)"; exit 2; }
curl -s -o /dev/null "$BASE/agendas" || { echo "a aplicação não está respondendo em $BASE"; exit 2; }
if [ "$(curl -s "$BASE/integracoes/teste" | jq -r '.tokenOk and .administrativoOk')" != "true" ]; then
  echo "o agendamento não consegue falar com o Keycloak/ms-administrativo. veja: curl $BASE/integracoes/teste"
  echo "pra testar sem o projeto do outro grupo: python3 docs/administrativo-falso.py e KEYCLOAK_CLIENT_SECRET=segredo-falso"
  exit 2
fi
if [ "$(curl -s "$BASE/agendas" | jq length)" != "0" ]; then
  echo "o banco não está vazio. pare a aplicação (Ctrl + C), rode 'docker compose down -v' e 'docker compose up -d' na pasta ms-agendamento, suba a aplicação de novo e rode o script outra vez."
  exit 2
fi

# datas: uma segunda-feira daqui a 2 ou 3 semanas, e a terça seguinte
SEG=$(date -d "next monday +14 days" +%F)
TER=$(date -d "$SEG +1 day" +%F)
h() { echo "${SEG}T$1:00"; }   # h 09:30 -> 2026-12-14T09:30:00

# ag medico inicio fim -> corpo de um agendamento com um item
ag() { echo "{\"pacienteId\":2,\"atendenteId\":3,\"itens\":[{\"medicoId\":$1,\"procedimentoId\":5,\"inicio\":\"$2\",\"fim\":\"$3\"}]}"; }
# p "descrição" código medico inicio fim
p() { t "$1" "$2" -X POST "$BASE/agendamentos" -H "$H" -d "$(ag "$3" "$4" "$5")"; }

echo "usando a segunda-feira $SEG"
echo "--- preparação"
# o horário de atendimento (segunda, 08:00 às 12:00, sala 20) vem do ms-administrativo
AGENDA=$(curl -s -X POST "$BASE/agendas" -H "$H" -d '{"medicoId":1}' | jq .id)
confere "agenda criada com id numérico" "true" "$([ -n "$AGENDA" ] && [ "$AGENDA" -ge 1 ] 2> /dev/null && echo true || echo false)"

LIVRES="$BASE/agendas/medico/1/horarios-livres?data=$SEG"
echo "--- horários livres, integrações e rotas"
confere "horários livres na segunda (8 de 30 min)" "8" "$(curl -s "$LIVRES" | jq '.horarios | length')"
confere "primeiro horário livre" "$(h 08:00)" "$(curl -s "$LIVRES" | jq -r '.horarios[0].inicio')"
confere "sala do horário livre (do ms-administrativo)" "20" "$(curl -s "$LIVRES" | jq '.horarios[0].salaId')"
confere "horários livres de 60 min" "4" "$(curl -s "$LIVRES&duracao=60" | jq '.horarios | length')"
t "horários livres sem data" 400 "$BASE/agendas/medico/1/horarios-livres"
t "horários livres com duração 1" 400 "$LIVRES&duracao=1"
t "horários livres de médico sem agenda" 404 "$BASE/agendas/medico/99/horarios-livres?data=$SEG"
t "configuração da integração" 200 "$BASE/integracoes"
echo "       ms-administrativo em: $(curl -s "$BASE/integracoes" | jq -r .administrativoUrl)"
t "rota que não existe" 404 "$BASE/nao-existe"
t "método HTTP errado" 405 -X PUT "$BASE/agendas"
confere "saúde do serviço (/actuator/health)" "UP" "$(curl -s "${BASE%/api}/actuator/health" | jq -r .status)"

echo "--- validação (400)"
t "sem itens" 400 -X POST "$BASE/agendamentos" -H "$H" -d '{"pacienteId":2,"atendenteId":3,"itens":[]}'
t "sem pacienteId" 400 -X POST "$BASE/agendamentos" -H "$H" -d "{\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:30)\"}]}"
t "data com formato errado" 400 -X POST "$BASE/agendamentos" -H "$H" -d "$(ag 1 'amanhã' "$(h 09:30)")"
t "id da URL não numérico" 400 "$BASE/agendamentos/abc"
t "filtro de status inválido" 400 "$BASE/agendamentos?status=XYZ"

echo "--- não encontrado (404)"
t "agendamento inexistente" 404 "$BASE/agendamentos/9999"
t "agenda inexistente" 404 "$BASE/agendas/9999"
t "item inexistente" 404 "$BASE/agendamentos/itens/9999"

echo "--- regras de horário (422)"
p "fim antes do início" 422 1 "$(h 10:30)" "$(h 10:00)"
p "no passado" 422 1 "2020-01-06T09:00:00" "2020-01-06T09:30:00"
p "atravessa a meia-noite" 422 1 "$(h 23:00)" "${TER}T01:00:00"
p "dia sem disponibilidade (terça)" 422 1 "${TER}T09:00:00" "${TER}T09:30:00"
p "fora do horário (13:00)" 422 1 "$(h 13:00)" "$(h 13:30)"
p "médico que não existe no ms-administrativo" 422 99 "$(h 09:00)" "$(h 09:30)"

echo "--- cadastros do ms-administrativo (422)"
t "paciente que não existe" 422 -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":99,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:30)\"}]}"
t "paciente inativo" 422 -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":8,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:30)\"}]}"
t "procedimento que não existe" 422 -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":2,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":77,\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:30)\"}]}"
t "procedimento de especialidade que o médico não atende" 422 -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":2,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":9,\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:30)\"}]}"
t "convênio que o paciente não tem" 422 -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":2,\"atendenteId\":3,\"convenioId\":77,\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:30)\"}]}"
t "agenda para médico inativo" 422 -X POST "$BASE/agendas" -H "$H" -d '{"medicoId":12}'

echo "--- criar e conflito"
ID1=$(curl -s -X POST "$BASE/agendamentos" -H "$H" -d "$(ag 1 "$(h 09:00)" "$(h 09:30)")" | jq .id)
echo "agendamento das 09:00 criado com id $ID1"
p "mesmo horário (09:00)" 409 1 "$(h 09:00)" "$(h 09:30)"
p "cruza o final do outro (09:15)" 409 1 "$(h 09:15)" "$(h 09:45)"
ID2=$(curl -s -X POST "$BASE/agendamentos" -H "$H" -d "$(ag 1 "$(h 09:30)" "$(h 10:00)")" | jq .id)
echo "agendamento das 09:30 (colado no anterior) criado com id $ID2"
confere "horários livres depois de 2 agendamentos" "6" "$(curl -s "$LIVRES" | jq '.horarios | length')"

echo "--- se um item dá erro, nada pode ficar salvo"
t "1 item livre + 1 item em conflito" 409 -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":2,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 10:00)\",\"fim\":\"$(h 10:30)\"},{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:30)\"}]}"
p "10:00 continua livre depois do erro" 201 1 "$(h 10:00)" "$(h 10:30)"
t "dois itens do mesmo médico se chocando" 422 -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":2,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 11:00)\",\"fim\":\"$(h 11:30)\"},{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 11:15)\",\"fim\":\"$(h 11:45)\"}]}"

echo "--- status"
S="$BASE/agendamentos/$ID1/status"
t "AGENDADO -> REALIZADO não pode" 422 -X PATCH "$S" -H "$H" -d '{"novoStatus":"REALIZADO","responsavelId":3}'
t "cancelar sem motivo" 422 -X PATCH "$S" -H "$H" -d '{"novoStatus":"CANCELADO","responsavelId":3}'
t "status que não existe" 400 -X PATCH "$S" -H "$H" -d '{"novoStatus":"VOANDO","responsavelId":3}'
t "confirmar" 200 -X PATCH "$S" -H "$H" -d '{"novoStatus":"CONFIRMADO","responsavelId":3}'
t "confirmar de novo" 422 -X PATCH "$S" -H "$H" -d '{"novoStatus":"CONFIRMADO","responsavelId":3}'
t "marcar como realizado" 200 -X PATCH "$S" -H "$H" -d '{"novoStatus":"REALIZADO","responsavelId":3}'
t "cancelar depois de realizado" 422 -X PATCH "$S" -H "$H" -d '{"novoStatus":"CANCELADO","responsavelId":3,"motivo":"x"}'

echo "--- alterar dados"
t "alterar agendamento já realizado" 422 -X PUT "$BASE/agendamentos/$ID1" -H "$H" -d '{"observacoes":"x"}'
t "alterar observações de agendamento aberto" 200 -X PUT "$BASE/agendamentos/$ID2" -H "$H" -d '{"observacoes":"trazer exames"}'
t "carteirinha diferente da cadastrada" 422 -X PUT "$BASE/agendamentos/$ID2" -H "$H" -d '{"convenioId":4,"numeroCarteirinha":"999"}'
confere "convênio sem carteirinha usa a do ms-administrativo" "123" "$(curl -s -X PUT "$BASE/agendamentos/$ID2" -H "$H" -d '{"convenioId":4}' | jq -r .numeroCarteirinha)"

echo "--- contagens (banco começou vazio)"
confere "histórico do agendamento $ID1" "3" "$(curl -s "$BASE/agendamentos/$ID1/historico" | jq length)"
confere "status REALIZADO" "1" "$(curl -s "$BASE/agendamentos?status=REALIZADO" | jq length)"
confere "status AGENDADO" "2" "$(curl -s "$BASE/agendamentos?status=AGENDADO" | jq length)"
confere "paciente 2" "3" "$(curl -s "$BASE/agendamentos?pacienteId=2" | jq length)"
confere "médico 1" "3" "$(curl -s "$BASE/agendamentos?medicoId=1" | jq length)"

echo "--- agenda do médico"
t "agenda duplicada" 409 -X POST "$BASE/agendas" -H "$H" -d '{"medicoId":1}'
t "bloqueio com fim antes do início" 422 -X POST "$BASE/agendas/$AGENDA/bloqueios" -H "$H" -d "{\"inicio\":\"$(h 11:30)\",\"fim\":\"$(h 11:00)\"}"
t "inativar a agenda" 200 -X PATCH "$BASE/agendas/$AGENDA/ativo" -H "$H" -d '{"ativo":false}'
p "agendar com agenda inativa" 422 1 "$(h 11:30)" "$(h 12:00)"
t "reativar a agenda" 200 -X PATCH "$BASE/agendas/$AGENDA/ativo" -H "$H" -d '{"ativo":true}'

echo "--- bloqueio"
BL=$(curl -s -X POST "$BASE/agendas/$AGENDA/bloqueios" -H "$H" -d "{\"inicio\":\"$(h 11:30)\",\"fim\":\"$(h 12:00)\",\"motivo\":\"reunião\"}" | jq '.bloqueios[0].id')
confere "bloqueio criado com id" "true" "$([ -n "$BL" ] && [ "$BL" != "null" ] && echo true || echo false)"
t "bloquear onde já tem atendimento" 409 -X POST "$BASE/agendas/$AGENDA/bloqueios" -H "$H" -d "{\"inicio\":\"$(h 09:00)\",\"fim\":\"$(h 09:10)\",\"motivo\":\"x\"}"
p "agendar dentro do bloqueio" 422 1 "$(h 11:30)" "$(h 12:00)"
t "remover o bloqueio" 204 -X DELETE "$BASE/agendas/$AGENDA/bloqueios/$BL"

echo "--- preço completo e rota do item"
PR=$(curl -s -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":2,\"atendenteId\":3,\"convenioId\":4,\"numeroCarteirinha\":\"123\",\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 11:00)\",\"fim\":\"$(h 11:30)\",\"composicaoPreco\":{\"custoMedico\":200,\"percentualAcrescimoMedico\":10,\"percentualAcrescimoInsumos\":20,\"percentualCobertura\":80,\"insumos\":[{\"insumoId\":6,\"unidadeMedida\":\"un\",\"quantidade\":2,\"custoUnitario\":15.50}]}}]}")
confere "valor total" "257.20" "$(num "$(echo "$PR" | jq -r .valorTotal)")"
confere "valor do convênio" "205.76" "$(num "$(echo "$PR" | jq -r .valorConvenio)")"
confere "valor do paciente" "51.44" "$(num "$(echo "$PR" | jq -r .valorPaciente)")"
confere "insumos previstos" "1" "$(echo "$PR" | jq '.itens[0].composicaoPreco.insumosPrevistos | length')"
PRID=$(echo "$PR" | jq .id)
IT=$(curl -s "$BASE/agendamentos/itens/$(echo "$PR" | jq '.itens[0].id')")
confere "item: agendamentoId" "$PRID" "$(echo "$IT" | jq .agendamentoId)"
confere "item: pacienteId" "2" "$(echo "$IT" | jq .pacienteId)"
confere "item: convenioId" "4" "$(echo "$IT" | jq .convenioId)"
confere "item: salaId" "20" "$(echo "$IT" | jq .salaId)"
confere "item: valor do paciente" "51.44" "$(num "$(echo "$IT" | jq -r .composicaoPreco.valorPaciente)")"

echo "--- reagendar e cancelar itens"
DOIS=$(curl -s -X POST "$BASE/agendamentos" -H "$H" -d "{\"pacienteId\":2,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 10:30)\",\"fim\":\"$(h 11:00)\"},{\"medicoId\":1,\"procedimentoId\":5,\"inicio\":\"$(h 11:30)\",\"fim\":\"$(h 12:00)\"}]}")
DID=$(echo "$DOIS" | jq .id); A=$(echo "$DOIS" | jq '.itens[0].id'); B=$(echo "$DOIS" | jq '.itens[1].id')
confere "agendamento com 2 itens" "2" "$(echo "$DOIS" | jq '.itens | length')"
R=$(curl -s -X PATCH "$BASE/agendamentos/$DID/itens/$B/horario" -H "$H" -d "{\"responsavelId\":3,\"inicio\":\"$(h 11:45)\",\"fim\":\"$(h 12:00)\",\"motivo\":\"paciente pediu\"}")
confere "reagendou o item B para 11:45" "$(h 11:45)" "$(echo "$R" | jq -r '.itens[1].inicio')"
t "reagendar para fora do horário" 422 -X PATCH "$BASE/agendamentos/$DID/itens/$B/horario" -H "$H" -d "{\"responsavelId\":3,\"inicio\":\"$(h 19:00)\",\"fim\":\"$(h 19:30)\"}"
R=$(curl -s -X PATCH "$BASE/agendamentos/$DID/itens/$A/cancelamento" -H "$H" -d '{"responsavelId":3,"motivo":"erro de digitação"}')
confere "cancelar 1 item mantém o agendamento aberto" "AGENDADO" "$(echo "$R" | jq -r .status)"
R=$(curl -s -X PATCH "$BASE/agendamentos/$DID/itens/$B/cancelamento" -H "$H" -d '{"responsavelId":3,"motivo":"desistiu"}')
confere "cancelar o último item cancela o agendamento" "CANCELADO" "$(echo "$R" | jq -r .status)"
confere "histórico do agendamento com 2 itens" "5" "$(curl -s "$BASE/agendamentos/$DID/historico" | jq length)"

echo "--- 5 pedidos ao mesmo tempo para o mesmo horário (deve passar só 1)"
corrida() {
  local r
  r=$( { for i in 1 2 3 4 5; do
           curl -s -o /dev/null -w "%{http_code}\n" -X POST "$BASE/agendamentos" -H "$H" -d "$(ag 1 "$(h "$1")" "$(h "$2")")" &
         done; wait; } | sort | uniq -c | sed 's/^ *//' | tr '\n' ';')
  confere "corrida pelas $1" "1 201;4 409;" "$r"
}
corrida 08:00 08:30
corrida 08:30 09:00
corrida 10:30 11:00

echo
echo "$ok verificações ok, $falhas falhas"
[ "$falhas" -eq 0 ]
