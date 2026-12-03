package br.edu.imepac.clinicalapi.agendamento.exceptions;

import br.edu.imepac.clinicalapi.agendamento.integracao.IntegracaoIndisponivelException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

// transforma as exceções numa resposta de erro com sempre o mesmo formato (ErroResponse)
//
// 400 dados inválidos | 404 não encontrado | 409 conflito de horário/duplicado
// 422 regra de negócio | 503 outro microsserviço fora do ar | 500 erro inesperado
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // nome da restrição do banco que impede dois atendimentos do mesmo médico no mesmo horário (V1__criar_tabelas.sql)
    private static final String RESTRICAO_CONFLITO_HORARIO = "ex_item_sem_conflito";

    private final Clock relogio;

    public GlobalExceptionHandler(Clock relogio) {
        this.relogio = relogio;
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> naoEncontrado(RecursoNaoEncontradoException ex) {
        return resposta(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
    }

    @ExceptionHandler(ConflitoAgendaException.class)
    public ResponseEntity<ErroResponse> conflito(ConflitoAgendaException ex) {
        return resposta(HttpStatus.CONFLICT, ex.getMessage(), List.of());
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponse> regraNegocio(RegraNegocioException ex) {
        return resposta(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), List.of());
    }

    @ExceptionHandler(IntegracaoIndisponivelException.class)
    public ResponseEntity<ErroResponse> integracaoIndisponivel(IntegracaoIndisponivelException ex) {
        return resposta(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException ex) {
        List<String> detalhes = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .toList();
        return resposta(HttpStatus.BAD_REQUEST, "Dados da requisição inválidos.", detalhes);
    }

    // parâmetros da URL com @Min, @Max... (ex.: duracao dos horários livres)
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErroResponse> validacaoParametros(HandlerMethodValidationException ex) {
        List<String> detalhes = ex.getAllErrors().stream()
                .map(erro -> erro.getDefaultMessage())
                .toList();
        return resposta(HttpStatus.BAD_REQUEST, "Parâmetros da requisição inválidos.", detalhes);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> corpoInvalido(HttpMessageNotReadableException ex) {
        return resposta(HttpStatus.BAD_REQUEST,
                "Corpo da requisição inválido ou com formato incorreto (verifique datas, ids e valores de status).",
                List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> parametroInvalido(MethodArgumentTypeMismatchException ex) {
        return resposta(HttpStatus.BAD_REQUEST,
                "Valor inválido para o parâmetro '" + ex.getName() + "': " + ex.getValue(), List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> integridade(DataIntegrityViolationException ex) {
        String causa = String.valueOf(ex.getMostSpecificCause().getMessage());
        if (causa.contains(RESTRICAO_CONFLITO_HORARIO)) {
            // segunda barreira: dois pedidos simultâneos passaram pela checagem e o banco recusou o segundo
            return resposta(HttpStatus.CONFLICT, "O médico já possui atendimento nesse horário.", List.of());
        }
        return resposta(HttpStatus.CONFLICT,
                "Operação viola uma restrição de integridade dos dados (registro duplicado ou em uso).", List.of());
    }

    // a trava da agenda demorou demais ou o banco detectou dois pedidos esperando um pelo outro
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ErroResponse> travaAgenda(PessimisticLockingFailureException ex) {
        return resposta(HttpStatus.CONFLICT,
                "A agenda está sendo alterada por outro pedido neste momento. Tente novamente.", List.of());
    }

    // qualquer outro erro. os erros do próprio Spring (rota inexistente, método HTTP errado, parâmetro
    // obrigatório faltando...) já sabem o código certo; o resto é erro inesperado (500) e vai pro log
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> inesperado(Exception ex) {
        if (ex instanceof ErrorResponse erroSpring) {
            HttpStatus codigo = HttpStatus.valueOf(erroSpring.getStatusCode().value());
            return resposta(codigo, mensagemDoSpring(ex, codigo, erroSpring.getBody().getDetail()), List.of());
        }
        log.error("Erro inesperado", ex);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro inesperado no ms-agendamento. Veja o log da aplicação.", List.of());
    }

    private String mensagemDoSpring(Exception ex, HttpStatus codigo, String detalheOriginal) {
        if (ex instanceof MissingServletRequestParameterException faltando) {
            return "Parâmetro obrigatório ausente: " + faltando.getParameterName() + ".";
        }
        return switch (codigo) {
            case NOT_FOUND -> "Rota não encontrada.";
            case METHOD_NOT_ALLOWED -> "Método HTTP não permitido para esta rota.";
            case UNSUPPORTED_MEDIA_TYPE -> "Formato do corpo não suportado. Envie JSON (Content-Type: application/json).";
            default -> detalheOriginal != null ? detalheOriginal : "Requisição inválida.";
        };
    }

    private ResponseEntity<ErroResponse> resposta(HttpStatus status, String mensagem, List<String> detalhes) {
        ErroResponse corpo = new ErroResponse(
                LocalDateTime.now(relogio), status.value(), status.getReasonPhrase(), mensagem, detalhes);
        return ResponseEntity.status(status).body(corpo);
    }
}
