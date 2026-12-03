package br.edu.imepac.clinicalapi.estoque.estoque.reservas.exception;

import br.edu.imepac.clinicalapi.estoque.estoque.reservas.dto.ErroResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.List;

/** Tratamento padronizado de erros, restrito ao módulo de kits/reservas. */
@RestControllerAdvice
public class ReservasExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> naoEncontrado(RecursoNaoEncontradoException ex) {
        return erro(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponse> regraNegocio(RegraNegocioException ex) {
        return erro(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), List.of());
    }

    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ErroResponse> conflito(ConflitoException ex) {
        return erro(HttpStatus.CONFLICT, ex.getMessage(), List.of());
    }

    @ExceptionHandler(EstoqueIndisponivelException.class)
    public ResponseEntity<ErroResponse> estoqueIndisponivel(EstoqueIndisponivelException ex) {
        List<String> detalhes = ex.getItens().stream()
                .map(i -> "produtoId=" + i.produtoId()
                        + ", necessário=" + i.quantidadeNecessaria().stripTrailingZeros().toPlainString()
                        + ", disponível=" + i.saldoDisponivel().stripTrailingZeros().toPlainString())
                .toList();
        return erro(HttpStatus.CONFLICT, ex.getMessage(), detalhes);
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<ErroResponse> requisicaoInvalida(RequisicaoInvalidaException ex) {
        return erro(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException ex) {
        List<String> detalhes = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .toList();
        return erro(HttpStatus.BAD_REQUEST, "Dados inválidos na requisição", detalhes);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErroResponse> violacao(ConstraintViolationException ex) {
        List<String> detalhes = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .toList();
        return erro(HttpStatus.BAD_REQUEST, "Dados inválidos na requisição", detalhes);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> corpoIlegivel(HttpMessageNotReadableException ex) {
        return erro(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido ou mal formatado", List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> tipoInvalido(MethodArgumentTypeMismatchException ex) {
        return erro(HttpStatus.BAD_REQUEST, "Valor inválido para o parâmetro '" + ex.getName() + "'", List.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResponse> parametroAusente(MissingServletRequestParameterException ex) {
        return erro(HttpStatus.BAD_REQUEST, "Parâmetro obrigatório ausente: " + ex.getParameterName(), List.of());
    }

    /** Lock timeout, deadlock ou versão desatualizada: o cliente pode tentar novamente. */
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ErroResponse> concorrencia(ConcurrencyFailureException ex) {
        return erro(HttpStatus.CONFLICT, "Conflito de concorrência; tente novamente", List.of());
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<ErroResponse> status(org.springframework.web.server.ResponseStatusException ex) {
        return erro(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), List.of());
    }
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> integridade(org.springframework.dao.DataIntegrityViolationException ex) {
        return erro(HttpStatus.CONFLICT, "Registro duplicado ou relacionamento inválido", List.of());
    }
    private ResponseEntity<ErroResponse> erro(HttpStatus status, String mensagem, List<String> detalhes) {
        return ResponseEntity.status(status).body(
                new ErroResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(), mensagem, detalhes));
    }
}
