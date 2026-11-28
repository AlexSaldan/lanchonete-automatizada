package br.com.alexandrosaldan.lanchonete_automatizada.domain.exception;

public class LoginJaCadastradoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

	public LoginJaCadastradoException(String mensagem) {
        super(mensagem);
    }
}
