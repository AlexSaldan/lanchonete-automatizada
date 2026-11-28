package br.com.alexandrosaldan.lanchonete_automatizada.domain.exception;

public class LoginJaCadastradoException extends RuntimeException {

    public LoginJaCadastradoException(String mensagem) {
        super(mensagem);
    }
}
