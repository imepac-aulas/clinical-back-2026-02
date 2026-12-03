package br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception;

/** 422 - requisição válida, mas viola uma regra de negócio. */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
