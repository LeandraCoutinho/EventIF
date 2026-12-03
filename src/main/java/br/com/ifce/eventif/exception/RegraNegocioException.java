package br.com.ifce.eventif.exception;

/** Recusa de regra de negócio na camada de serviço, com mensagem clara ao usuário. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
