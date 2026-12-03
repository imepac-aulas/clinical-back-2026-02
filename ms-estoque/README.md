# Clínica — Microsserviço de estoque (V4 — integração Maven)

Projeto acadêmico integrado em Java 25, Spring Boot 3.5.15, Maven, JPA, Flyway e Swagger. Os três módulos compartilham o banco. Não é um sistema clínico de produção.

## Executar no Windows
Instale JDK 25 e abra a raiz do repositório no IntelliJ ou VS Code. No PowerShell:

```powershell
java -version
.\mvnw.cmd -pl ms-estoque -am clean test
.\mvnw.cmd -pl ms-estoque spring-boot:run
```

O wrapper precisa de internet para baixar Maven e dependências. Abra http://localhost:8083/swagger-ui.html. O perfil local usa H2 persistente em data/estoque-v2, separado do banco da versão anterior. Não apague dados anteriores.

Para MySQL 8, use um banco novo e configure DB_HOST, DB_PORT, DB_NAME, DB_USER e DB_PASSWORD conforme seu ambiente. Execute ` .\mvnw.cmd -pl ms-estoque spring-boot:run "-Dspring-boot.run.profiles=mysql" `. Flyway cria as 17 tabelas e suas restrições. Hibernate valida o schema. Não habilite baseline automaticamente em banco antigo.

## Demonstração no Swagger
Copie os IDs retornados em cada etapa. Exemplos de quantidades são fictícios.

1. POST /api/produtos: {"nome":"Luvas"}
2. POST /api/fornecedores: {"nome":"Fornecedor teste"}
3. POST /api/locais-estoque: {"nome":"Almoxarifado"}
4. POST /api/compras: {"fornecedorId":"UUID do fornecedor"}
5. POST /api/itens-compra: {"compraId":"UUID compra","produtoId":"UUID produto","quantidade":100,"valorUnitario":2}
6. POST /api/recebimentos: {"compraId":"UUID compra","lotes":[{"produtoId":"UUID produto","localId":"UUID local","codigoLote":"L001","validade":"2028-12-31","quantidade":100}]}
7. POST /api/kits: {"nome":"Coleta"}
8. POST /api/kits/{id}/itens: {"produtoId":"UUID produto","quantidade":20}
9. POST /api/reservas: {"agendamentoId":"UUID externo válido","solicitanteId":"UUID externo válido","kitProcedimentoId":"UUID kit","quantidade":1}
10. GET /api/lotes: saldo físico 100, reservado 20.
11. POST /api/reservas/{id}/consumir: {}. Saldo esperado 80, reservado 0. Repetir consumo não deve baixar novamente.
12. POST /api/estoque/perda (parâmetros no Swagger): registrar descarte e conferir saldo.

## Integração externa
Agendamento pode chamar POST /api/reservas com o contrato acima. IDs externos não são verificados contra outros serviços nesta versão. URLs, autenticação e contratos finais dependem dos demais grupos. Não use perfil mock para a demonstração integrada.

## Estado da validação
Código revisado estaticamente. Teste FluxoIntegradoTest adicionado, além dos testes originais. Não foi possível baixar Maven no ambiente de desenvolvimento; compilação, migrações e testes ainda precisam ser executados no computador do grupo. Não afirmar que os testes passaram antes de executar. Quantidades físicas são inteiras; lotes com validade igual à data atual são excluídos por convenção adotada. Recebimento exige quantidade integral da compra. Transferências, alertas e contratos externos completos ainda não implementados. Não há autenticação de produção.

## Integração Maven
O módulo herda o POM raiz. O perfil local H2 e o perfil MySQL foram preservados. Gateway, Keycloak, RabbitMQ e Docker Compose não foram alterados; integração externa ainda pendente. A porta 8083 é proposta e deve ser confirmada com os grupos. Esta adaptação ainda não foi compilada ou testada.
