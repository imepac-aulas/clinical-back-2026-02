#!/usr/bin/env python3
"""
Finge ser o Keycloak (porta 8180) e o ms-administrativo (porta 8081), com as MESMAS rotas e o mesmo formato
de JSON do contrato deles (openapi-administrativo.yaml). Serve para rodar e testar o ms-agendamento sem
precisar subir o projeto do grupo do ms-administrativo.
Só precisa do Python 3 (nada para instalar).

Uso:
    python3 docs/administrativo-falso.py

Depois suba o ms-agendamento com um segredo qualquer (o Keycloak falso aceita qualquer um que não seja vazio):
    KEYCLOAK_CLIENT_SECRET=segredo-falso mvn -pl ms-agendamento spring-boot:run
No IntelliJ: Run > Edit Configurations > Environment variables: KEYCLOAK_CLIENT_SECRET=segredo-falso

Cadastros que existem aqui (os mesmos usados em docs/EXEMPLOS.md e nos scripts de teste):
    paciente 2 (ativo) e 8 (inativo)
    médico 1 (ativo, atende a especialidade 10) e 12 (inativo)
    procedimento 5 (especialidade 10) e 9 (especialidade 30, que o médico 1 NÃO atende)
    insumos 6 e 7
    convênio 4 do paciente 2, carteirinha "123"
    médico 1 atende segunda-feira das 08:00 às 12:00 na sala 20
"""
import json
import threading
from datetime import date
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

ESPECIALIDADES = {10: "Clínica Geral", 30: "Cardiologia"}
PACIENTES = {2: True, 8: False}  # id -> ativo
MEDICOS = {1: {"ativo": True, "especialidades": [10]}, 12: {"ativo": False, "especialidades": [10]}}
PROCEDIMENTOS = {5: 10, 9: 30}  # id -> especialidade
INSUMOS = {6, 7}
VINCULOS = [{"pacienteId": 2, "convenioId": 4, "carteirinha": "123", "validade": None}]
# médico -> dia da semana (0 = segunda ... 6 = domingo, igual ao Python) -> [(início, fim, sala)]
HORARIOS = {1: {0: [("08:00", "12:00", 20)]}}
DIAS = ["SEGUNDA", "TERCA", "QUARTA", "QUINTA", "SEXTA", "SABADO", "DOMINGO"]

tokens = set()
contador = [0]
trava = threading.Lock()


def especialidade(eid):
    return {"id": eid, "nome": ESPECIALIDADES.get(eid, f"Especialidade {eid}"), "ativo": True}


def responder(handler, status, corpo, nome):
    dados = json.dumps(corpo, ensure_ascii=False).encode("utf-8")
    handler.send_response(status)
    handler.send_header("Content-Type", "application/json" if status < 400 else "application/problem+json")
    handler.send_header("Content-Length", str(len(dados)))
    handler.end_headers()
    handler.wfile.write(dados)


def problema(status, titulo, caminho):
    return {"type": "about:blank", "title": titulo, "status": status, "instance": caminho,
            "codigo": f"ADM-GEN-{status}"}


class Keycloak(BaseHTTPRequestHandler):
    def do_POST(self):
        tamanho = int(self.headers.get("Content-Length", 0))
        form = parse_qs(self.rfile.read(tamanho).decode("utf-8"))
        if not self.path.endswith("/protocol/openid-connect/token"):
            responder(self, 404, {"error": "not found"}, "keycloak")
            return
        if form.get("grant_type") != ["client_credentials"] or not form.get("client_secret", [""])[0]:
            responder(self, 401, {"error": "unauthorized_client",
                                  "error_description": "Invalid client or Invalid client credentials"}, "keycloak")
            return
        with trava:
            contador[0] += 1
            token = f"token-falso-{contador[0]}"
            tokens.add(token)
        responder(self, 200, {"access_token": token, "expires_in": 900, "token_type": "Bearer"}, "keycloak")

    def log_message(self, formato, *args):
        print(f"[keycloak]          {self.command} {self.path} -> {args[1] if len(args) > 1 else ''}")


class Administrativo(BaseHTTPRequestHandler):
    def do_GET(self):
        url = urlparse(self.path)
        q = {k: v[0] for k, v in parse_qs(url.query).items()}
        p = url.path.strip("/").split("/")

        auth = self.headers.get("Authorization", "")
        if not auth.startswith("Bearer ") or auth[7:] not in tokens:
            responder(self, 401, problema(401, "Unauthorized", url.path), "adm")
            return

        def ok(corpo):
            responder(self, 200, corpo, "adm")

        def nao_encontrado():
            responder(self, 404, problema(404, "Not Found", url.path), "adm")

        def numero(texto):
            return int(texto) if texto.isdigit() else -1

        # /integracao/pacientes/{id}/situacao
        if len(p) == 4 and p[:2] == ["integracao", "pacientes"] and p[3] == "situacao":
            pid = numero(p[2])
            return ok({"existe": pid in PACIENTES, "ativo": PACIENTES.get(pid, False)})
        # /integracao/pacientes/{id}/convenios/vigentes?data=
        if len(p) == 5 and p[:2] == ["integracao", "pacientes"] and p[3:] == ["convenios", "vigentes"]:
            pid = numero(p[2])
            if pid not in PACIENTES:
                return nao_encontrado()
            dia = q.get("data", date.today().isoformat())
            return ok([{"id": v["convenioId"] * 100, "pacienteId": pid,
                        "convenio": {"id": v["convenioId"], "nome": f"Convênio {v['convenioId']}", "ativo": True},
                        "numeroCarteirinha": v["carteirinha"], "validade": v["validade"], "ativo": True}
                       for v in VINCULOS if v["pacienteId"] == pid and (v["validade"] is None or v["validade"] >= dia)])
        # /integracao/medicos/{id}/situacao
        if len(p) == 4 and p[:2] == ["integracao", "medicos"] and p[3] == "situacao":
            medico = MEDICOS.get(numero(p[2]))
            return ok({"existe": medico is not None, "ativo": bool(medico and medico["ativo"])})
        # /integracao/medicos/{id}/atende?especialidadeId=
        if len(p) == 4 and p[:2] == ["integracao", "medicos"] and p[3] == "atende":
            medico = MEDICOS.get(numero(p[2]))
            eid = numero(q.get("especialidadeId", ""))
            return ok({"atende": bool(medico and medico["ativo"] and eid in medico["especialidades"])})
        # /integracao/especialidades
        if p == ["integracao", "especialidades"]:
            return ok([especialidade(e) for e in ESPECIALIDADES])
        # /procedimentos/{id}
        if len(p) == 2 and p[0] == "procedimentos":
            pid = numero(p[1])
            if pid not in PROCEDIMENTOS:
                return nao_encontrado()
            return ok({"id": pid, "ativo": True, "tipo": "PROCEDIMENTO", "codigoTuss": "10101012",
                       "nome": f"Procedimento {pid}", "duracaoMinutos": 30, "valorBase": 150.0,
                       "especialidade": especialidade(PROCEDIMENTOS[pid]), "insumos": [], "custoInsumos": 0})
        # /insumos/{id}
        if len(p) == 2 and p[0] == "insumos":
            iid = numero(p[1])
            if iid not in INSUMOS:
                return nao_encontrado()
            return ok({"id": iid, "ativo": True, "codigo": f"INS-{iid}", "nome": f"Insumo {iid}",
                       "unidadeMedida": "un", "custoUnitario": 15.5})
        # /disponibilidades/agenda?medicoId=&data=
        if p == ["disponibilidades", "agenda"]:
            if "medicoId" not in q or "data" not in q:
                return responder(self, 400, problema(400, "Bad Request", url.path), "adm")
            mid = numero(q["medicoId"])
            dia = date.fromisoformat(q["data"]).weekday()
            return ok([{"id": mid * 10 + i, "tipo": "DIARIA", "ativo": True,
                        "medico": {"id": mid, "descricao": f"Médico {mid}"},
                        "sala": {"id": sala, "descricao": f"Sala {sala}"},
                        "horaInicial": ini, "horaFinal": fim, "diaSemana": DIAS[dia], "disponivel": True}
                       for i, (ini, fim, sala) in enumerate(HORARIOS.get(mid, {}).get(dia, []))])
        return nao_encontrado()

    def log_message(self, formato, *args):
        print(f"[ms-administrativo] {self.command} {self.path} -> {args[1] if len(args) > 1 else ''}")


if __name__ == "__main__":
    servidores = [ThreadingHTTPServer(("0.0.0.0", 8180), Keycloak),
                  ThreadingHTTPServer(("0.0.0.0", 8081), Administrativo)]
    for servidor in servidores:
        threading.Thread(target=servidor.serve_forever, daemon=True).start()
    print("Keycloak falso em          http://localhost:8180/realms/clinical/protocol/openid-connect/token")
    print("ms-administrativo falso em http://localhost:8081")
    print("Suba o ms-agendamento com KEYCLOAK_CLIENT_SECRET=segredo-falso. Ctrl + C para parar")
    try:
        threading.Event().wait()
    except KeyboardInterrupt:
        for servidor in servidores:
            servidor.shutdown()
