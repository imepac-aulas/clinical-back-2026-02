#!/usr/bin/env bash
# testa a conexão do ms-agendamento com o Keycloak e o ms-administrativo (de verdade ou o falso).
#
# 1. em um terminal:  python3 docs/administrativo-falso.py      (ou o projeto do grupo do ms-administrativo)
# 2. suba o ms-agendamento com KEYCLOAK_CLIENT_SECRET=segredo-falso (ou o segredo de verdade)
# 3. em outro terminal: bash docs/testar-integracao.sh
#
# não precisa de banco vazio. no fim ele pede pra você parar o ms-administrativo e confere o 503.
# com o ms-administrativo de verdade, os ids usados aqui (paciente 2, médico 1...) precisam existir lá.

export LC_ALL=C
BASE=${1:-http://localhost:8082/api}
H='Content-Type: application/json'
ok=0
falhas=0

passou() { ok=$((ok + 1)); echo "OK     $1"; }
falhou() { falhas=$((falhas + 1)); echo "FALHOU $1 ($2)"; }
confere() { if [ "$2" = "$3" ]; then passou "$1"; else falhou "$1" "esperado $2, veio $3"; fi; }

command -v curl > /dev/null || { echo "precisa do curl"; exit 2; }
command -v jq > /dev/null || { echo "precisa do jq"; exit 2; }
curl -s -o /dev/null "$BASE/agendas" || { echo "a aplicação não está respondendo em $BASE"; exit 2; }

echo "--- configuração (GET /api/integracoes)"
curl -s "$BASE/integracoes" | jq .
confere "segredo do client configurado" "true" "$(curl -s "$BASE/integracoes" | jq .segredoConfigurado)"

echo "--- teste de conexão (GET /api/integracoes/teste)"
TESTE=$(curl -s "$BASE/integracoes/teste")
echo "$TESTE" | jq .
confere "token do Keycloak" "true" "$(echo "$TESTE" | jq .tokenOk)"
confere "chamada ao ms-administrativo" "true" "$(echo "$TESTE" | jq .administrativoOk)"

# segunda-feira daqui a ~5 semanas, num horário que o testar-api.sh não usa
SEG=$(date -d "next monday +35 days" +%F)
# tenta paciente procedimento hora-inicio hora-fim -> "código|mensagem"
tenta() {
  curl -s -w "|%{http_code}" -X POST "$BASE/agendamentos" -H "$H" \
    -d "{\"pacienteId\":$1,\"atendenteId\":3,\"itens\":[{\"medicoId\":1,\"procedimentoId\":$2,\"inicio\":\"${SEG}T$3:00\",\"fim\":\"${SEG}T$4:00\"}]}" \
    | sed -E 's/.*"mensagem":"([^"]*)".*\|([0-9]+)$/\2|\1/; s/^\{.*\|([0-9]+)$/\1|/'
}

echo "--- preparação (médico 1 existe no ms-administrativo)"
if [ -z "$(curl -s "$BASE/agendas/medico/1" | jq -r '.id // empty')" ]; then
  curl -s -o /dev/null -X POST "$BASE/agendas" -H "$H" -d '{"medicoId":1}'
fi
confere "agenda do médico 1 existe" "true" "$([ -n "$(curl -s "$BASE/agendas/medico/1" | jq -r '.id // empty')" ] && echo true || echo false)"
confere "agenda para médico que não existe" "422" \
  "$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE/agendas" -H "$H" -d '{"medicoId":77}')"

echo "--- cadastros que não existem no ms-administrativo (422)"
confere "paciente 999"     "422|Paciente 999 não encontrado no ms-administrativo." "$(tenta 999 5 10:00 10:30)"
confere "procedimento 999" "422|Procedimento 999 não encontrado no ms-administrativo." "$(tenta 2 999 10:00 10:30)"

echo "--- tudo certo (201)"
R=$(tenta 2 5 10:00 10:30)
if [ "${R%%|*}" = "201" ] || [ "${R%%|*}" = "409" ]; then
  passou "agendamento com cadastros válidos (${R%%|*}; 409 = já criado numa execução anterior)"
else
  falhou "agendamento com cadastros válidos" "veio $R"
fi

echo
echo ">>> agora PARE o ms-administrativo (Ctrl + C no terminal do administrativo-falso.py) e aperte Enter"
read -r
confere "ms-administrativo fora do ar (503)" "503" "$(tenta 2 5 11:00 11:30 | cut -d'|' -f1)"
confere "teste de conexão mostra a falha" "false" "$(curl -s "$BASE/integracoes/teste" | jq '.tokenOk and .administrativoOk')"

echo
echo "$ok verificações ok, $falhas falhas"
[ "$falhas" -eq 0 ]
