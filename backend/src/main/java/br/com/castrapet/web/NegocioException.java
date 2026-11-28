package br.com.castrapet.web;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Erro de regra de negócio com status HTTP e (opcionalmente) erros por campo. */
public class NegocioException extends RuntimeException {

    private final HttpStatus status;
    private final transient Map<String, String> erros;

    public NegocioException(HttpStatus status, String mensagem) {
        this(status, mensagem, Map.of());
    }

    public NegocioException(HttpStatus status, String mensagem, Map<String, String> erros) {
        super(mensagem);
        this.status = status;
        this.erros = erros;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Map<String, String> getErros() {
        return erros;
    }
}
