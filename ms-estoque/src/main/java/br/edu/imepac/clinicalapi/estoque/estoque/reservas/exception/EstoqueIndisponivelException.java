package br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ItemIndisponivel;

import java.util.List;

/**
 * 409 - não há saldo disponível suficiente. Também deve ser lançada pelo EstoqueGateway
 * (módulo da Pessoa 2) quando não conseguir bloquear a quantidade pedida.
 */
public class EstoqueIndisponivelException extends RuntimeException {

    private final transient List<ItemIndisponivel> itens;

    public EstoqueIndisponivelException(List<ItemIndisponivel> itens) {
        super("Estoque insuficiente para atender a reserva");
        this.itens = itens == null ? List.of() : List.copyOf(itens);
    }

    public EstoqueIndisponivelException(String mensagem) {
        super(mensagem);
        this.itens = List.of();
    }

    public List<ItemIndisponivel> getItens() {
        return itens;
    }
}
