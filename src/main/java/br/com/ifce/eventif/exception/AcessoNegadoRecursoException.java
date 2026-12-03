package br.com.ifce.eventif.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class AcessoNegadoRecursoException extends RuntimeException {

    public AcessoNegadoRecursoException(String mensagem) {
        super(mensagem);
    }
}
