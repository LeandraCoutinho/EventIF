package br.com.ifce.eventif.exception;

/** Recusa de regra de negócio ligada a um campo específico do formulário. */
public class CadastroInvalidoException extends RuntimeException {

    private final String campo;

    public CadastroInvalidoException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
