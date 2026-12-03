package br.edu.imepac.clinicalapi.estoque.estoque;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import java.time.LocalDate;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:integrado;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password="})
@AutoConfigureMockMvc
class FluxoIntegradoTest {
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper json;
 JsonNode enviar(String rota, Object corpo) throws Exception {
  var resposta=mvc.perform(post(rota).contentType("application/json").content(json.writeValueAsString(corpo))).andExpect(status().is2xxSuccessful()).andReturn();
  return json.readTree(resposta.getResponse().getContentAsString());
 }
 @Test void compraReservaConsumo() throws Exception {
  String produto=enviar("/api/produtos",Map.of("nome","Luvas")).get("id").asText();
  String fornecedor=enviar("/api/fornecedores",Map.of("nome","Fornecedor teste")).get("id").asText();
  String local=enviar("/api/locais-estoque",Map.of("nome","Almoxarifado")).get("id").asText();
  String compra=enviar("/api/compras",Map.of("fornecedorId",fornecedor)).get("id").asText();
  enviar("/api/itens-compra",Map.of("compraId",compra,"produtoId",produto,"quantidade",100,"valorUnitario",2));
  var recebimento=Map.of("compraId",compra,"lotes",List.of(Map.of("produtoId",produto,"localId",local,"codigoLote","TESTE","validade",LocalDate.now().plusMonths(6).toString(),"quantidade",100)));
  enviar("/api/recebimentos",recebimento);
  mvc.perform(post("/api/recebimentos").contentType("application/json").content(json.writeValueAsString(recebimento))).andExpect(status().is4xxClientError());
  String kit=enviar("/api/kits",Map.of("nome","Coleta")).get("id").asText();
  enviar("/api/kits/"+kit+"/itens",Map.of("produtoId",produto,"quantidade",20));
  var pedido=Map.of("agendamentoId",UUID.randomUUID(),"solicitanteId",UUID.randomUUID(),"kitProcedimentoId",kit,"quantidade",1);
  String reserva=enviar("/api/reservas",pedido).get("reservaId").asText();
  mvc.perform(post("/api/reservas").contentType("application/json").content(json.writeValueAsString(pedido))).andExpect(status().isConflict());
  verificarSaldo(produto,100,20);
  enviar("/api/reservas/"+reserva+"/consumir",Map.of());
  enviar("/api/reservas/"+reserva+"/consumir",Map.of());
  verificarSaldo(produto,80,0);
  String destino=enviar("/api/locais-estoque",Map.of("nome","Laboratorio")).get("id").asText();
  var lista=json.readTree(mvc.perform(get("/api/lotes")).andReturn().getResponse().getContentAsString());
  String lote=null; for(var l:lista) if(produto.equals(l.get("produtoId").asText())) lote=l.get("id").asText();
  assertNotNull(lote);
  var transferido=enviar("/api/estoque/transferencias",Map.of("loteId",lote,"localDestinoId",destino,"quantidade",10));
  assertEquals(10,transferido.get("saldo").asInt());
  mvc.perform(get("/api/estoque/alertas/validade")).andExpect(status().isOk());
  mvc.perform(get("/api/estoque/alertas/estoque-minimo")).andExpect(status().isOk());
 }
 void verificarSaldo(String produto,int saldo,int reservado) throws Exception {
  var resposta=mvc.perform(get("/api/lotes")).andExpect(status().isOk()).andReturn();
  for(var lote:json.readTree(resposta.getResponse().getContentAsString())) if(produto.equals(lote.get("produtoId").asText())) {assertEquals(saldo,lote.get("saldo").asInt());assertEquals(reservado,lote.get("quantidadeReservada").asInt());return;}
  fail("Lote não encontrado");
 }
}
